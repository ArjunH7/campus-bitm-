package com.example.data.security

import com.example.data.local.ComplaintEntity
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SecurityUtils {
    private val secureRandom = SecureRandom()
    // Unambiguous Crockford-like alphabet (omits 0, O, 1, I, L)
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val MAX_ATTACHMENT_BYTES: Long = 5L * 1024L * 1024L // 5 MB

    fun generateSecureTrackingCode(): String {
        fun chunk(len: Int): String = buildString(len) {
            repeat(len) {
                append(ALPHABET[secureRandom.nextInt(ALPHABET.length)])
            }
        }
        return "TRK-${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    fun generateReferenceCode(): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val num = 10000 + secureRandom.nextInt(90000)
        return "CV-$year-$num"
    }

    fun normalizeTrackingCode(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("\\s+"), "")

    fun sha256Hex(rawInput: String): String {
        val normalized = normalizeTrackingCode(rawInput)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun hashPin(roleKey: String, rawPin: String): String {
        val payload = "campusvoice_pin_v2:${roleKey.uppercase(Locale.US)}:${rawPin.trim()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun verifyPinHash(roleKey: String, rawPin: String, expectedHash: String): Boolean {
        val trimmed = rawPin.trim()
        if (trimmed.isEmpty() || expectedHash.isBlank()) return false
        val actual = hashPin(roleKey, trimmed).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun sanitizeText(raw: String, maxLength: Int): String {
        val withoutTags = raw.replace(Regex("<[^>]*>"), "")
        val withoutControl = withoutTags.filter { ch ->
            ch == '\n' || ch == '\t' || !ch.isISOControl()
        }
        return withoutControl.trim().take(maxLength)
    }

    fun validateAttachment(sizeBytes: Long?, mimeType: String?): String? {
        if (sizeBytes != null && sizeBytes > MAX_ATTACHMENT_BYTES) {
            return "Attachment exceeds the 5 MB limit."
        }
        if (mimeType != null) {
            val allowed = mimeType.startsWith("image/") || mimeType == "application/pdf"
            if (!allowed) {
                return "Only images (JPG, PNG, WebP) or PDF files are supported."
            }
        }
        return null
    }

    fun buildComplaintsCsv(complaints: List<ComplaintEntity>): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val header = listOf(
            "Reference",
            "Submitted At",
            "Department",
            "Semester",
            "Section",
            "Subject",
            "Category",
            "Title",
            "Status",
            "Priority",
            "Assigned To",
            "Resolved At"
        ).joinToString(",")

        val rows = complaints.joinToString("\n") { c ->
            listOf(
                c.referenceCode,
                dateFmt.format(Date(c.createdAtMillis)),
                c.department,
                c.semester,
                c.section,
                c.subject,
                c.category,
                c.title,
                c.status,
                c.priority,
                c.assignedTo.orEmpty(),
                c.resolvedAtMillis?.let { dateFmt.format(Date(it)) }.orEmpty()
            ).joinToString(",") { csvEscape(it) }
        }
        return if (rows.isEmpty()) header else "$header\n$rows"
    }

    private fun csvEscape(value: String): String {
        // Prevent CSV formula injection in spreadsheet tools
        val safe = if (value.startsWith("=") || value.startsWith("+") ||
            value.startsWith("-") || value.startsWith("@")
        ) {
            "'$value"
        } else {
            value
        }
        return "\"${safe.replace("\"", "\"\"")}\""
    }
}
