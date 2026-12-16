package org.des.vesta

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.des.vesta.data.Message
import org.des.vesta.data.MessageMetadata
import org.des.vesta.data.decodeMessageMetadata
import org.des.vesta.data.encodeMessageMetadata
import org.des.vesta.data.parseIncomingMetadata
import org.des.vesta.data.putInto
import org.des.vesta.data.replyToId
import org.des.vesta.data.stableId
import org.des.vesta.data.threadRepliesFor
import org.des.vesta.data.threadReplyCounts
import org.des.vesta.data.threadRootId
import org.des.vesta.viewmodel.accountScopedSettingKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReplyThreadTest {

    private fun message(
        id: Int,
        senderId: String,
        content: String,
        metadata: MessageMetadata? = null
    ) = Message(
        id = id,
        contactId = "BOB001",
        senderId = senderId,
        senderName = if (senderId == "ALICE1") "Alice" else "Bob",
        msgType = "text",
        content = content,
        timestamp = (1_700_000_000_000L + id).toString(),
        metadata = metadata?.let(::encodeMessageMetadata)
    )

    @Test
    fun metadataRoundTripsThroughJson() {
        val original = MessageMetadata(
            uid = "msg-1",
            replyTo = "msg-0",
            replySenderId = "ALICE1",
            replySender = "Alice",
            replyPreview = "Hello **world**",
            replyType = "text",
            threadRoot = "msg-root"
        )

        val decoded = decodeMessageMetadata(encodeMessageMetadata(original))

        assertEquals(original, decoded)
        assertNull(decodeMessageMetadata("not-json"))
        assertNull(decodeMessageMetadata(null))
    }

    @Test
    fun parsesIncomingReplyFieldsAndThreadFallback() {
        val data = buildJsonObject {
            put("uid", "remote-2")
            put("reply_to", "remote-1")
            put("reply_sender_id", "ALICE1")
            put("reply_sender", "Alice")
            put("reply_preview", "Hi there")
            put("reply_type", "text")
        }

        val parsed = parseIncomingMetadata(data)
        assertEquals("remote-2", parsed.uid)
        assertEquals("remote-1", parsed.replyTo)
        assertEquals("ALICE1", parsed.replySenderId)
        assertEquals("Alice", parsed.replySender)
        assertEquals("Hi there", parsed.replyPreview)
        assertEquals("text", parsed.replyType)
        // A direct reply without an explicit thread root belongs to the target.
        assertEquals("remote-1", parsed.threadRoot)
    }

    @Test
    fun keepsExplicitThreadRootAndSerializesOutgoingFields() {
        val metadata = MessageMetadata(
            uid = "remote-3",
            replyTo = "remote-2",
            replySender = "Bob",
            replyPreview = "Reply",
            replyType = "text",
            threadRoot = "remote-1"
        )

        val parsed = parseIncomingMetadata(
            buildJsonObject {
                put("uid", "remote-3")
                put("reply_to", "remote-2")
                put("thread_root", "remote-1")
            }
        )
        assertEquals("remote-1", parsed.threadRoot)

        val outgoing = buildJsonObject { metadata.putInto(this) }
        assertEquals("remote-2", outgoing["reply_to"]?.toString()?.trim('"'))
        assertEquals("remote-1", outgoing["thread_root"]?.toString()?.trim('"'))
        assertEquals("Bob", outgoing["reply_sender"]?.toString()?.trim('"'))
    }

    @Test
    fun stableIdPrefersMetadataUidAndFallsBackDeterministically() {
        val withUid = message(1, "ALICE1", "hello", MessageMetadata(uid = "uid-a"))
        val legacy = message(2, "ALICE1", "hello")
        val legacyCopy = message(3, "ALICE1", "hello")

        assertEquals("uid-a", withUid.stableId())
        assertTrue(legacy.stableId().startsWith("legacy:ALICE1:"))
        assertEquals(legacy.stableId(), legacyCopy.stableId())
    }

    @Test
    fun groupsRepliesUnderThreadRootOnly() {
        val root = message(1, "ALICE1", "root", MessageMetadata(uid = "root-uid"))
        val reply = message(
            2,
            "BOB001",
            "first reply",
            MessageMetadata(uid = "reply-1", replyTo = "root-uid", threadRoot = "root-uid")
        )
        val nestedReply = message(
            3,
            "ALICE1",
            "nested reply",
            MessageMetadata(uid = "reply-2", replyTo = "reply-1", threadRoot = "root-uid")
        )
        val separate = message(
            4,
            "BOB001",
            "other chat message",
            MessageMetadata(uid = "other", replyTo = null)
        )

        assertEquals("root-uid", reply.threadRootId())
        assertEquals("reply-1", nestedReply.replyToId())

        val counts = threadReplyCounts(listOf(root, reply, nestedReply, separate))
        assertEquals(2, counts["root-uid"])
        assertEquals(null, counts["reply-1"])

        val replies = threadRepliesFor(listOf(root, reply, nestedReply, separate), root)
        assertEquals(listOf(reply, nestedReply), replies)
    }

    @Test
    fun accountResetCoversIdentityButKeepsPreferences() {
        assertTrue(
            accountScopedSettingKeys.containsAll(
                listOf(
                    "my_id",
                    "my_password",
                    "user_name",
                    "user_avatar",
                    "private_key_pem",
                    "public_key_pem"
                )
            )
        )
        val preferenceKeys = listOf(
            "theme",
            "app_language",
            "high_contrast",
            "reduce_motion",
            "font_size_multiplier",
            "link_warning",
            "haptic_enabled"
        )
        assertTrue(preferenceKeys.none { it in accountScopedSettingKeys })
    }
}
