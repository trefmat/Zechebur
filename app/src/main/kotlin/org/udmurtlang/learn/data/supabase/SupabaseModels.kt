package org.udmurtlang.learn.data.supabase

import kotlinx.serialization.Serializable

@Serializable
internal data class RemoteProfile(
    val id: String,
    val display_name: String,
    val avatar: String = "🐿️",
)

@Serializable
internal data class GameResultBatch(
    val p_user_id: String,
    val p_results: List<RemoteGameResult>,
)

@Serializable
internal data class RemoteGameResult(
    val id: String,
    val game_type: String,
    val score: Int,
    val correct: Int,
    val total: Int,
    val duration_sec: Int,
    val played_at: String,
)
