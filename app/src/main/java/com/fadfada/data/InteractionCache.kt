package com.fadfada.data

import androidx.compose.runtime.mutableStateSetOf

/**
 * Bulk-fetch cache so the feed does not fire 2 queries per post card.
 */
object InteractionCache {
    val liked = mutableStateSetOf<String>()
    val saved = mutableStateSetOf<String>()
    val likedComments = mutableStateSetOf<String>()
    private val known = mutableSetOf<String>()

    suspend fun prime(postIds: Iterable<String>) {
        val missing = postIds.filter { it.isNotEmpty() && !known.contains(it) }.distinct()
        if (missing.isEmpty()) return
        var likedOk = false
        var savedOk = false
        try {
            liked.addAll(SocialRepo.likedPostIds(missing))
            likedOk = true
        } catch (_: Throwable) {
        }
        try {
            saved.addAll(SocialRepo.savedPostIds(missing))
            savedOk = true
        } catch (_: Throwable) {
        }
        if (likedOk && savedOk) {
            known.addAll(missing)
        }
    }

    suspend fun primeComments(ids: Iterable<String>) {
        val list = ids.filter { it.isNotEmpty() }.distinct()
        if (list.isEmpty()) return
        try {
            likedComments.addAll(CommentRepo.likedIds(list))
        } catch (_: Throwable) {
        }
    }

    fun reset() {
        liked.clear()
        saved.clear()
        likedComments.clear()
        known.clear()
    }
}
