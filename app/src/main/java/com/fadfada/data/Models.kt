package com.fadfada.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

// Safe JSON casting helpers mirroring lib/data/db.dart
fun JsonObject.str(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull ?: ""

fun JsonObject.strOrNull(key: String): String? {
    val el = this[key] ?: return null
    if (el is JsonNull) return null
    val s = (el as? JsonPrimitive)?.contentOrNull ?: return null
    return s.ifEmpty { null }
}

fun JsonObject.bool(key: String, default: Boolean = false): Boolean {
    val el = this[key] ?: return default
    if (el is JsonNull) return default
    val p = el as? JsonPrimitive ?: return default
    return p.booleanOrNull ?: (p.contentOrNull == "true")
}

fun JsonObject.intVal(key: String, default: Int = 0): Int {
    val el = this[key] ?: return default
    if (el is JsonNull) return default
    val p = el as? JsonPrimitive ?: return default
    return p.intOrNull ?: p.contentOrNull?.toIntOrNull() ?: default
}

fun JsonObject.dateMillis(key: String): Long {
    val s = strOrNull(key) ?: return System.currentTimeMillis()
    return try {
        OffsetDateTime.parse(s).toInstant().toEpochMilli()
    } catch (_: Throwable) {
        try {
            Instant.parse(s).toEpochMilli()
        } catch (_: Throwable) {
            try {
                ZonedDateTime.parse(s).withZoneSameInstant(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Throwable) {
                System.currentTimeMillis()
            }
        }
    }
}

fun JsonElement?.asObjectList(): List<JsonObject> =
    (this as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()

fun JsonElement?.asObjectOrNull(): JsonObject? =
    this as? JsonObject

data class Profile(
    val id: String,
    val username: String,
    val displayName: String,
    val bio: String = "",
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val role: String = "user",
    val isBanned: Boolean = false,
    val bannedReason: String? = null,
    val showFollowers: Boolean = true,
    val showFollowing: Boolean = true,
    val showGroups: Boolean = true,
    val anonymousByDefault: Boolean = false,
    val isPrivate: Boolean = false,
    val messagePrivacy: String = "everyone",
    val showOnlineStatus: Boolean = true,
    val lastSeenVisibility: String = "everyone",
    val locale: String = "ar",
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val postsCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val isAdmin: Boolean get() = role == "admin" || role == "moderator"
    val isSuperAdmin: Boolean get() = role == "admin"

    companion object {
        fun fromJson(m: JsonObject): Profile = Profile(
            id = m.str("id"),
            username = m.str("username"),
            displayName = m.str("display_name"),
            bio = m.str("bio"),
            avatarUrl = m.strOrNull("avatar_url"),
            coverUrl = m.strOrNull("cover_url"),
            role = m.str("role").ifEmpty { "user" },
            isBanned = m.bool("is_banned"),
            bannedReason = m.strOrNull("banned_reason"),
            showFollowers = m.bool("show_followers", true),
            showFollowing = m.bool("show_following", true),
            showGroups = m.bool("show_groups", true),
            anonymousByDefault = m.bool("anonymous_by_default", false),
            isPrivate = m.bool("is_private", false),
            messagePrivacy = m.str("message_privacy").ifEmpty { "everyone" },
            showOnlineStatus = m.bool("show_online_status", true),
            lastSeenVisibility = m.str("last_seen_visibility").ifEmpty { "everyone" },
            locale = m.str("locale").ifEmpty { "ar" },
            followersCount = m.intVal("followers_count"),
            followingCount = m.intVal("following_count"),
            postsCount = m.intVal("posts_count"),
            createdAtMillis = m.dateMillis("created_at"),
        )
    }
}

data class Post(
    val id: String,
    val authorId: String? = null,
    val authorUsername: String? = null,
    val authorDisplayName: String? = null,
    val authorAvatarUrl: String? = null,
    val content: String = "",
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val isAnonymous: Boolean = false,
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val saveCount: Int = 0,
    val groupId: String? = null,
    val isHidden: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val isVideo: Boolean get() = mediaType == "video"
    val hasMedia: Boolean get() = !mediaUrl.isNullOrEmpty()

    companion object {
        fun fromJson(m: JsonObject): Post = Post(
            id = m.str("id"),
            authorId = m.strOrNull("author_id"),
            authorUsername = m.strOrNull("author_username"),
            authorDisplayName = m.strOrNull("author_display_name"),
            authorAvatarUrl = m.strOrNull("author_avatar_url"),
            content = m.str("content"),
            mediaUrl = m.strOrNull("media_url"),
            mediaType = m.strOrNull("media_type"),
            isAnonymous = m.bool("is_anonymous"),
            likeCount = m.intVal("like_count"),
            commentCount = m.intVal("comment_count"),
            saveCount = m.intVal("save_count"),
            groupId = m.strOrNull("group_id"),
            isHidden = m.bool("is_hidden"),
            createdAtMillis = m.dateMillis("created_at"),
        )
    }
}

data class Comment(
    val id: String,
    val postId: String,
    val parentId: String? = null,
    val authorId: String? = null,
    val authorUsername: String? = null,
    val authorDisplayName: String? = null,
    val authorAvatarUrl: String? = null,
    val content: String = "",
    val isAnonymous: Boolean = false,
    val likeCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    companion object {
        fun fromJson(m: JsonObject): Comment = Comment(
            id = m.str("id"),
            postId = m.str("post_id"),
            parentId = m.strOrNull("parent_id"),
            authorId = m.strOrNull("author_id"),
            authorUsername = m.strOrNull("author_username"),
            authorDisplayName = m.strOrNull("author_display_name"),
            authorAvatarUrl = m.strOrNull("author_avatar_url"),
            content = m.str("content"),
            isAnonymous = m.bool("is_anonymous"),
            likeCount = m.intVal("like_count"),
            createdAtMillis = m.dateMillis("created_at"),
        )
    }
}

data class Story(
    val id: String,
    val authorId: String,
    val mediaUrl: String,
    val mediaType: String = "image",
    val caption: String = "",
    val viewCount: Int = 0,
    val expiresAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String? = null,
) {
    val isVideo: Boolean get() = mediaType == "video"

    companion object {
        fun fromJson(m: JsonObject): Story = Story(
            id = m.str("id"),
            authorId = m.str("author_id"),
            mediaUrl = m.str("media_url"),
            mediaType = m.str("media_type").ifEmpty { "image" },
            caption = m.str("caption"),
            viewCount = m.intVal("view_count"),
            expiresAtMillis = m.dateMillis("expires_at"),
            createdAtMillis = m.dateMillis("created_at"),
            authorUsername = m.str("author_username"),
            authorDisplayName = m.str("author_display_name"),
            authorAvatarUrl = m.strOrNull("author_avatar_url"),
        )
    }
}

data class StoryViewer(
    val userId: String,
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val viewedAtMillis: Long = System.currentTimeMillis(),
    val reaction: String? = null,
)

data class GroupModel(
    val id: String,
    val ownerId: String,
    val name: String,
    val description: String = "",
    val avatarUrl: String? = null,
    val isPrivate: Boolean = false,
    val memberCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val myRole: String? = null,
    val pendingStatus: String? = null,
) {
    val isMember: Boolean get() = myRole != null
    val isAdmin: Boolean get() = myRole == "owner" || myRole == "admin"
    val hasPendingRequest: Boolean get() = pendingStatus == "pending"

    companion object {
        fun fromJson(
            m: JsonObject,
            myRole: String? = null,
            pendingStatus: String? = null,
        ): GroupModel = GroupModel(
            id = m.str("id"),
            ownerId = m.str("owner_id"),
            name = m.str("name"),
            description = m.str("description"),
            avatarUrl = m.strOrNull("avatar_url"),
            isPrivate = m.bool("is_private"),
            memberCount = m.intVal("member_count"),
            createdAtMillis = m.dateMillis("created_at"),
            myRole = myRole,
            pendingStatus = pendingStatus,
        )
    }
}

data class GroupMember(
    val userId: String,
    val role: String,
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val joinedAtMillis: Long = System.currentTimeMillis(),
)

data class JoinRequest(
    val id: String,
    val userId: String,
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val status: String = "pending",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class AppNotification(
    val id: String,
    val type: String,
    val actorId: String? = null,
    val actorUsername: String? = null,
    val actorDisplayName: String? = null,
    val actorAvatarUrl: String? = null,
    val postId: String? = null,
    val groupId: String? = null,
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class ReportItem(
    val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val details: String = "",
    val status: String = "open",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val reporterUsername: String? = null,
) {
    companion object {
        fun fromJson(m: JsonObject): ReportItem = ReportItem(
            id = m.str("id"),
            reporterId = m.str("reporter_id"),
            targetType = m.str("target_type"),
            targetId = m.str("target_id"),
            reason = m.str("reason"),
            details = m.str("details"),
            status = m.str("status"),
            createdAtMillis = m.dateMillis("created_at"),
        )
    }
}

data class AdminStats(
    val users: Int = 0,
    val banned: Int = 0,
    val posts: Int = 0,
    val hiddenPosts: Int = 0,
    val comments: Int = 0,
    val groups: Int = 0,
    val stories: Int = 0,
    val openReports: Int = 0,
    val admins: Int = 0,
) {
    companion object {
        fun fromJson(m: JsonObject): AdminStats = AdminStats(
            users = m.intVal("users"),
            banned = m.intVal("banned"),
            posts = m.intVal("posts"),
            hiddenPosts = m.intVal("hidden_posts"),
            comments = m.intVal("comments"),
            groups = m.intVal("groups"),
            stories = m.intVal("stories"),
            openReports = m.intVal("open_reports"),
            admins = m.intVal("admins"),
        )
    }
}

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String?,
)

class SupabaseException(
    val kind: String,
    val code: String? = null,
    override val message: String,
    val statusCode: Int = 0,
) : Exception(message)

// ---------------------------------------------------------------------------
// Polls (embedded cleanly inside posts.content with zero breaking DB changes)
data class PollData(
    val question: String,
    val options: List<String>,
)

data class ParsedPostContent(
    val text: String,
    val poll: PollData?,
)

data class PollSummary(
    val counts: Map<Int, Int> = emptyMap(),
    val myOption: Int? = null,
    val totalVotes: Int = 0,
)

object PollCodec {
    const val MARKER = "[[FADFADA_POLL]]"

    fun encode(question: String, options: List<String>, extraText: String = ""): String {
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
        val json = kotlinx.serialization.json.buildJsonObject {
            put("q", kotlinx.serialization.json.JsonPrimitive(cleanQ))
            put(
                "options",
                JsonArray(cleanOpts.map { kotlinx.serialization.json.JsonPrimitive(it) }),
            )
        }.toString()
        val prefix = extraText.trim()
        return if (prefix.isNotEmpty()) "$prefix\n$MARKER$json" else "$MARKER$json"
    }

    fun parse(content: String): ParsedPostContent {
        val idx = content.indexOf(MARKER)
        if (idx < 0) return ParsedPostContent(text = content, poll = null)
        val text = content.substring(0, idx).trim()
        val rawJson = content.substring(idx + MARKER.length).trim()
        return try {
            val obj = kotlinx.serialization.json.Json.parseToJsonElement(rawJson) as? JsonObject
                ?: return ParsedPostContent(text = content, poll = null)
            val q = obj.str("q")
            val opts = (obj["options"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }
                ?: emptyList()
            if (q.isBlank() || opts.size < 2) {
                ParsedPostContent(text = content, poll = null)
            } else {
                ParsedPostContent(text = text, poll = PollData(q, opts))
            }
        } catch (_: Throwable) {
            ParsedPostContent(text = content, poll = null)
        }
    }

    fun readableText(content: String): String {
        val parsed = parse(content)
        val poll = parsed.poll ?: return content
        return if (parsed.text.isNotBlank()) "${parsed.text} • ${poll.question}" else poll.question
    }
}

// ---------------------------------------------------------------------------
// Direct messages
data class ChatMessage(
    val id: String,
    val senderId: String,
    val receiverId: String,
    val content: String,
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    companion object {
        fun fromJson(m: JsonObject): ChatMessage = ChatMessage(
            id = m.str("id"),
            senderId = m.str("sender_id"),
            receiverId = m.str("receiver_id"),
            content = m.str("content"),
            isRead = m.bool("is_read"),
            createdAtMillis = m.dateMillis("created_at"),
        )
    }
}

data class ConversationSummary(
    val otherUserId: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String?,
    val lastMessage: String,
    val lastTimeMillis: Long,
    val unreadCount: Int = 0,
    val lastFromMe: Boolean = false,
)

