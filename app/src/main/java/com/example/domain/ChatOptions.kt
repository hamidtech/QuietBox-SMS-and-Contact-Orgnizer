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
enum class ChatWallpaper(val label: String) {
    NONE("None"), DOODLES("Doodles"), GRADIENT("Rings"), GRID("Grid"), PHOTO("Photo"), HEART_DOODLES("Heart doodles")
}

@Serializable
enum class ChatBubbleTone(val label: String) {
    THEME("Theme"), SAGE("Sage"), SKY("Sky"), LILAC("Lilac")
}

@Serializable
enum class MessageMetadata(val label: String) {
    OPERATOR("Operator name"), NUMBER("Phone number");

    fun displayAddress(address: String): String =
        if (this == OPERATOR) IranianMobileOperators.identify(address)?.badge?.removePrefix("IR-") ?: address
        else address
}

@Serializable
enum class SendDelay(val seconds: Int, val label: String) {
    OFF(0, "Off"), THREE(3, "3 seconds"), FIVE(5, "5 seconds"), TEN(10, "10 seconds")
}

@Serializable
data class ChatOptions(
    val reaction: SmsReaction = SmsReaction.LOVE,
    val gesture: ReactionGesture = ReactionGesture.DOUBLE_TAP,
    val format: ReactionFormat = ReactionFormat.EMOJI,
    val pageMotion: Boolean = true,
    val messageMotion: Boolean = true,
    val reactionMotion: Boolean = true,
    val wallpaper: ChatWallpaper = ChatWallpaper.NONE,
    val wallpaperUri: String? = null,
    val bubbleTone: ChatBubbleTone = ChatBubbleTone.THEME,
    val swipeReply: Boolean = true,
    val iconMenus: Boolean = true,
    val messageMetadata: MessageMetadata = MessageMetadata.OPERATOR,
    val sendDelay: SendDelay = SendDelay.OFF
)
