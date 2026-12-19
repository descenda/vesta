package org.des.vesta.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Extra information stored in [Message.metadata] and sent alongside the
 * encrypted payload in the `route` packet.
 *
 * Using the existing metadata column keeps the Room schema untouched while
 * giving every new message a stable cross-device identifier ([uid]) and enough
 * information to render a citation without decrypting another message or
 * fetching history. [threadRoot] is the root message's [uid] for replies that
 * belong to a thread.
 */
@Serializable
data class MessageMetadata(
    val uid: String? = null,
    val replyTo: String? = null,
    val replySenderId: String? = null,
    val replySender: String? = null,
    val replyPreview: String? = null,
    val replyType: String? = null,
    val threadRoot: String? = null,
    val voiceDurationMs: Long? = null
)

private val MessageMetadataJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = false
    explicitNulls = false
}

fun decodeMessageMetadata(raw: String?): MessageMetadata? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        MessageMetadataJson.decodeFromString<MessageMetadata>(raw)
    }.getOrNull()
}

fun encodeMessageMetadata(metadata: MessageMetadata): String =
    MessageMetadataJson.encodeToString(MessageMetadata.serializer(), metadata)

/** Reads reply/thread fields from an incoming `data` JSON object. */
fun parseIncomingMetadata(data: JsonObject): MessageMetadata {
    val replyTo = data.stringField("reply_to")
    val threadRoot = data.stringField("thread_root") ?: replyTo
    return MessageMetadata(
        uid = data.stringField("uid"),
        replyTo = replyTo,
        replySenderId = data.stringField("reply_sender_id"),
        replySender = data.stringField("reply_sender"),
        replyPreview = data.stringField("reply_preview"),
        replyType = data.stringField("reply_type"),
        threadRoot = threadRoot,
        voiceDurationMs = data.stringField("voice_duration_ms")?.toLongOrNull()
    )
}

/** Adds the metadata fields to an outgoing `route` packet's `data` object. */
fun MessageMetadata.putInto(builder: JsonObjectBuilder) {
    uid?.takeIf { it.isNotBlank() }?.let { builder.put("uid", it) }
    replyTo?.takeIf { it.isNotBlank() }?.let { builder.put("reply_to", it) }
    replySenderId?.takeIf { it.isNotBlank() }?.let { builder.put("reply_sender_id", it) }
    replySender?.takeIf { it.isNotBlank() }?.let { builder.put("reply_sender", it) }
    replyPreview?.takeIf { it.isNotBlank() }?.let { builder.put("reply_preview", it) }
    replyType?.takeIf { it.isNotBlank() }?.let { builder.put("reply_type", it) }
    threadRoot?.takeIf { it.isNotBlank() }?.let { builder.put("thread_root", it) }
    voiceDurationMs?.takeIf { it > 0L }?.let { builder.put("voice_duration_ms", it) }
}

private fun JsonObject.stringField(key: String): String? =
    runCatching { this[key]?.jsonPrimitive?.contentOrNull }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }

/**
 * Stable identifier used to target citations and threads. New messages carry a
 * generated [MessageMetadata.uid]; legacy rows fall back to a deterministic
 * hash of sender + content so both sides still agree on the message identity.
 */
fun Message.stableId(): String {
    val meta = decodeMessageMetadata(metadata)
    return meta?.uid?.takeIf { it.isNotBlank() }
        ?: "legacy:${senderId}:${content.hashCode()}"
}

fun Message.threadRootId(): String? =
    decodeMessageMetadata(metadata)?.threadRoot?.takeIf { it.isNotBlank() }

fun Message.replyToId(): String? =
    decodeMessageMetadata(metadata)?.replyTo?.takeIf { it.isNotBlank() }

/** Number of thread replies grouped by their root message's stable id. */
fun threadReplyCounts(messages: List<Message>): Map<String, Int> {
    return messages
        .mapNotNull { it.threadRootId() }
        .groupingBy { it }
        .eachCount()
}

/** Replies belonging to [root]'s thread, in the order they were provided. */
fun threadRepliesFor(messages: List<Message>, root: Message): List<Message> {
    val rootId = root.stableId()
    return messages.filter { it.id != root.id && it.threadRootId() == rootId }
}
