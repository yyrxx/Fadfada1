import { createClient } from "npm:@supabase/supabase-js@2.120.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-cron-secret",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(status: number, body: Record<string, unknown>) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

const BUCKET = "fadfada-media";
const BATCH_SIZE = 250;

function storagePathFromPublicUrl(mediaUrl: string, authorId: string): string | null {
  try {
    const url = new URL(mediaUrl);
    const prefix = `/storage/v1/object/public/${BUCKET}/`;
    if (!url.pathname.startsWith(prefix)) return null;

    const path = decodeURIComponent(url.pathname.slice(prefix.length));
    // Story uploads are always stored under stories/<owner-user-id>/...
    if (!path.startsWith(`stories/${authorId}/`) || path.includes("..")) return null;
    return path;
  } catch {
    return null;
  }
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json(405, { error: "Method not allowed" });

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const cronSecret = req.headers.get("x-cron-secret")?.trim();

  if (!supabaseUrl || !anonKey || !serviceRoleKey || !cronSecret) {
    console.error("Story cleanup configuration is incomplete");
    return json(500, { error: "Server configuration error" });
  }

  const verifier = createClient(supabaseUrl, anonKey, {
    auth: { autoRefreshToken: false, persistSession: false, detectSessionInUrl: false },
  });

  const { data: authorized, error: authError } = await verifier.rpc(
    "verify_story_cleanup_secret",
    { p_secret: cronSecret },
  );

  if (authError || authorized !== true) {
    return json(401, { error: "Unauthorized" });
  }

  const admin = createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false, detectSessionInUrl: false },
  });

  const now = new Date().toISOString();
  const { data: stories, error: selectError } = await admin
    .from("stories")
    .select("id, author_id, media_url")
    .lte("expires_at", now)
    .order("expires_at", { ascending: true })
    .limit(BATCH_SIZE);

  if (selectError) {
    console.error("Could not load expired stories:", selectError.message);
    return json(500, { error: "Could not load expired stories" });
  }

  if (!stories?.length) {
    return json(200, { success: true, deleted: 0, skipped: 0 });
  }

  const eligible = stories
    .map((story) => ({
      id: story.id as string,
      path: storagePathFromPublicUrl(story.media_url as string, story.author_id as string),
    }))
    .filter((story): story is { id: string; path: string } => story.path !== null);

  const skipped = stories.length - eligible.length;
  let deleted = 0;

  // Remove media first. A failed Storage deletion must leave its story row intact
  // so the next scheduled run can retry without losing the object reference.
  for (let i = 0; i < eligible.length; i += 100) {
    const batch = eligible.slice(i, i + 100);
    const { error: storageError } = await admin.storage
      .from(BUCKET)
      .remove(batch.map((story) => story.path));

    if (storageError) {
      console.error("Expired story media cleanup failed:", storageError.message);
      continue;
    }

    const { error: deleteError } = await admin
      .from("stories")
      .delete()
      .in("id", batch.map((story) => story.id));

    if (deleteError) {
      console.error("Expired story row cleanup failed:", deleteError.message);
      continue;
    }

    deleted += batch.length;
  }

  return json(200, {
    success: true,
    selected: stories.length,
    deleted,
    skipped,
  });
});
