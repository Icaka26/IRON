package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class EmailCodePurpose(
    val storageKey: String,
    val subject: String,
    val heading: String,
    val bodyLine: String
) {
    REGISTER_VERIFY(
        storageKey = "register_verify",
        subject = "IRON — Your 6-Digit Email Verification Code",
        heading = "Verify Your Email",
        bodyLine = "Use this 6-digit code to verify your email address and finish creating your IRON account."
    ),
    TWO_FACTOR_LOGIN(
        storageKey = "two_factor_login",
        subject = "IRON — Your 6-Digit 2FA Sign-In Code",
        heading = "Two-Factor Verification",
        bodyLine = "Use this 6-digit security code to confirm your IRON sign-in."
    ),
    PASSWORD_RESET(
        storageKey = "password_reset",
        subject = "IRON — Your 6-Digit Password Reset Code",
        heading = "Reset Your Password",
        bodyLine = "Enter this 6-digit code in IRON to verify your identity and choose a new password."
    ),
    PHONE_OTP(
        storageKey = "phone_otp",
        subject = "IRON — Your 6-Digit Phone Sign-In Code",
        heading = "Phone Verification",
        bodyLine = "Use this 6-digit code from your IRON notification to confirm your phone sign-in."
    )
}

sealed interface EmailDispatchResult {
    data class SentViaResend(val emailId: String) : EmailDispatchResult
    data class PreviewAdminMode(val adminCode: String, val reason: String) : EmailDispatchResult
    data class Failed(val message: String) : EmailDispatchResult
}

data class BroadcastDispatchResult(
    val sentCount: Int,
    val failedCount: Int,
    val totalRecipients: Int,
    val isPreviewMode: Boolean,
    val summaryMessage: String
)

/**
 * Real Resend Email API client (https://api.resend.com/emails) for:
 * 1) 6-digit Email Verification, optional 2FA, and Password Reset codes
 * 2) Custom IRON App News / Release Notes broadcasts to all emails in the database
 * 3) Direct Help & Support / Bug Report / Security ticket emails
 *
 * Security invariants:
 * - Reads `BuildConfig.RESEND_API_KEY` injected via Secrets Gradle Plugin (never hardcoded or logged).
 * - All user-supplied strings interpolated into HTML email bodies are strictly HTML-escaped.
 * - When `RESEND_API_KEY` is unconfigured, reports PreviewAdminMode so every flow can be verified
 *   cleanly with admin code `000000`.
 */
object ResendEmailService {
    private const val TAG = "ResendEmailService"
    private const val RESEND_ENDPOINT = "https://api.resend.com/emails"
    private const val DEFAULT_FROM = "IRON Fitness <onboarding@resend.dev>"
    private const val DEFAULT_SUPPORT_TO = "support@ironfitness.app"
    private const val PLACEHOLDER_KEY = "YOUR_RESEND_API_KEY_HERE"
    const val PREVIEW_ADMIN_CODE = "000000"

    fun isConfigured(): Boolean {
        val key = BuildConfig.RESEND_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    /**
     * Unified monochrome IRON hero banner rendered at the top of EVERY outgoing email,
     * matching the attached IRON gym anvil-and-hammer banner lockup.
     */
    private fun ironEmailHeroBannerHtml(eyebrow: String, heading: String): String = buildString {
        append("<div style=\"background:#0E0E10;background-image:linear-gradient(180deg,#1A1A1E 0%,#0E0E10 100%);padding:26px 26px 22px 26px;text-align:center;color:#FFFFFF;border-bottom:2px solid #2A2A2E;\">")
        append("<svg width=\"58\" height=\"46\" viewBox=\"0 0 120 96\" xmlns=\"http://www.w3.org/2000/svg\" style=\"display:block;margin:0 auto 10px auto;\">")
        append("<g transform=\"rotate(-22 64 20)\"><rect x=\"44\" y=\"8\" width=\"17\" height=\"26\" rx=\"3\" fill=\"#FFFFFF\"/><rect x=\"58\" y=\"16\" width=\"44\" height=\"9\" rx=\"3\" fill=\"#FFFFFF\"/></g>")
        append("<path d=\"M6 45 L34 45 L34 41 L114 41 L114 49 L94 56 C80 61 81 76 95 86 L95 93 L72 93 C67 86 53 86 48 93 L25 93 L25 86 C40 76 41 61 31 57 C18 55 10 50 6 45 Z\" fill=\"#FFFFFF\"/>")
        append("</svg>")
        append("<div style=\"font-size:24px;font-weight:900;letter-spacing:6px;color:#FFFFFF;line-height:1.1;\">IRON</div>")
        append("<div style=\"font-size:10px;letter-spacing:2.4px;font-weight:700;color:#B4B4BC;margin-top:6px;\">FORGE YOUR BODY. FUEL YOUR POTENTIAL.</div>")
        append("<div style=\"height:1px;background:#2A2A2E;margin:16px auto 12px auto;width:72%;\"></div>")
        append("<div style=\"font-size:10px;letter-spacing:2.2px;font-weight:700;color:#A1A1AA;\">${escapeHtml(eyebrow.uppercase())}</div>")
        append("<h2 style=\"margin:6px 0 0 0;font-size:20px;color:#FFFFFF;font-weight:700;\">${escapeHtml(heading)}</h2>")
        append("</div>")
    }

    suspend fun sendVerificationCode(
        recipientEmail: String,
        purpose: EmailCodePurpose,
        sixDigitCode: String
    ): EmailDispatchResult = withContext(Dispatchers.IO) {
        val cleanEmail = recipientEmail.trim()
        if (!isLikelyRealEmail(cleanEmail)) {
            return@withContext EmailDispatchResult.Failed("Enter a valid email address.")
        }

        if (!isConfigured()) {
            return@withContext EmailDispatchResult.PreviewAdminMode(
                adminCode = PREVIEW_ADMIN_CODE,
                reason = "Resend API key not set yet — use admin code $PREVIEW_ADMIN_CODE"
            )
        }

        val spacedCode = "${sixDigitCode.take(3)} ${sixDigitCode.drop(3)}"
        val htmlBody = buildString {
            append("<div style=\"font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;max-width:500px;margin:0 auto;padding:0;background:#FFFFFF;color:#121214;border:1px solid #E4E4E8;border-radius:14px;overflow:hidden;\">")
            append(ironEmailHeroBannerHtml("IRON SECURITY", purpose.heading))
            append("<div style=\"padding:24px 26px;\">")
            append("<p style=\"margin:0 0 18px 0;font-size:14px;line-height:1.55;color:#4B5563;\">${escapeHtml(purpose.bodyLine)}</p>")
            append("<div style=\"background:#F4F4F6;border:1px solid #D4D4D8;border-radius:10px;padding:18px;text-align:center;font-family:monospace;font-size:30px;font-weight:700;letter-spacing:6px;color:#0E0E10;\">${escapeHtml(spacedCode)}</div>")
            append("<p style=\"margin:18px 0 0 0;font-size:12px;color:#6B7280;\">Expires in 10 minutes. Never share this code with anyone.</p>")
            append("</div></div>")
        }

        postResendEmail(
            to = listOf(cleanEmail),
            subject = purpose.subject,
            htmlBody = htmlBody,
            textBody = "${purpose.heading}: Your IRON verification code is $sixDigitCode. It expires in 10 minutes."
        )
    }

    /**
     * Dispatches a Help & Support or Security report ticket via Resend.
     */
    suspend fun sendSupportRequest(
        fromUserEmail: String,
        athleteName: String,
        category: String,
        message: String,
        supportInboxEmail: String = DEFAULT_SUPPORT_TO
    ): EmailDispatchResult = withContext(Dispatchers.IO) {
        val cleanMsg = message.trim().take(2000)
        if (cleanMsg.length < 8) {
            return@withContext EmailDispatchResult.Failed("Please describe your question or issue (at least 8 characters).")
        }
        val safeReplyEmail = fromUserEmail.trim().take(120)
        val safeName = athleteName.trim().ifBlank { "IRON Athlete" }.take(60)
        val safeCategory = category.trim().ifBlank { "General Support" }.take(50)

        if (!isConfigured()) {
            return@withContext EmailDispatchResult.PreviewAdminMode(
                adminCode = PREVIEW_ADMIN_CODE,
                reason = "Support ticket logged in preview mode. Add RESEND_API_KEY in Secrets to deliver live emails."
            )
        }

        val targetInbox = if (isLikelyRealEmail(supportInboxEmail)) supportInboxEmail else DEFAULT_SUPPORT_TO
        val htmlBody = buildString {
            append("<div style=\"font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;max-width:520px;margin:0 auto;background:#FFFFFF;border:1px solid #E4E4E8;border-radius:14px;overflow:hidden;\">")
            append(ironEmailHeroBannerHtml("IRON SUPPORT TICKET", safeCategory))
            append("<div style=\"padding:22px 24px;color:#121214;\">")
            append("<p style=\"margin:0 0 8px 0;font-size:13px;color:#4B5563;\"><strong>From:</strong> ${escapeHtml(safeName)} (${escapeHtml(safeReplyEmail.ifBlank { "No email provided" })})</p>")
            append("<div style=\"background:#F4F4F6;border:1px solid #E4E4E8;border-radius:10px;padding:14px;font-size:14px;line-height:1.6;color:#121214;white-space:pre-wrap;\">${escapeHtml(cleanMsg)}</div>")
            append("</div></div>")
        }

        postResendEmail(
            to = listOf(targetInbox),
            subject = "[IRON Support • $safeCategory] From $safeName",
            htmlBody = htmlBody,
            textBody = "IRON Support ($safeCategory)\nFrom: $safeName <$safeReplyEmail>\n\n$cleanMsg",
            replyTo = safeReplyEmail.takeIf { isLikelyRealEmail(it) }
        )
    }

    /**
     * Broadcasts custom IRON App News / "What's New" release notes to every valid email in the database.
     */
    suspend fun sendAppNewsBroadcast(
        recipients: List<String>,
        headline: String,
        versionTag: String,
        highlights: List<String>,
        bodyNote: String
    ): BroadcastDispatchResult = withContext(Dispatchers.IO) {
        val validRecipients = recipients
            .map { it.trim().lowercase() }
            .filter { isLikelyRealEmail(it) }
            .distinct()
            .take(100)

        if (validRecipients.isEmpty()) {
            return@withContext BroadcastDispatchResult(
                sentCount = 0,
                failedCount = 0,
                totalRecipients = 0,
                isPreviewMode = !isConfigured(),
                summaryMessage = "No valid email addresses found in the database yet."
            )
        }

        val cleanHeadline = headline.trim().ifBlank { "What's New in IRON" }.take(120)
        val cleanVersion = versionTag.trim().ifBlank { "IRON Update" }.take(30)
        val cleanBody = bodyNote.trim().take(1500)
        val cleanHighlights = highlights.map { it.trim().take(160) }.filter { it.isNotBlank() }.take(8)

        if (!isConfigured()) {
            return@withContext BroadcastDispatchResult(
                sentCount = validRecipients.size,
                failedCount = 0,
                totalRecipients = validRecipients.size,
                isPreviewMode = true,
                summaryMessage = "Preview broadcast ready for ${validRecipients.size} database email(s). Add RESEND_API_KEY in Secrets to send live."
            )
        }

        val htmlBody = buildString {
            append("<div style=\"font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;max-width:540px;margin:0 auto;background:#FFFFFF;border:1px solid #E4E4E8;border-radius:16px;overflow:hidden;\">")
            append(ironEmailHeroBannerHtml("IRON • $cleanVersion", cleanHeadline))
            append("<div style=\"padding:24px 28px;color:#121214;\">")
            if (cleanBody.isNotBlank()) {
                append("<p style=\"margin:0 0 16px 0;font-size:14px;line-height:1.6;color:#374151;\">${escapeHtml(cleanBody)}</p>")
            }
            if (cleanHighlights.isNotEmpty()) {
                append("<div style=\"background:#F4F4F6;border:1px solid #E4E4E8;border-radius:12px;padding:16px 18px;\">")
                append("<div style=\"font-size:12px;font-weight:700;letter-spacing:1.2px;color:#0E0E10;margin-bottom:10px;\">WHAT CHANGED</div>")
                append("<ul style=\"margin:0;padding-left:18px;font-size:14px;line-height:1.65;color:#121214;\">")
                cleanHighlights.forEach { bullet ->
                    append("<li style=\"margin-bottom:6px;\">${escapeHtml(bullet)}</li>")
                }
                append("</ul></div>")
            }
            append("<p style=\"margin:20px 0 0 0;font-size:12px;color:#6B7280;\">Open IRON to explore the latest features. You received this update because your email is registered in IRON.</p>")
            append("</div></div>")
        }

        val textBody = buildString {
            append("IRON ($cleanVersion) — $cleanHeadline\n\n")
            if (cleanBody.isNotBlank()) append("$cleanBody\n\n")
            if (cleanHighlights.isNotEmpty()) {
                append("What Changed:\n")
                cleanHighlights.forEach { append("• $it\n") }
            }
        }

        var sent = 0
        var failed = 0
        validRecipients.forEach { recipient ->
            when (
                postResendEmail(
                    to = listOf(recipient),
                    subject = "IRON $cleanVersion — $cleanHeadline",
                    htmlBody = htmlBody,
                    textBody = textBody
                )
            ) {
                is EmailDispatchResult.SentViaResend -> sent++
                else -> failed++
            }
        }

        BroadcastDispatchResult(
            sentCount = sent,
            failedCount = failed,
            totalRecipients = validRecipients.size,
            isPreviewMode = false,
            summaryMessage = if (failed == 0) {
                "Sent app news via Resend to $sent / ${validRecipients.size} database email(s)."
            } else {
                "Sent to $sent email(s), $failed failed. Check Resend sender domain verification."
            }
        )
    }

    private fun postResendEmail(
        to: List<String>,
        subject: String,
        htmlBody: String,
        textBody: String,
        replyTo: String? = null
    ): EmailDispatchResult {
        val apiKey = BuildConfig.RESEND_API_KEY.trim()
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(RESEND_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val toArray = JSONArray().apply { to.forEach { put(it) } }
            val payload = JSONObject().apply {
                put("from", DEFAULT_FROM)
                put("to", toArray)
                put("subject", subject)
                put("html", htmlBody)
                put("text", textBody)
                if (!replyTo.isNullOrBlank()) {
                    put("reply_to", replyTo)
                }
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val bodyText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (status in 200..299) {
                val id = runCatching { JSONObject(bodyText).optString("id", "sent") }.getOrDefault("sent")
                EmailDispatchResult.SentViaResend(id)
            } else {
                val errMsg = runCatching { JSONObject(bodyText).optString("message", "") }.getOrDefault("")
                Log.w(TAG, "Resend returned HTTP $status")
                EmailDispatchResult.Failed(
                    if (errMsg.isNotBlank()) "Resend error: $errMsg"
                    else "Unable to send email (HTTP $status)."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Resend API request failed", e)
            EmailDispatchResult.Failed("Network error while sending email. Check connection and try again.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
