import { createClient } from "npm:@supabase/supabase-js@2.120.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(status: number, body: Record<string, unknown>) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json(405, { error: "Method not allowed" });

  const authorization = req.headers.get("Authorization") ?? "";
  const match = authorization.match(/^Bearer\s+(.+)$/i);
  if (!match?.[1]?.trim()) return json(401, { error: "Authentication required" });
  const accessToken = match[1].trim();

  let body: { email?: unknown; token?: unknown };
  try {
    body = await req.json();
  } catch {
    return json(400, { error: "Invalid request body" });
  }

  const email = typeof body.email === "string" ? body.email.trim().toLowerCase() : "";
  const token = typeof body.token === "string" ? body.token.trim() : "";
  if (!email || !/^[0-9]{6}$/.test(token)) {
    return json(400, { error: "A valid email and six-digit code are required" });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !anonKey || !serviceRoleKey) {
    console.error("Required Supabase function environment variables are missing");
    return json(500, { error: "Server configuration error" });
  }

  const authClient = createClient(supabaseUrl, anonKey, {
    auth: { autoRefreshToken: false, persistSession: false, detectSessionInUrl: false },
  });
  const { data: currentData, error: currentError } = await authClient.auth.getUser(accessToken);
  const currentUser = currentData.user;

  if (currentError || !currentUser?.email) return json(401, { error: "Invalid or expired session" });
  if (currentUser.email.toLowerCase() !== email) {
    return json(403, { error: "Email does not match the signed-in account" });
  }

  const verifyClient = createClient(supabaseUrl, anonKey, {
    auth: { autoRefreshToken: false, persistSession: false, detectSessionInUrl: false },
  });
  const { data: verifiedData, error: otpError } = await verifyClient.auth.verifyOtp({
    email,
    token,
    type: "recovery",
  });
  if (otpError || verifiedData.user?.id !== currentUser.id) {
    return json(400, { error: "Invalid or expired verification code" });
  }

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false, detectSessionInUrl: false },
  });

  const bucket = "fadfada-media";
  const ownedPaths: string[] = [];

  async function listAll(path: string, search?: string) {
    const all: any[] = [];
    let offset = 0;
    while (true) {
      const { data, error } = await admin.storage.from(bucket).list(path, {
        limit: 1000,
        offset,
        sortBy: { column: "name", order: "asc" },
        ...(search ? { search } : {}),
      });
      if (error) throw new Error("Storage listing failed");
      const page = data ?? [];
      all.push(...page);
      if (page.length < 1000) break;
      offset += page.length;
    }
    return all;
  }

  async function collectFiles(path: string): Promise<void> {
    const entries = await listAll(path);
    for (const entry of entries) {
      const childPath = `${path}/${entry.name}`;
      if (entry.id == null && entry.metadata == null) {
        await collectFiles(childPath);
      } else {
        ownedPaths.push(childPath);
      }
    }
  }

  try {
    const rootEntries = await listAll("");
    for (const rootEntry of rootEntries) {
      if (rootEntry.id != null || rootEntry.metadata != null) continue;
      const matches = await listAll(rootEntry.name, currentUser.id);
      const userFolder = matches.find(
        (entry) => entry.name === currentUser.id && entry.id == null && entry.metadata == null,
      );
      if (userFolder) await collectFiles(`${rootEntry.name}/${currentUser.id}`);
    }

    for (let i = 0; i < ownedPaths.length; i += 1000) {
      const { error } = await admin.storage.from(bucket).remove(ownedPaths.slice(i, i + 1000));
      if (error) throw new Error("Storage deletion failed");
    }
  } catch (error) {
    console.error("Account media cleanup failed:", error instanceof Error ? error.message : "unknown");
    return json(500, { error: "Could not safely remove account media; account was not deleted" });
  }

  // Revoke refresh-token sessions using the verified, signed-in user's JWT.
  const { error: signOutError } = await admin.auth.admin.signOut(accessToken, "global");
  if (signOutError) {
    console.error("Global session revocation failed:", signOutError.message);
    return json(500, { error: "Could not revoke account sessions; account was not deleted" });
  }

  // Server-only RPC deletes the public profile and Auth identity in one database transaction.
  const { error: deletionError } = await admin.rpc("delete_account_for_user", {
    p_user_id: currentUser.id,
  });
  if (deletionError) {
    console.error("Account database deletion failed:", deletionError.message);
    return json(500, { error: "Account data could not be deleted" });
  }

  return json(200, { success: true });
});
