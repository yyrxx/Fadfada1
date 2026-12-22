package com.fadfada.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.fadfada.core.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.time.Instant

fun errorCode(e: Throwable): String {
    if (e is SupabaseException) {
        val m = e.message.lowercase()
        when (e.kind) {
            "auth" -> {
                if (m.contains("invalid login") || m.contains("invalid credentials")) return "auth_invalid"
                if (m.contains("already registered") || m.contains("already been registered")) return "email_in_use"
                if (m.contains("password") && m.contains("6")) return "weak_password"
                if (m.contains("email not confirmed")) return "email_unconfirmed"
                if (m.contains("rate limit")) return "rate_limited"
                return "unknown"
            }
            "postgrest" -> {
                if (e.code == "42501") return if (m.contains("blocked")) "blocked_action" else "no_permission"
                if (e.code == "23505") return "duplicate"
                if (m.contains("blocked")) return "blocked_action"
                return "unknown"
            }
            "storage" -> {
                if (m.contains("exceeded") || e.statusCode == 413) return "too_large"
                if (m.contains("mime")) return "bad_type"
                return "upload_failed"
            }
            "network" -> return "network"
        }
    }
    return "unknown"
}

fun describeError(e: Throwable, tr: (String) -> String): String {
    val key = when (errorCode(e)) {
        "auth_invalid" -> "invalidCredentials"
        "email_in_use" -> "emailInUse"
        "weak_password" -> "weakPassword"
        "email_unconfirmed" -> "emailUnconfirmed"
        "rate_limited" -> "rateLimited"
        "no_permission" -> "noPermission"
        "duplicate" -> "duplicateEntry"
        "blocked_action" -> "blockedAction"
        "too_large" -> "fileTooLarge"
        "bad_type" -> "badFileType"
        "upload_failed" -> "uploadFailed"
        "network" -> "networkError"
        else -> "errorOccurred"
    }
    return tr(key)
}

fun describeErrorDetailed(e: Throwable, tr: (String) -> String): String {
    val base = describeError(e, tr)
    val detail = if (e is SupabaseException) {
        listOfNotNull(e.code?.takeIf { it.isNotBlank() }, e.message.takeIf { it.isNotBlank() })
            .joinToString(": ")
    } else {
        e.message.orEmpty()
    }
    return if (detail.isNotBlank()) "$base ($detail)" else base
}

private fun inFilter(ids: List<String>): String =
    "in.(${ids.joinToString(",")})"

// ---------------------------------------------------------------------------
object AuthRepo {
    suspend fun signIn(email: String, password: String): AuthSession =
        SupabaseClient.signIn(email, password)

    suspend fun signUp(
        email: String,
        password: String,
        username: String,
        displayName: String,
        locale: String = "ar",
    ): AuthSession? = SupabaseClient.signUp(email, password, username, displayName, locale)

    suspend fun signOut() = SupabaseClient.signOut()

    suspend fun resetPassword(email: String) = SupabaseClient.recoverPassword(email)

    suspend fun changePassword(password: String) = SupabaseClient.updatePassword(password)

    suspend fun requestAccountDeletionOtp(email: String) =
        SupabaseClient.requestAccountDeletionOtp(email)

    suspend fun deleteAccount(email: String, otp: String) =
        SupabaseClient.deleteAccount(email, otp)

    suspend fun isUsernameFree(username: String): Boolean {
        val result = SupabaseClient.rpc(
            "is_username_available",
            buildJsonObject { put("p_username", username.trim()) },
        )
        return (result as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull() == true
    }
}

// ---------------------------------------------------------------------------
object ProfileRepo {
    suspend fun byId(id: String): Profile? {
        val visible = SupabaseClient.selectSingleOrNull(
            table = "profiles",
            filters = listOf("id" to "eq.$id"),
        )
        if (visible != null) return Profile.fromJson(visible)

        // Private profiles expose only the minimum identity needed to send a
        // follow request; posts and the rest of the profile remain protected.
        val preview = SupabaseClient.rpc(
            function = "private_profile_preview",
            params = buildJsonObject { put("p_user_id", id) },
        ).asObjectOrNull() ?: return null
        return Profile.fromJson(preview)
    }

    suspend fun byIds(ids: List<String>): Map<String, Profile> {
        val unique = ids.filter { it.isNotBlank() }.distinct()
        if (unique.isEmpty()) return emptyMap()
        val rows = SupabaseClient.select(
            table = "profiles",
            filters = listOf("id" to inFilter(unique)),
        )
        return rows.map { Profile.fromJson(it) }.associateBy { it.id }
    }

    suspend fun search(q: String, limit: Int = 24, offset: Int = 0): List<Profile> {
        val term = q.trim()
        val rows = SupabaseClient.select(
            table = "profiles",
            filters = listOf("or" to "(username.ilike.*$term*,display_name.ilike.*$term*)"),
            order = "followers_count.desc",
            limit = limit,
            offset = offset,
        )
        return rows.map { Profile.fromJson(it) }
    }

    suspend fun suggestions(limit: Int = 20): List<Profile> {
        val me = SupabaseClient.currentUserId
        val following = SocialRepo.followingIds()
        val exclude = (following + listOfNotNull(me)).distinct()
        val filters = if (exclude.isNotEmpty()) {
            listOf("id" to "not.in.(${exclude.joinToString(",")})")
        } else {
            emptyList()
        }
        val rows = SupabaseClient.select(
            table = "profiles",
            filters = filters,
            order = "created_at.desc",
            limit = limit,
        )
        return rows.map { Profile.fromJson(it) }.shuffled()
    }

    suspend fun createFallback(id: String, username: String, displayName: String): Profile? {
        val body = buildJsonObject {
            put("id", id)
            put("username", username)
            put("display_name", displayName)
        }
        return SupabaseClient.insert(
            table = "profiles",
            body = body,
            returning = true,
        ).firstOrNull()?.let { Profile.fromJson(it) }
    }

    suspend fun update(patch: JsonObject) {
        val me = SupabaseClient.currentUserId ?: throw SupabaseException("auth", message = "Not signed in")
        SupabaseClient.update(
            table = "profiles",
            body = patch,
            filters = listOf("id" to "eq.$me"),
        )
    }

    suspend fun updatePresence(isOnline: Boolean) {
        if (SupabaseClient.currentUserId.isNullOrBlank()) return
        SupabaseClient.rpc(
            function = "set_my_presence",
            params = buildJsonObject { put("p_is_online", isOnline) },
        )
    }

    suspend fun followerIds(userId: String): List<String> =
        SupabaseClient.select(
            table = "follows",
            columns = "follower_id",
            filters = listOf("following_id" to "eq.$userId"),
        ).map { it.str("follower_id") }.filter { it.isNotEmpty() }

    suspend fun followingIdsOf(userId: String): List<String> =
        SupabaseClient.select(
            table = "follows",
            columns = "following_id",
            filters = listOf("follower_id" to "eq.$userId"),
        ).map { it.str("following_id") }.filter { it.isNotEmpty() }
}

// ---------------------------------------------------------------------------
object SocialRepo {
    suspend fun isFollowing(userId: String): Boolean {
        val me = SupabaseClient.currentUserId ?: return false
        return SupabaseClient.select(
            table = "follows",
            columns = "follower_id",
            filters = listOf("follower_id" to "eq.$me", "following_id" to "eq.$userId"),
            limit = 1,
        ).isNotEmpty()
    }

    suspend fun followingIds(): List<String> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        return SupabaseClient.select(
            table = "follows",
            columns = "following_id",
            filters = listOf("follower_id" to "eq.$me"),
        ).map { it.str("following_id") }.filter { it.isNotEmpty() }
    }

    /**
     * Public accounts are followed immediately. Private accounts create a pending
     * follow request and are not added to follows until the owner accepts it.
     * Returns "following" or "pending".
     */
    suspend fun follow(userId: String): String {
        val result = SupabaseClient.rpc(
            function = "request_follow",
            params = buildJsonObject { put("p_user_id", userId) },
        )
        return result.toString().trim('"').ifBlank { "following" }
    }

    suspend fun followRequestStatus(userId: String): String {
        val me = SupabaseClient.currentUserId ?: return "none"
        val row = SupabaseClient.selectSingleOrNull(
            table = "follow_requests",
            filters = listOf("follower_id" to "eq.$me", "following_id" to "eq.$userId"),
        ) ?: return if (isFollowing(userId)) "following" else "none"
        return row.str("status").ifBlank { "none" }
    }

    suspend fun pendingFollowRequests(): List<JsonObject> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        return SupabaseClient.select(
            table = "follow_requests",
            filters = listOf("following_id" to "eq.$me", "status" to "eq.pending"),
            order = "created_at.desc",
            limit = 100,
        )
    }

    suspend fun respondFollowRequest(followerId: String, accept: Boolean) {
        SupabaseClient.rpc(
            function = "respond_follow_request",
            params = buildJsonObject {
                put("p_follower_id", followerId)
                put("p_accept", accept)
            },
        )
    }

    suspend fun unfollow(userId: String) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.delete(
            table = "follows",
            filters = listOf("follower_id" to "eq.$me", "following_id" to "eq.$userId"),
        )
        SupabaseClient.delete(
            table = "follow_requests",
            filters = listOf("follower_id" to "eq.$me", "following_id" to "eq.$userId"),
        )
    }

    suspend fun likedPostIds(ids: List<String>): Set<String> {
        val me = SupabaseClient.currentUserId ?: return emptySet()
        if (ids.isEmpty()) return emptySet()
        return SupabaseClient.select(
            table = "post_likes",
            columns = "post_id",
            filters = listOf("user_id" to "eq.$me", "post_id" to inFilter(ids)),
        ).map { it.str("post_id") }.toSet()
    }

    suspend fun savedPostIds(ids: List<String>): Set<String> {
        val me = SupabaseClient.currentUserId ?: return emptySet()
        if (ids.isEmpty()) return emptySet()
        return SupabaseClient.select(
            table = "saves",
            columns = "post_id",
            filters = listOf("user_id" to "eq.$me", "post_id" to inFilter(ids)),
        ).map { it.str("post_id") }.toSet()
    }

    suspend fun likePost(postId: String, like: Boolean) {
        val me = SupabaseClient.currentUserId ?: return
        if (like) {
            try {
                SupabaseClient.insert(
                    table = "post_likes",
                    body = buildJsonObject {
                        put("post_id", postId)
                        put("user_id", me)
                    },
                )
            } catch (e: SupabaseException) {
                if (e.code != "23505") throw e
            }
        } else {
            SupabaseClient.delete(
                table = "post_likes",
                filters = listOf("post_id" to "eq.$postId", "user_id" to "eq.$me"),
            )
        }
    }

    suspend fun savePost(postId: String, save: Boolean) {
        val me = SupabaseClient.currentUserId
            ?: throw SupabaseException("auth", message = "Not signed in")
        if (save) {
            try {
                SupabaseClient.insert(
                    table = "saves",
                    body = buildJsonObject {
                        put("post_id", postId)
                        put("user_id", me)
                    },
                )
            } catch (e: SupabaseException) {
                if (e.code != "23505") throw e
            }
        } else {
            SupabaseClient.delete(
                table = "saves",
                filters = listOf("post_id" to "eq.$postId", "user_id" to "eq.$me"),
            )
        }
    }

    suspend fun blockedIds(): List<String> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        return SupabaseClient.select(
            table = "blocks",
            columns = "blocked_id",
            filters = listOf("blocker_id" to "eq.$me"),
        ).map { it.str("blocked_id") }.filter { it.isNotEmpty() }
    }

    suspend fun isBlocked(userId: String): Boolean = blockedIds().contains(userId)

    suspend fun block(userId: String) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.insert(
            table = "blocks",
            body = buildJsonObject {
                put("blocker_id", me)
                put("blocked_id", userId)
            },
        )
    }

    suspend fun unblock(userId: String) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.delete(
            table = "blocks",
            filters = listOf("blocker_id" to "eq.$me", "blocked_id" to "eq.$userId"),
        )
    }

    suspend fun report(
        targetType: String,
        targetId: String,
        reason: String,
        details: String = "",
    ) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.insert(
            table = "reports",
            body = buildJsonObject {
                put("reporter_id", me)
                put("target_type", targetType)
                put("target_id", targetId)
                put("reason", reason)
                put("details", details)
            },
        )
    }
}

// ---------------------------------------------------------------------------
object PostRepo {
    suspend fun feed(
        offset: Int = 0,
        limit: Int = 12,
        groupId: String? = null,
        authorId: String? = null,
        mediaType: String? = null,
        followingOnly: Boolean = false,
    ): List<Post> {
        val filters = mutableListOf<Pair<String, String>>()
        if (groupId != null) filters.add("group_id" to "eq.$groupId")
        if (authorId != null) filters.add("author_id" to "eq.$authorId")
        if (mediaType != null) filters.add("media_type" to "eq.$mediaType")
        if (followingOnly) {
            val ids = SocialRepo.followingIds().toMutableList()
            SupabaseClient.currentUserId?.let { if (!ids.contains(it)) ids.add(it) }
            if (ids.isEmpty()) return emptyList()
            filters.add("author_id" to inFilter(ids))
        }
        val rows = SupabaseClient.select(
            table = "posts_feed",
            filters = filters,
            order = "created_at.desc",
            limit = limit,
            offset = offset,
        )
        return rows.map { Post.fromJson(it) }
    }

    suspend fun trending(limit: Int = 20): List<Post> =
        SupabaseClient.select(
            table = "posts_feed",
            order = "like_count.desc",
            limit = limit,
        ).map { Post.fromJson(it) }

    suspend fun search(q: String, limit: Int = 20, offset: Int = 0): List<Post> =
        SupabaseClient.select(
            table = "posts_feed",
            filters = listOf("content" to "ilike.*${q.trim()}*"),
            order = "created_at.desc",
            limit = limit,
            offset = offset,
        ).map { Post.fromJson(it) }

    suspend fun myAnonymousPosts(limit: Int = 30): List<Post> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        return SupabaseClient.select(
            table = "posts",
            filters = listOf("author_id" to "eq.$me", "is_anonymous" to "eq.true"),
            order = "created_at.desc",
            limit = limit,
        ).map { Post.fromJson(it) }
    }

    suspend fun byId(id: String): Post? =
        SupabaseClient.selectSingleOrNull(
            table = "posts_feed",
            filters = listOf("id" to "eq.$id"),
        )?.let { Post.fromJson(it) }

    suspend fun savedPosts(limit: Int = 40): List<Post> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        val rows = try {
            SupabaseClient.select(
                table = "saves",
                columns = "post_id,created_at",
                filters = listOf("user_id" to "eq.$me"),
                order = "created_at.desc",
                limit = limit,
            )
        } catch (e: SupabaseException) {
            if (e.code == "42703" || e.message.contains("created_at", ignoreCase = true)) {
                SupabaseClient.select(
                    table = "saves",
                    columns = "post_id",
                    filters = listOf("user_id" to "eq.$me"),
                    limit = limit,
                )
            } else {
                throw e
            }
        }
        val ids = rows.map { it.str("post_id") }.filter { it.isNotEmpty() }.distinct()
        if (ids.isEmpty()) return emptyList()
        val fetched = SupabaseClient.select(
            table = "posts_feed",
            filters = listOf("id" to inFilter(ids)),
        ).map { Post.fromJson(it) }.associateBy { it.id }
        return ids.mapNotNull { fetched[it] }
    }

    suspend fun create(
        content: String,
        mediaUrl: String? = null,
        mediaType: String? = null,
        anonymous: Boolean = false,
        groupId: String? = null,
    ): String {
        val me = SupabaseClient.currentUserId ?: throw SupabaseException("auth", message = "Not signed in")
        val body = buildJsonObject {
            put("author_id", me)
            put("content", content.trim())
            put("media_url", if (mediaUrl == null) JsonNull else JsonPrimitive(mediaUrl))
            put("media_type", if (mediaType == null) JsonNull else JsonPrimitive(mediaType))
            put("is_anonymous", anonymous)
            put("group_id", if (groupId == null) JsonNull else JsonPrimitive(groupId))
        }
        val row = SupabaseClient.insert(
            table = "posts",
            body = body,
            returning = true,
            selectColumns = "id",
        ).firstOrNull()
        return row?.str("id") ?: ""
    }

    suspend fun delete(postId: String) =
        SupabaseClient.delete(
            table = "posts",
            filters = listOf("id" to "eq.$postId"),
        )
}

// ---------------------------------------------------------------------------
object CommentRepo {
    suspend fun list(postId: String, limit: Int = 200): List<Comment> =
        SupabaseClient.select(
            table = "comments_feed",
            filters = listOf("post_id" to "eq.$postId"),
            order = "created_at.asc",
            limit = limit,
        ).map { Comment.fromJson(it) }

    suspend fun add(
        postId: String,
        content: String,
        anonymous: Boolean = false,
        parentId: String? = null,
    ) {
        val me = SupabaseClient.currentUserId ?: return
        val body = buildJsonObject {
            put("post_id", postId)
            put("author_id", me)
            put("parent_id", if (parentId == null) JsonNull else JsonPrimitive(parentId))
            put("content", content.trim())
            put("is_anonymous", anonymous)
        }
        SupabaseClient.insert(table = "comments", body = body)
    }

    suspend fun delete(id: String) =
        SupabaseClient.delete(table = "comments", filters = listOf("id" to "eq.$id"))

    suspend fun likedIds(ids: List<String>): Set<String> {
        val me = SupabaseClient.currentUserId ?: return emptySet()
        if (ids.isEmpty()) return emptySet()
        return SupabaseClient.select(
            table = "comment_likes",
            columns = "comment_id",
            filters = listOf("user_id" to "eq.$me", "comment_id" to inFilter(ids)),
        ).map { it.str("comment_id") }.toSet()
    }

    suspend fun like(commentId: String, like: Boolean) {
        val me = SupabaseClient.currentUserId ?: return
        if (like) {
            try {
                SupabaseClient.insert(
                    table = "comment_likes",
                    body = buildJsonObject {
                        put("comment_id", commentId)
                        put("user_id", me)
                    },
                )
            } catch (e: SupabaseException) {
                if (e.code != "23505") throw e
            }
        } else {
            SupabaseClient.delete(
                table = "comment_likes",
                filters = listOf("comment_id" to "eq.$commentId", "user_id" to "eq.$me"),
            )
        }
    }
}

// ---------------------------------------------------------------------------
object StoryRepo {
    suspend fun active(): List<Story> =
        SupabaseClient.select(
            table = "stories_active",
            order = "created_at.asc",
        ).map { Story.fromJson(it) }

    suspend fun mine(): List<Story> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        val nowIso = Instant.now().toString()
        return SupabaseClient.select(
            table = "stories",
            filters = listOf("author_id" to "eq.$me", "expires_at" to "gt.$nowIso"),
            order = "created_at.desc",
        ).map { Story.fromJson(it) }
    }

    suspend fun create(
        mediaUrl: String,
        mediaType: String,
        caption: String = "",
    ) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.insert(
            table = "stories",
            body = buildJsonObject {
                put("author_id", me)
                put("media_url", mediaUrl)
                put("media_type", mediaType)
                put("caption", caption.trim())
            },
        )
    }

    suspend fun delete(id: String) =
        SupabaseClient.delete(table = "stories", filters = listOf("id" to "eq.$id"))

    suspend fun markViewed(id: String) {
        SupabaseClient.rpc("mark_story_viewed", buildJsonObject { put("p_story", id) })
    }

    suspend fun viewers(storyId: String): List<StoryViewer> {
        val viewRows = SupabaseClient.select(
            table = "story_views",
            columns = "viewer_id,viewed_at",
            filters = listOf("story_id" to "eq.$storyId"),
            order = "viewed_at.desc",
        )
        val reactionsMap = try {
            SupabaseClient.select(
                table = "story_reactions",
                columns = "user_id,emoji",
                filters = listOf("story_id" to "eq.$storyId"),
            ).associate { it.str("user_id") to it.str("emoji") }
        } catch (_: Throwable) {
            emptyMap()
        }
        val allIds = (viewRows.map { it.str("viewer_id") } + reactionsMap.keys).distinct().filter { it.isNotEmpty() }
        val profiles = ProfileRepo.byIds(allIds)
        val seen = mutableSetOf<String>()
        val result = mutableListOf<StoryViewer>()
        viewRows.forEach { r ->
            val uid = r.str("viewer_id")
            if (uid.isNotEmpty() && seen.add(uid)) {
                val p = profiles[uid]
                result.add(
                    StoryViewer(
                        userId = uid,
                        username = p?.username ?: "",
                        displayName = p?.displayName ?: p?.username ?: "",
                        avatarUrl = p?.avatarUrl,
                        viewedAtMillis = r.dateMillis("viewed_at"),
                        reaction = reactionsMap[uid],
                    ),
                )
            }
        }
        reactionsMap.forEach { (uid, emoji) ->
            if (uid.isNotEmpty() && seen.add(uid)) {
                val p = profiles[uid]
                result.add(
                    StoryViewer(
                        userId = uid,
                        username = p?.username ?: "",
                        displayName = p?.displayName ?: p?.username ?: "",
                        avatarUrl = p?.avatarUrl,
                        viewedAtMillis = System.currentTimeMillis(),
                        reaction = emoji,
                    ),
                )
            }
        }
        return result
    }

    suspend fun myReaction(storyId: String): String? {
        val me = SupabaseClient.currentUserId ?: return null
        return try {
            SupabaseClient.selectSingleOrNull(
                table = "story_reactions",
                columns = "emoji",
                filters = listOf("story_id" to "eq.$storyId", "user_id" to "eq.$me"),
            )?.strOrNull("emoji")
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun react(storyId: String, emoji: String) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.insert(
            table = "story_reactions",
            body = buildJsonObject {
                put("story_id", storyId)
                put("user_id", me)
                put("emoji", emoji)
            },
            upsert = true,
        )
    }
}

// ---------------------------------------------------------------------------
object GroupRepo {
    suspend fun mine(): List<GroupModel> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        val rows = SupabaseClient.select(
            table = "group_members",
            columns = "group_id,role",
            filters = listOf("user_id" to "eq.$me"),
        )
        val roles = rows.associate { it.str("group_id") to it.str("role") }.toMutableMap()
        val ownedGroups = try {
            SupabaseClient.select(
                table = "groups",
                filters = listOf("owner_id" to "eq.$me"),
            )
        } catch (_: Throwable) {
            emptyList()
        }
        val memberGroups = if (roles.isNotEmpty()) {
            SupabaseClient.select(
                table = "groups",
                filters = listOf("id" to inFilter(roles.keys.toList())),
            )
        } else {
            emptyList()
        }
        val merged = linkedMapOf<String, JsonObject>()
        memberGroups.forEach { merged[it.str("id")] = it }
        ownedGroups.forEach { row ->
            val gid = row.str("id")
            if (gid.isNotEmpty()) {
                merged.putIfAbsent(gid, row)
                if (roles[gid].isNullOrBlank()) roles[gid] = "owner"
            }
        }
        return merged.values.map { GroupModel.fromJson(it, myRole = roles[it.str("id")]) }
    }

    suspend fun discover(q: String = "", limit: Int = 30, offset: Int = 0): List<GroupModel> {
        val term = q.trim()
        val filters = if (term.isNotEmpty()) {
            listOf("or" to "(name.ilike.*$term*,description.ilike.*$term*)")
        } else {
            emptyList()
        }
        return SupabaseClient.select(
            table = "groups",
            filters = filters,
            order = "member_count.desc",
            limit = limit,
            offset = offset,
        ).map { GroupModel.fromJson(it) }
    }

    suspend fun byId(id: String): GroupModel? {
        val row = SupabaseClient.selectSingleOrNull(
            table = "groups",
            filters = listOf("id" to "eq.$id"),
        ) ?: return null
        val me = SupabaseClient.currentUserId
        var role: String? = null
        var pending: String? = null
        if (me != null) {
            val m = SupabaseClient.selectSingleOrNull(
                table = "group_members",
                columns = "role",
                filters = listOf("group_id" to "eq.$id", "user_id" to "eq.$me"),
            )
            role = m?.strOrNull("role")
            if (role == null && row.str("owner_id") == me) {
                role = "owner"
                try {
                    SupabaseClient.insert(
                        table = "group_members",
                        body = buildJsonObject {
                            put("group_id", id)
                            put("user_id", me)
                            put("role", "owner")
                        },
                        ignoreDuplicates = true,
                    )
                } catch (_: Throwable) {
                }
            }
            if (role == null) {
                val req = SupabaseClient.selectSingleOrNull(
                    table = "group_join_requests",
                    columns = "status",
                    filters = listOf("group_id" to "eq.$id", "user_id" to "eq.$me"),
                )
                pending = req?.strOrNull("status")
            }
        }
        return GroupModel.fromJson(row, myRole = role, pendingStatus = pending)
    }

    suspend fun members(groupId: String): List<GroupMember> {
        val list = SupabaseClient.select(
            table = "group_members",
            columns = "user_id,role,joined_at",
            filters = listOf("group_id" to "eq.$groupId"),
            order = "joined_at.asc",
        )
        val profiles = ProfileRepo.byIds(list.map { it.str("user_id") })
        return list.map { r ->
            val id = r.str("user_id")
            val p = profiles[id]
            GroupMember(
                userId = id,
                role = r.str("role"),
                username = p?.username ?: "",
                displayName = p?.displayName ?: "",
                avatarUrl = p?.avatarUrl,
                joinedAtMillis = r.dateMillis("joined_at"),
            )
        }
    }

    suspend fun requests(groupId: String): List<JoinRequest> {
        val list = SupabaseClient.select(
            table = "group_join_requests",
            columns = "id,user_id,status,created_at",
            filters = listOf("group_id" to "eq.$groupId", "status" to "eq.pending"),
            order = "created_at.asc",
        )
        val profiles = ProfileRepo.byIds(list.map { it.str("user_id") })
        return list.map { r ->
            val id = r.str("user_id")
            val p = profiles[id]
            JoinRequest(
                id = r.str("id"),
                userId = id,
                username = p?.username ?: "",
                displayName = p?.displayName ?: "",
                avatarUrl = p?.avatarUrl,
                status = r.str("status"),
                createdAtMillis = r.dateMillis("created_at"),
            )
        }
    }

    suspend fun join(groupId: String): String {
        return try {
            val res = SupabaseClient.rpc("join_group", buildJsonObject { put("p_group", groupId) })
            (res as? JsonPrimitive)?.contentOrNull ?: ""
        } catch (rpcError: SupabaseException) {
            val missingFn = rpcError.code == "PGRST202" || rpcError.code == "42883" ||
                rpcError.message.contains("join_group", ignoreCase = true)
            if (!missingFn) throw rpcError
            val me = SupabaseClient.currentUserId
                ?: throw SupabaseException("auth", message = "Not signed in")
            val g = byId(groupId) ?: throw rpcError
            if (g.isPrivate && g.ownerId != me) {
                SupabaseClient.insert(
                    table = "group_join_requests",
                    body = buildJsonObject {
                        put("group_id", groupId)
                        put("user_id", me)
                        put("status", "pending")
                    },
                    ignoreDuplicates = true,
                )
                "requested"
            } else {
                SupabaseClient.insert(
                    table = "group_members",
                    body = buildJsonObject {
                        put("group_id", groupId)
                        put("user_id", me)
                        put("role", if (g.ownerId == me) "owner" else "member")
                    },
                    ignoreDuplicates = true,
                )
                "joined"
            }
        }
    }

    suspend fun respond(requestId: String, accept: Boolean) {
        SupabaseClient.rpc(
            "respond_join_request",
            buildJsonObject {
                put("p_request", requestId)
                put("p_accept", accept)
            },
        )
    }

    suspend fun leave(groupId: String) {
        SupabaseClient.rpc("leave_group", buildJsonObject { put("p_group", groupId) })
    }

    suspend fun removeMember(groupId: String, userId: String) {
        SupabaseClient.rpc(
            "remove_group_member",
            buildJsonObject {
                put("p_group", groupId)
                put("p_user", userId)
            },
        )
    }

    suspend fun promote(groupId: String, userId: String) {
        SupabaseClient.rpc(
            "promote_member",
            buildJsonObject {
                put("p_group", groupId)
                put("p_user", userId)
            },
        )
    }

    suspend fun create(
        name: String,
        description: String = "",
        isPrivate: Boolean = false,
        avatarUrl: String? = null,
    ): String {
        val cleanName = name.trim().take(60)
        val cleanDesc = description.trim().take(400)
        return try {
            val res = SupabaseClient.rpc(
                "create_group",
                buildJsonObject {
                    put("p_name", cleanName)
                    put("p_description", cleanDesc)
                    put("p_is_private", isPrivate)
                    put("p_avatar", if (avatarUrl == null) JsonNull else JsonPrimitive(avatarUrl))
                },
            )
            val id = (res as? JsonPrimitive)?.contentOrNull?.trim()?.trim('"').orEmpty()
            if (id.isNotEmpty()) id else ""
        } catch (rpcError: SupabaseException) {
            val fallbackAllowed = rpcError.code == "PGRST202" || rpcError.code == "PGRST203" ||
                rpcError.code == "42883" ||
                rpcError.message.contains("create_group", ignoreCase = true) ||
                rpcError.message.contains("could not find the function", ignoreCase = true)
            if (!fallbackAllowed) throw rpcError
            val me = SupabaseClient.currentUserId
                ?: throw SupabaseException("auth", message = "Not signed in")
            val row = SupabaseClient.insert(
                table = "groups",
                body = buildJsonObject {
                    put("owner_id", me)
                    put("name", cleanName)
                    put("description", cleanDesc)
                    put("is_private", isPrivate)
                    put("avatar_url", if (avatarUrl == null) JsonNull else JsonPrimitive(avatarUrl))
                },
                returning = true,
                selectColumns = "id",
            ).firstOrNull()
            val gid = row?.str("id").orEmpty()
            if (gid.isNotEmpty()) {
                try {
                    SupabaseClient.insert(
                        table = "group_members",
                        body = buildJsonObject {
                            put("group_id", gid)
                            put("user_id", me)
                            put("role", "owner")
                        },
                    )
                } catch (_: Throwable) {
                }
            }
            gid
        }
    }

    suspend fun delete(groupId: String) {
        SupabaseClient.rpc("delete_group", buildJsonObject { put("p_group", groupId) })
    }
}

// ---------------------------------------------------------------------------
object NotificationRepo {
    suspend fun list(limit: Int = 40, offset: Int = 0): List<AppNotification> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        val list = SupabaseClient.select(
            table = "notifications",
            columns = "id,type,actor_id,post_id,comment_id,group_id,is_read,created_at",
            filters = listOf("user_id" to "eq.$me"),
            order = "created_at.desc",
            limit = limit,
            offset = offset,
        )
        val actors = ProfileRepo.byIds(list.mapNotNull { it.strOrNull("actor_id") })
        return list.map { r ->
            val actorId = r.strOrNull("actor_id")
            val p = actorId?.let { actors[it] }
            AppNotification(
                id = r.str("id"),
                type = r.str("type"),
                actorId = actorId,
                actorUsername = p?.username,
                actorDisplayName = p?.displayName,
                actorAvatarUrl = p?.avatarUrl,
                postId = r.strOrNull("post_id"),
                groupId = r.strOrNull("group_id"),
                isRead = r.bool("is_read"),
                createdAtMillis = r.dateMillis("created_at"),
            )
        }
    }

    suspend fun unreadCount(): Int {
        val me = SupabaseClient.currentUserId ?: return 0
        return SupabaseClient.select(
            table = "notifications",
            columns = "id",
            filters = listOf("user_id" to "eq.$me", "is_read" to "eq.false"),
            limit = 99,
        ).size
    }

    suspend fun markAllRead() {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.update(
            table = "notifications",
            body = buildJsonObject { put("is_read", true) },
            filters = listOf("user_id" to "eq.$me", "is_read" to "eq.false"),
        )
    }

    suspend fun markRead(id: String) {
        SupabaseClient.update(
            table = "notifications",
            body = buildJsonObject { put("is_read", true) },
            filters = listOf("id" to "eq.$id"),
        )
    }
}

// ---------------------------------------------------------------------------
object AdminRepo {
    suspend fun stats(): AdminStats {
        val res = SupabaseClient.rpc("admin_stats").asObjectOrNull()
        return if (res != null) AdminStats.fromJson(res) else AdminStats()
    }

    suspend fun users(q: String = "", limit: Int = 60, offset: Int = 0): List<Profile> {
        val term = q.trim()
        val filters = if (term.isNotEmpty()) {
            listOf("or" to "(username.ilike.*$term*,display_name.ilike.*$term*)")
        } else {
            emptyList()
        }
        return SupabaseClient.select(
            table = "profiles",
            filters = filters,
            order = "created_at.desc",
            limit = limit,
            offset = offset,
        ).map { Profile.fromJson(it) }
    }

    suspend fun setBan(userId: String, banned: Boolean, reason: String? = null) {
        SupabaseClient.rpc(
            "admin_ban_user",
            buildJsonObject {
                put("p_user", userId)
                put("p_banned", banned)
                put("p_reason", if (reason.isNullOrBlank()) JsonNull else JsonPrimitive(reason))
            },
        )
    }

    suspend fun setRole(userId: String, role: String) {
        SupabaseClient.rpc(
            "admin_set_role",
            buildJsonObject {
                put("p_user", userId)
                put("p_role", role)
            },
        )
    }

    suspend fun hidePost(postId: String, hidden: Boolean) {
        SupabaseClient.rpc(
            "admin_hide_post",
            buildJsonObject {
                put("p_post", postId)
                put("p_hidden", hidden)
            },
        )
    }

    suspend fun deletePost(postId: String) {
        SupabaseClient.rpc("admin_delete_post", buildJsonObject { put("p_post", postId) })
    }

    suspend fun deleteGroup(groupId: String) {
        SupabaseClient.rpc("admin_delete_group", buildJsonObject { put("p_group", groupId) })
    }

    suspend fun allPosts(limit: Int = 60, offset: Int = 0): List<Post> =
        SupabaseClient.select(
            table = "posts",
            columns = "id,content,media_url,media_type,is_anonymous,like_count,comment_count,save_count,group_id,created_at,author_id,is_hidden",
            order = "created_at.desc",
            limit = limit,
            offset = offset,
        ).map { Post.fromJson(it) }

    suspend fun reports(status: String = "open", limit: Int = 40): List<ReportItem> {
        val list = SupabaseClient.select(
            table = "reports",
            columns = "id,reporter_id,target_type,target_id,reason,details,status,created_at",
            filters = listOf("status" to "eq.$status"),
            order = "created_at.desc",
            limit = limit,
        )
        val profiles = ProfileRepo.byIds(list.map { it.str("reporter_id") })
        return list.map { r ->
            val item = ReportItem.fromJson(r)
            item.copy(reporterUsername = profiles[item.reporterId]?.username)
        }
    }

    suspend fun resolveReport(id: String, status: String) {
        SupabaseClient.rpc(
            "admin_resolve_report",
            buildJsonObject {
                put("p_report", id)
                put("p_status", status)
            },
        )
    }
}

// ---------------------------------------------------------------------------
object StorageRepo {
    suspend fun uploadUri(context: Context, uri: Uri, kind: String): String =
        withContext(Dispatchers.IO) {
            val me = SupabaseClient.currentUserId
                ?: throw SupabaseException("auth", message = "not authenticated")
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "image/jpeg"
            val name = queryFileName(context, uri) ?: "file"
            val dot = name.lastIndexOf('.')
            val ext = if (dot >= 0) name.substring(dot).lowercase() else extForMime(mime)
            val path = "$kind/$me/${System.currentTimeMillis()}$ext"
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw SupabaseException("storage", message = "Could not read selected file")
            SupabaseClient.uploadBinary(
                bucket = AppConfig.MEDIA_BUCKET,
                path = path,
                bytes = bytes,
                contentType = mime,
            )
        }

    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri)?.lowercase() ?: ""
        if (mime.startsWith("video/")) return true
        val name = queryFileName(context, uri)?.lowercase() ?: ""
        return name.endsWith(".mp4") || name.endsWith(".mov") || name.endsWith(".webm")
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Throwable) {
            null
        }
    }

    private fun extForMime(mime: String): String = when {
        mime.contains("png") -> ".png"
        mime.contains("webp") -> ".webp"
        mime.contains("gif") -> ".gif"
        mime.contains("mp4") -> ".mp4"
        mime.contains("quicktime") -> ".mov"
        mime.contains("webm") -> ".webm"
        else -> ".jpg"
    }
}

fun isTableMissing(e: Throwable): Boolean {
    if (e !is SupabaseException) return false
    val msg = e.message.lowercase()
    return e.code == "PGRST205" || e.code == "42P01" ||
        msg.contains("does not exist") || msg.contains("could not find the table")
}

// ---------------------------------------------------------------------------
object PollRepo {
    suspend fun summary(postId: String): PollSummary {
        val me = SupabaseClient.currentUserId
        val rows = SupabaseClient.select(
            table = "poll_votes",
            columns = "user_id,option_index",
            filters = listOf("post_id" to "eq.$postId"),
        )
        val counts = mutableMapOf<Int, Int>()
        var myOption: Int? = null
        rows.forEach { r ->
            val idx = r.intVal("option_index", -1)
            if (idx >= 0) {
                counts[idx] = (counts[idx] ?: 0) + 1
                if (me != null && r.str("user_id") == me) {
                    myOption = idx
                }
            }
        }
        return PollSummary(
            counts = counts,
            myOption = myOption,
            totalVotes = counts.values.sum(),
        )
    }

    suspend fun vote(postId: String, optionIndex: Int) {
        val me = SupabaseClient.currentUserId
            ?: throw SupabaseException("auth", message = "Not signed in")
        SupabaseClient.insert(
            table = "poll_votes",
            body = buildJsonObject {
                put("post_id", postId)
                put("user_id", me)
                put("option_index", optionIndex)
            },
            upsert = true,
        )
    }
}

// ---------------------------------------------------------------------------
object MessagesRepo {
    suspend fun unreadCount(): Int {
        val me = SupabaseClient.currentUserId ?: return 0
        return SupabaseClient.select(
            table = "messages",
            columns = "id",
            filters = listOf("receiver_id" to "eq.$me", "is_read" to "eq.false"),
            limit = 99,
        ).size
    }

    suspend fun conversations(limit: Int = 120): List<ConversationSummary> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        val rows = SupabaseClient.select(
            table = "messages",
            columns = "id,sender_id,receiver_id,content,is_read,created_at",
            filters = listOf("or" to "(sender_id.eq.$me,receiver_id.eq.$me)"),
            order = "created_at.desc",
            limit = limit,
        )
        if (rows.isEmpty()) return emptyList()
        val messages = rows.map { ChatMessage.fromJson(it) }
        val latestByPartner = linkedMapOf<String, ChatMessage>()
        val unreadByPartner = mutableMapOf<String, Int>()
        messages.forEach { msg ->
            val partnerId = if (msg.senderId == me) msg.receiverId else msg.senderId
            if (!latestByPartner.containsKey(partnerId)) {
                latestByPartner[partnerId] = msg
            }
            if (msg.receiverId == me && !msg.isRead) {
                unreadByPartner[partnerId] = (unreadByPartner[partnerId] ?: 0) + 1
            }
        }
        val profiles = ProfileRepo.byIds(latestByPartner.keys.toList())
        return latestByPartner.map { (partnerId, last) ->
            val p = profiles[partnerId]
            ConversationSummary(
                otherUserId = partnerId,
                displayName = p?.displayName?.ifBlank { p.username } ?: "",
                username = p?.username ?: "",
                avatarUrl = p?.avatarUrl,
                lastMessage = last.content,
                lastTimeMillis = last.createdAtMillis,
                unreadCount = unreadByPartner[partnerId] ?: 0,
                lastFromMe = last.senderId == me,
            )
        }
    }

    suspend fun thread(otherUserId: String, limit: Int = 120): List<ChatMessage> {
        val me = SupabaseClient.currentUserId ?: return emptyList()
        val rows = SupabaseClient.select(
            table = "messages",
            columns = "id,sender_id,receiver_id,content,is_read,created_at",
            filters = listOf(
                "or" to "(and(sender_id.eq.$me,receiver_id.eq.$otherUserId),and(sender_id.eq.$otherUserId,receiver_id.eq.$me))",
            ),
            order = "created_at.asc",
            limit = limit,
        )
        return rows.map { ChatMessage.fromJson(it) }
    }

    suspend fun send(receiverId: String, content: String): ChatMessage? {
        val me = SupabaseClient.currentUserId
            ?: throw SupabaseException("auth", message = "Not signed in")
        val clean = content.trim().take(2000)
        if (clean.isEmpty()) return null
        val row = SupabaseClient.insert(
            table = "messages",
            body = buildJsonObject {
                put("sender_id", me)
                put("receiver_id", receiverId)
                put("content", clean)
            },
            returning = true,
            selectColumns = "id,sender_id,receiver_id,content,is_read,created_at",
        ).firstOrNull()
        return row?.let { ChatMessage.fromJson(it) }
    }

    suspend fun markRead(otherUserId: String) {
        val me = SupabaseClient.currentUserId ?: return
        SupabaseClient.update(
            table = "messages",
            body = buildJsonObject { put("is_read", true) },
            filters = listOf(
                "sender_id" to "eq.$otherUserId",
                "receiver_id" to "eq.$me",
                "is_read" to "eq.false",
            ),
        )
    }
}

