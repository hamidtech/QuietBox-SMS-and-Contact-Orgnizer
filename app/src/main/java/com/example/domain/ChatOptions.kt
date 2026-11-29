package com.example.domain

import kotlinx.serialization.Serializable

@Serializable
enum class ReactionGesture(val label: String) {
    DOUBLE_TAP("Double tap"), LONG_PRESS("Press and hold"), BUTTON("Reaction button")
}

@Serializable
enum class ReactionFormat(val label: String) {
    EMOJI("Emoji SMS"), QUOTED("Quoted reaction SMS")
}

@Serializable
data class ChatOptions(
    val reaction: SmsReaction = SmsReaction.LOVE,
    val gesture: ReactionGesture = ReactionGesture.DOUBLE_TAP,
    val format: ReactionFormat = ReactionFormat.EMOJI,
    val pageMotion: Boolean = true,
    val messageMotion: Boolean = true,
    val reactionMotion: Boolean = true
)
