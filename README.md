# فَضْفَضَة — Fadfada (Android)

Native **Android (Kotlin + Jetpack Compose + Material 3)** rewrite of **Fadfada**, an Arabic/English anonymous-first social network backed by **Supabase**. Every action talks directly to your real Supabase backend (Auth, PostgREST views/RPCs, and Storage) — no mock data or fake auth.

## 1) Project Structure

```
app/src/main/java/com/fadfada/
  FadfadaApplication.kt       Application subclass
  MainActivity.kt             Edge-to-edge host, AR/EN RTL/LTR provider, setup/auth/root gate
  core/
    AppConfig.kt              BuildConfig keys (SUPABASE_URL / SUPABASE_ANON_KEY) and prefs keys
    theme/Theme.kt            Dark/Light glassmorphic palette, Cairo + Plus Jakarta Sans typography
    l10n/AppStrings.kt        Full AR/EN localization map with tr() helper
    utils/                    Validation, relative time, date, compact number formatting
  data/
    Models.kt                 Profile, Post, Comment, Story, GroupModel, Notification, Report, AdminStats
    SupabaseClient.kt         OkHttp + kotlinx.serialization client (GoTrue, PostgREST, RPC, Storage)
    Repositories.kt           AuthRepo, ProfileRepo, SocialRepo, PostRepo, CommentRepo, StoryRepo, GroupRepo, NotificationRepo, AdminRepo, StorageRepo
    InteractionCache.kt       Bulk-fetch cache for liked/saved posts and liked comments
  ui/
    AppViewModel.kt           Global theme, locale, Supabase config, auth session, unread counts
    components/               AppBackdrop, GlassCard, AppAvatar, PostCard, MediaBlock (Coil + Media3), ReportSheet, UserActionsSheet
    screens/
      auth/                   SetupScreen, Splash, Welcome, Login, Register, ForgotPassword, Banned, Retry
      shell/                  RootShell (adaptive floating glass bottom bar / NavigationRail + sealed backstack)
      feed/                   HomeScreen (All/Following, StoriesBar, paginated LazyColumn)
      stories/                StoriesBar, StoryViewerScreen, CreateStoryScreen
      post/                   CreatePostScreen, PostDetailScreen (nested replies & anonymous comments)
      explore/                ExploreScreen (search posts/users/groups, trending, suggestions)
      groups/                 GroupsScreen, CreateGroupScreen, GroupDetailScreen, GroupMembersScreen, GroupRequestsScreen
      notifications/          NotificationsScreen (pull-to-refresh, unread badge, mark all read)
      profile/                ProfileScreen, EditProfileScreen, FollowListScreen
      settings/               SettingsScreen, ChangePasswordScreen, BlockedAccountsScreen
      admin/                  AdminDashboardScreen, AdminUsersScreen, AdminPostsScreen, AdminGroupsScreen, AdminReportsScreen
supabase/migrations/          20260101000000_init.sql (schema, RLS, views, RPCs, storage bucket)
```

## 2) Supabase Setup

1. Create a project at <https://supabase.com>.
2. Open **SQL Editor → New query**, paste `supabase/migrations/20260101000000_init.sql`, and click **Run**.
3. Under **Authentication → Providers → Email**, enable Email authentication.
4. Copy your **Project URL** and **anon public key** from **Settings → API** (never use `service_role` in the app).
5. Either set `SUPABASE_URL` and `SUPABASE_ANON_KEY` in the AI Studio **Secrets panel** / `.env`, or leave them blank and enter them in the in-app **Setup** screen on first launch.
6. After registering your account, promote yourself to admin in SQL Editor:
   ```sql
   update public.profiles set role = 'admin' where username = 'your_username';
   ```

## 3) Building

- **Android Studio / Gradle**: Open the project root and build the `:app` module (`./gradlew :app:assembleDebug` or `./gradlew :app:assembleRelease`).
- **GitHub Actions (Automated APK)**: Pushing to `main` or manually triggering **Build Android APK** in the **Actions** tab builds an installable `fadfada-android.apk` artifact using JDK 21, Android SDK 36, and the project Gradle wrapper. Add `SUPABASE_URL` and `SUPABASE_ANON_KEY` under **Settings → Secrets and variables → Actions** (no secrets are stored in code or the workflow).
- **Media selection**: Uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- **Minimum SDK**: Android 7.0+ (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`).

## 4) Optional SQL Migrations

In addition to `20260101000000_init.sql`, run these idempotent migrations in Supabase **SQL Editor** to enable the newer social interactions:
- `supabase/migrations/20260102000000_story_reactions.sql` — Story reactions.
- `supabase/migrations/20260103000000_polls_and_messages.sql` — Poll vote storage (`poll_votes`) and direct messages (`messages`).

## 5) Features & Notes

- **Included**: 5-slot floating glass bottom bar (Home, Explore, central Create sheet, Groups, My Account), independent Messages & Notifications header icons, Stories bar, Public & Following home tabs, Explore (global search, tags & interests, suggested users, trending posts), Create sheet (text, photo/video, polls, anonymous), Groups (My Groups, Discover, Create, Manage), Profile (account info, My Posts, Saved Posts, follow lists, Account & Privacy Settings), dark/light/system theme, live AR/EN with RTL/LTR, blocks, reports, and admin panel.
- **Not included** (matching the original repository): Push notifications (FCM), live Realtime subscriptions, automatic Storage file cleanup on post/story deletion, and scheduled `cleanup_expired_stories()` cron job.

