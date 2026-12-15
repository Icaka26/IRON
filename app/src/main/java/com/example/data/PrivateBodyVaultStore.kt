package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Strictly on-device Private Body Vault storage + SHA-256 salted Vault PIN & 2FA verification code store.
 *
 * Security invariants:
 * - Private physique photos live ONLY inside `context.filesDir/private_body_vault/` (app-private internal storage).
 * - They are NEVER synced to Firestore or exposed to the Android MediaStore gallery.
 * - All file accesses validate filenames with an allowlist regex and enforce canonical path containment.
 * - Optional Vault PIN & 2FA verification codes are stored as salted SHA-256 hashes (never plaintext).
 * - Only when the user explicitly requests "Share Transformation", a clean Day 1 vs Today collage is rendered
 *   into `filesDir/shared_transformations/` for posting to IRON Arena Media.
 */
class PrivateBodyVaultStore(context: Context) {

    private val appContext = context.applicationContext
    private val vaultDir = File(appContext.filesDir, "private_body_vault").apply { mkdirs() }
    private val sharedDir = File(appContext.filesDir, "shared_transformations").apply { mkdirs() }
    private val metadataFile = File(vaultDir, "vault_index.json")
    private val prefs = appContext.getSharedPreferences("iron_secure_vault_prefs", Context.MODE_PRIVATE)

    private val safeFileNameRegex = Regex("^[a-zA-Z0-9_\\-]+\\.(jpg|png)$")

    private fun resolveSafeVaultFile(fileName: String): File {
        require(safeFileNameRegex.matches(fileName)) { "Invalid vault filename" }
        val target = File(vaultDir, fileName)
        val rootPath = vaultDir.canonicalPath + File.separator
        require(target.canonicalPath.startsWith(rootPath)) { "Path escapes vault directory" }
        return target
    }

    // --- SALTED SHA-256 PIN & 2FA CODE MANAGEMENT ---

    private fun sha256Salted(secret: String, saltB64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$saltB64:$secret".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hasVaultPin(): Boolean = !prefs.getString("vault_pin_hash", null).isNullOrBlank()

    fun setVaultPin(pin: String) {
        val clean = pin.filter { it.isDigit() }
        require(clean.length in 4..6) { "PIN must be 4-6 digits" }
        val salt = generateSalt()
        val hash = sha256Salted(clean, salt)
        prefs.edit()
            .putString("vault_pin_salt", salt)
            .putString("vault_pin_hash", hash)
            .apply()
    }

    fun verifyVaultPin(pin: String): Boolean {
        val salt = prefs.getString("vault_pin_salt", null) ?: return false
        val expected = prefs.getString("vault_pin_hash", null) ?: return false
        val actual = sha256Salted(pin.filter { it.isDigit() }, salt)
        return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expected.toByteArray(Charsets.UTF_8))
    }

    fun clearVaultPin() {
        prefs.edit().remove("vault_pin_salt").remove("vault_pin_hash").apply()
    }

    // --- 2FA VERIFICATION CODE STORE (PER-DEVICE SECURITY FACTOR) ---

    fun isLocalTwoFactorEnabled(): Boolean = prefs.getBoolean("two_factor_enabled", false)

    fun setLocalTwoFactorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("two_factor_enabled", enabled).apply()
    }

    fun generateAndStoreTwoFactorCode(): String {
        val codeInt = SecureRandom().nextInt(900000) + 100000
        val code = codeInt.toString()
        val salt = generateSalt()
        val hash = sha256Salted(code, salt)
        prefs.edit()
            .putString("two_fa_salt", salt)
            .putString("two_fa_hash", hash)
            .putLong("two_fa_issued_ms", System.currentTimeMillis())
            .apply()
        return code
    }

    fun verifyTwoFactorCode(inputCode: String): Boolean {
        val salt = prefs.getString("two_fa_salt", null) ?: return false
        val expected = prefs.getString("two_fa_hash", null) ?: return false
        val issuedAt = prefs.getLong("two_fa_issued_ms", 0L)
        // Codes expire after 10 minutes
        if (System.currentTimeMillis() - issuedAt > 10 * 60 * 1000L) return false
        val actual = sha256Salted(inputCode.filter { it.isDigit() }, salt)
        return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expected.toByteArray(Charsets.UTF_8))
    }

    // --- RESEND 6-DIGIT EMAIL VERIFICATION / 2FA / PASSWORD RESET CODE STORE ---

    fun issueEmailCode(purpose: EmailCodePurpose): String {
        val codeInt = SecureRandom().nextInt(900000) + 100000
        val code = codeInt.toString()
        val salt = generateSalt()
        val hash = sha256Salted(code, salt)
        val key = purpose.storageKey
        prefs.edit()
            .putString("email_code_salt_$key", salt)
            .putString("email_code_hash_$key", hash)
            .putLong("email_code_issued_$key", System.currentTimeMillis())
            .putInt("email_code_attempts_$key", 0)
            .apply()
        return code
    }

    fun otpLockoutRemainingSeconds(purpose: EmailCodePurpose): Int {
        val key = purpose.storageKey
        val untilMs = prefs.getLong("email_code_lockout_$key", 0L)
        val remaining = ((untilMs - System.currentTimeMillis()) / 1000L).toInt()
        return remaining.coerceAtLeast(0)
    }

    fun verifyEmailCode(
        purpose: EmailCodePurpose,
        inputCode: String,
        allowPreviewAdminCode: Boolean
    ): Boolean {
        val clean = inputCode.filter { it.isDigit() }
        if (clean.length != 6) return false
        if (otpLockoutRemainingSeconds(purpose) > 0) return false
        val key = purpose.storageKey
        val attempts = prefs.getInt("email_code_attempts_$key", 0)
        if (attempts >= 5) {
            prefs.edit().putLong("email_code_lockout_$key", System.currentTimeMillis() + 60_000L).apply()
            return false
        }

        // When Resend API key is not configured yet (or preview mode), allow admin code 000000
        if (allowPreviewAdminCode && clean == ResendEmailService.PREVIEW_ADMIN_CODE) {
            clearEmailCode(purpose)
            return true
        }

        val salt = prefs.getString("email_code_salt_$key", null) ?: return false
        val expected = prefs.getString("email_code_hash_$key", null) ?: return false
        val issuedAt = prefs.getLong("email_code_issued_$key", 0L)
        if (System.currentTimeMillis() - issuedAt > 10 * 60 * 1000L) return false

        val actual = sha256Salted(clean, salt)
        val matched = MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expected.toByteArray(Charsets.UTF_8))
        if (matched) {
            clearEmailCode(purpose)
        } else {
            val nextAttempts = attempts + 1
            val editor = prefs.edit().putInt("email_code_attempts_$key", nextAttempts)
            if (nextAttempts >= 5) {
                editor.putLong("email_code_lockout_$key", System.currentTimeMillis() + 60_000L)
            }
            editor.apply()
        }
        return matched
    }

    fun clearEmailCode(purpose: EmailCodePurpose) {
        val key = purpose.storageKey
        prefs.edit()
            .remove("email_code_salt_$key")
            .remove("email_code_hash_$key")
            .remove("email_code_issued_$key")
            .remove("email_code_attempts_$key")
            .remove("email_code_lockout_$key")
            .apply()
    }

    // --- SALTED LOCAL CREDENTIAL HASH (SUPPORTS REGISTER & PASSWORD RESET FLOW) ---

    private fun emailHashKey(email: String): String {
        val normalized = email.trim().lowercase(Locale.US)
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING).take(24)
    }

    fun saveAccountPassword(identifier: String, password: String) {
        if (identifier.isBlank() || password.length < 6) return
        val key = emailHashKey(identifier)
        val salt = generateSalt()
        val hash = sha256Salted(password, salt)
        val editor = prefs.edit()
            .putString("acct_pwd_salt_$key", salt)
            .putString("acct_pwd_hash_$key", hash)
        if (identifier.contains("@")) {
            editor.putString("last_registered_email", identifier.trim().lowercase(Locale.US))
            registerEmailInDirectory(identifier)
        } else {
            editor.putString("last_registered_phone", sanitizePhoneNumber(identifier))
        }
        editor.apply()
    }

    fun hasSavedPassword(identifier: String): Boolean {
        if (identifier.isBlank()) return false
        val key = emailHashKey(identifier)
        return !prefs.getString("acct_pwd_hash_$key", null).isNullOrBlank()
    }

    fun verifyAccountPassword(identifier: String, password: String): Boolean {
        if (identifier.isBlank() || password.isEmpty()) return false
        val key = emailHashKey(identifier)
        val salt = prefs.getString("acct_pwd_salt_$key", null) ?: return false
        val expected = prefs.getString("acct_pwd_hash_$key", null) ?: return false
        val actual = sha256Salted(password, salt)
        return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expected.toByteArray(Charsets.UTF_8))
    }

    fun lastKnownEmail(): String = prefs.getString("last_registered_email", "").orEmpty()

    fun lastKnownPhone(): String = prefs.getString("last_registered_phone", "").orEmpty()

    // --- VERIFIED EMAIL / PHONE LOCAL SESSION (NO FORCED GOOGLE SIGN-IN POPUP) ---

    data class LocalAuthSession(
        val uid: String,
        val method: String, // "email" or "phone"
        val email: String,
        val phone: String,
        val displayName: String,
        val signedInAtMs: Long,
        val needsOnboarding: Boolean = false
    )

    fun saveVerifiedLocalSession(
        method: String,
        email: String,
        phone: String,
        displayName: String,
        isNewRegistration: Boolean = false
    ): LocalAuthSession {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanPhone = sanitizePhoneNumber(phone)
        val anchor = cleanEmail.ifBlank { cleanPhone }.ifBlank { UUID.randomUUID().toString() }
        val uid = "local_${emailHashKey(anchor).lowercase(Locale.US)}"
        val now = System.currentTimeMillis()
        val session = LocalAuthSession(
            uid = uid,
            method = method,
            email = cleanEmail,
            phone = cleanPhone,
            displayName = displayName.trim().take(60),
            signedInAtMs = now,
            needsOnboarding = isNewRegistration
        )
        prefs.edit()
            .putString("local_session_uid", session.uid)
            .putString("local_session_method", session.method)
            .putString("local_session_email", session.email)
            .putString("local_session_phone", session.phone)
            .putString("local_session_name", session.displayName)
            .putLong("local_session_at_ms", session.signedInAtMs)
            .putBoolean("local_session_needs_onboarding", isNewRegistration)
            .apply()
        if (cleanEmail.isNotBlank()) {
            prefs.edit().putString("last_registered_email", cleanEmail).apply()
            registerEmailInDirectory(cleanEmail)
        }
        if (cleanPhone.isNotBlank()) {
            prefs.edit().putString("last_registered_phone", cleanPhone).apply()
        }
        recordSecurityEvent("Signed in via ${if (method == "phone") "Phone OTP" else "Email"} (${cleanEmail.ifBlank { cleanPhone }})")
        return session
    }

    fun markLocalOnboardingFinished() {
        prefs.edit().putBoolean("local_session_needs_onboarding", false).apply()
    }

    fun getVerifiedLocalSession(): LocalAuthSession? {
        val uid = prefs.getString("local_session_uid", null)?.takeIf { it.isNotBlank() } ?: return null
        return LocalAuthSession(
            uid = uid,
            method = prefs.getString("local_session_method", "email").orEmpty(),
            email = prefs.getString("local_session_email", "").orEmpty(),
            phone = prefs.getString("local_session_phone", "").orEmpty(),
            displayName = prefs.getString("local_session_name", "").orEmpty(),
            signedInAtMs = prefs.getLong("local_session_at_ms", 0L),
            needsOnboarding = prefs.getBoolean("local_session_needs_onboarding", false)
        )
    }

    fun clearVerifiedLocalSession() {
        recordSecurityEvent("Signed out of IRON session")
        prefs.edit()
            .remove("local_session_uid")
            .remove("local_session_method")
            .remove("local_session_email")
            .remove("local_session_phone")
            .remove("local_session_name")
            .remove("local_session_at_ms")
            .remove("local_session_needs_onboarding")
            .apply()
    }

    // --- REGISTERED DATABASE EMAIL DIRECTORY (FOR RESEND APP NEWS BROADCASTS) ---

    fun registerEmailInDirectory(email: String) {
        val clean = email.trim().lowercase(Locale.US)
        if (!isLikelyRealEmail(clean)) return
        val existing = loadDirectoryEmails().toMutableSet()
        if (existing.add(clean)) {
            val arr = JSONArray()
            existing.sorted().forEach { arr.put(it) }
            prefs.edit().putString("email_directory_json", arr.toString()).apply()
        }
    }

    fun loadDirectoryEmails(): List<String> {
        val raw = prefs.getString("email_directory_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).takeIf { isLikelyRealEmail(it) }
            }.distinct()
        }.getOrDefault(emptyList())
    }

    // --- SECURITY AUDIT LOG & AUTO-LOCK PREFERENCE ---

    fun isSessionAutoLockEnabled(): Boolean = prefs.getBoolean("session_auto_lock", false)

    fun setSessionAutoLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("session_auto_lock", enabled).apply()
        recordSecurityEvent(if (enabled) "Enabled Vault & Session Auto-Lock" else "Disabled Auto-Lock")
    }

    fun recordSecurityEvent(event: String) {
        val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        val existing = loadSecurityEvents().toMutableList()
        existing.add(0, "$stamp • ${event.take(100)}")
        val arr = JSONArray()
        existing.take(12).forEach { arr.put(it) }
        prefs.edit().putString("security_events_json", arr.toString()).apply()
    }

    fun loadSecurityEvents(): List<String> {
        val raw = prefs.getString("security_events_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    fun sanitizePhoneNumber(raw: String): String {
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }.take(15)
        return if (digits.isEmpty()) "" else if (hasPlus) "+$digits" else digits
    }

    fun isLikelyPhoneNumber(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        return digits.length in 7..15
    }

    // --- PRIVATE BODY PHOTO CRUD ---

    fun loadVaultPhotos(): List<PrivateVaultPhoto> {
        if (!metadataFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(metadataFile.readText(Charsets.UTF_8))
            val raw = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val fileName = obj.optString("fileName", "")
                if (!safeFileNameRegex.matches(fileName)) return@mapNotNull null
                val file = resolveSafeVaultFile(fileName)
                if (!file.exists()) return@mapNotNull null
                PrivateVaultPhoto(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    fileName = fileName,
                    filePath = file.absolutePath,
                    dateLabel = obj.optString("dateLabel", "Day 1"),
                    dayNumber = obj.optInt("dayNumber", 1).coerceAtLeast(1),
                    weightKg = obj.optDouble("weightKg", 75.0),
                    note = obj.optString("note", ""),
                    timestampMs = obj.optLong("timestampMs", file.lastModified())
                )
            }
            raw.sortedBy { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    private fun saveVaultIndex(photos: List<PrivateVaultPhoto>) {
        val arr = JSONArray()
        photos.sortedBy { it.timestampMs }.forEach { photo ->
            arr.put(
                JSONObject().apply {
                    put("id", photo.id)
                    put("fileName", photo.fileName)
                    put("dateLabel", photo.dateLabel)
                    put("dayNumber", photo.dayNumber)
                    put("weightKg", photo.weightKg)
                    put("note", photo.note)
                    put("timestampMs", photo.timestampMs)
                }
            )
        }
        metadataFile.writeText(arr.toString(), Charsets.UTF_8)
    }

    fun importPrivatePhoto(
        sourceUri: Uri,
        weightKg: Double,
        note: String
    ): PrivateVaultPhoto {
        val existing = loadVaultPhotos()
        val nowMs = System.currentTimeMillis()
        val firstTs = existing.minOfOrNull { it.timestampMs } ?: nowMs
        val elapsedDays = (((nowMs - firstTs) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
        val dayNum = if (existing.isEmpty()) 1 else maxOf(elapsedDays, existing.size + 1)
        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(nowMs))

        val id = "v_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val fileName = "$id.jpg"
        val destFile = resolveSafeVaultFile(fileName)

        // Decode safely and compress to <= 1280px max dimension inside app-private vault
        val bitmap = decodeScaledBitmapFromUri(sourceUri, 1280)
            ?: throw IllegalArgumentException("Could not read selected image")
        try {
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } finally {
            bitmap.recycle()
        }

        val entry = PrivateVaultPhoto(
            id = id,
            fileName = fileName,
            filePath = destFile.absolutePath,
            dateLabel = dateLabel,
            dayNumber = dayNum,
            weightKg = weightKg,
            note = note.trim().take(180),
            timestampMs = nowMs
        )
        saveVaultIndex(existing + entry)
        return entry
    }

    fun deletePrivatePhoto(photoId: String): List<PrivateVaultPhoto> {
        val existing = loadVaultPhotos()
        val target = existing.firstOrNull { it.id == photoId }
        if (target != null && safeFileNameRegex.matches(target.fileName)) {
            runCatching { resolveSafeVaultFile(target.fileName).delete() }
        }
        val remaining = existing.filterNot { it.id == photoId }
        saveVaultIndex(remaining)
        return remaining
    }

    fun decodeVaultBitmapForAi(photo: PrivateVaultPhoto, maxDim: Int = 896): Bitmap? {
        if (!safeFileNameRegex.matches(photo.fileName)) return null
        val file = resolveSafeVaultFile(photo.fileName)
        if (!file.exists()) return null
        return decodeScaledBitmapFromFile(file, maxDim)
    }

    /**
     * Generates a crisp monochrome editorial side-by-side "Day 1 vs Day X" transformation JPEG
     * ONLY when the user explicitly taps "Share Transformation to IRON Arena".
     */
    fun createDay1VsLatestCollage(
        day1: PrivateVaultPhoto,
        latest: PrivateVaultPhoto,
        athleteName: String
    ): String {
        val bmp1 = decodeVaultBitmapForAi(day1, 900)
            ?: throw IllegalStateException("Day 1 photo unavailable")
        val bmp2 = decodeVaultBitmapForAi(latest, 900)
            ?: run {
                bmp1.recycle()
                throw IllegalStateException("Latest photo unavailable")
            }

        val width = 1080
        val height = 840
        val outBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(outBmp)
            canvas.drawColor(Color.WHITE)

            // Header bar
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A0A0A")
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B6B6B")
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val delta = latest.weightKg - day1.weightKg
            val deltaText = String.format(Locale.US, "%+.1f kg", delta)
            canvas.drawText("IRON TRANSFORMATION", 40f, 64f, headerPaint)
            canvas.drawText(
                "$athleteName  •  Day ${day1.dayNumber} vs Day ${latest.dayNumber} ($deltaText)",
                40f,
                100f,
                subPaint
            )

            // Left & Right photo frames
            val leftRect = RectF(40f, 128f, 524f, 740f)
            val rightRect = RectF(556f, 128f, 1040f, 740f)
            drawCenterCropped(canvas, bmp1, leftRect)
            drawCenterCropped(canvas, bmp2, rightRect)

            // Subtle borders
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E5E5E5")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(leftRect, borderPaint)
            canvas.drawRect(rightRect, borderPaint)

            // Dark pill labels at bottom of each frame
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0A0A") }
            val pillGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4AF37") }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val pillDarkTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A0A0A")
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            canvas.drawRoundRect(RectF(56f, 682f, 340f, 724f), 12f, 12f, pillPaint)
            canvas.drawText(
                "DAY ${day1.dayNumber} • ${String.format(Locale.US, "%.1f", day1.weightKg)} kg",
                74f,
                711f,
                pillTextPaint
            )

            canvas.drawRoundRect(RectF(572f, 682f, 896f, 724f), 12f, 12f, pillGoldPaint)
            canvas.drawText(
                "DAY ${latest.dayNumber} • ${String.format(Locale.US, "%.1f", latest.weightKg)} kg",
                590f,
                711f,
                pillDarkTextPaint
            )

            // Footer dates
            canvas.drawText(day1.dateLabel, 40f, 786f, subPaint)
            canvas.drawText(latest.dateLabel, 556f, 786f, subPaint)

            val outFileName = "transform_${UUID.randomUUID().toString().replace("-", "").take(10)}.jpg"
            val outFile = File(sharedDir, outFileName)
            FileOutputStream(outFile).use { stream ->
                outBmp.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            }
            return Uri.fromFile(outFile).toString()
        } finally {
            bmp1.recycle()
            bmp2.recycle()
            outBmp.recycle()
        }
    }

    private fun drawCenterCropped(canvas: Canvas, src: Bitmap, dst: RectF) {
        val srcRatio = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
        val dstRatio = dst.width() / dst.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt()
            val left = ((src.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, (left + cropW).coerceAtMost(src.width), src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt()
            val top = ((src.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, src.width, (top + cropH).coerceAtMost(src.height))
        }
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun decodeScaledBitmapFromUri(uri: Uri, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        val sample = computeInSampleSize(opts.outWidth, opts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null
        return scaleDownIfNeeded(decoded, maxDim)
    }

    private fun decodeScaledBitmapFromFile(file: File, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        val sample = computeInSampleSize(opts.outWidth, opts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        return scaleDownIfNeeded(decoded, maxDim)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= maxDim && height / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(src.width, src.height)
        if (maxSide <= maxDim) return src
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = (src.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
        if (scaled != src) src.recycle()
        return scaled
    }
}
