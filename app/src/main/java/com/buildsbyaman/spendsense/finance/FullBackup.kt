package com.buildsbyaman.spendsense.finance

import android.util.JsonReader
import android.util.JsonToken
import java.io.IOException
import java.io.StringReader
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONException
import org.json.JSONObject


internal const val BackupFileLimit = 16 * 1024 * 1024
internal const val MinimumBackupPasswordLength = 12

internal sealed interface BackupEnvelope {
    data class Encrypted(val json: JSONObject) : BackupEnvelope
    data class LegacyUnencrypted(val json: JSONObject) : BackupEnvelope
    data class JsonExport(val json: JSONObject) : BackupEnvelope
}

internal object FullBackup {
    private const val Format = "spendsense-encrypted-backup"
    private const val Version = 1
    private const val Iterations = 600_000
    private const val SaltBytes = 16
    private const val NonceBytes = 12
    private const val TagBits = 128
    private val random = SecureRandom()

    fun envelope(text: String): BackupEnvelope {
        require(text.length <= BackupFileLimit) { "Backup file exceeds the 16 MB size limit." }
        val envelope = try {
            readBackupObject(text.removePrefix("\uFEFF"))
        } catch (error: IOException) {
            throw IllegalArgumentException("Choose an encrypted SpendSense Pro backup or a supported legacy ledger backup.", error)
        } catch (error: JSONException) {
            throw IllegalArgumentException("Choose an encrypted SpendSense Pro backup or a supported legacy ledger backup.", error)
        }
        val format = envelope.opt("format")
        if (format == 1) {
            require(envelope.optJSONArray("wallets") != null && envelope.optJSONArray("transactions") != null) {
                "This legacy ledger backup is missing wallets or transactions."
            }
            return BackupEnvelope.LegacyUnencrypted(envelope)
        }
        if (format == "spendsense-export") {
            require(envelope.opt("version") == 2) {
                "This SpendSense Pro export version isn’t supported."
            }
            return BackupEnvelope.JsonExport(envelope)
        }
        require(format == Format) {
            "This backup format is unsupported. Keep the original file for migration."
        }
        require(envelope.opt("version") == Version) { "This SpendSense Pro backup version isn’t supported." }
        return BackupEnvelope.Encrypted(envelope)
    }

    fun write(
        ledger: Ledger,
        preferences: BackupAppPreferences,
        walletNumbers: Map<Long, String>,
        password: String,
    ): String {
        require(password.length >= MinimumBackupPasswordLength)
        validateRestoredLedger(ledger)
        ledger.validateWalletNumbers(walletNumbers)
        val body = JSONObject().apply {
            put("backup", ledger.backupJson(preferences))
            put("walletNumbers", JSONObject().apply {
                walletNumbers.forEach { (id, number) -> put(id.toString(), number) }
            })
        }.toString().encodeToByteArray()
        val salt = ByteArray(SaltBytes).also(random::nextBytes)
        val nonce = ByteArray(NonceBytes).also(random::nextBytes)
        val encrypted = try {
            val encodedCiphertextSize = (body.size.toLong() + TagBits / 8 + 2) / 3 * 4
            require(encodedCiphertextSize <= BackupFileLimit) { "Backup file exceeds the 16 MB size limit." }
            cipher(Cipher.ENCRYPT_MODE, password, salt, nonce).doFinal(body)
        } finally {
            body.fill(0)
        }
        val encoder = Base64.getEncoder()
        return JSONObject().apply {
            put("format", Format)
            put("version", Version)
            put("salt", encoder.encodeToString(salt))
            put("nonce", encoder.encodeToString(nonce))
            put("data", encoder.encodeToString(encrypted))
        }.toString().also {
            require(it.length <= BackupFileLimit) { "Backup file exceeds the 16 MB size limit." }
        }
    }

    fun read(envelope: JSONObject, password: String): RestoredBackupResult {
        require(envelope.opt("format") == Format && envelope.opt("version") == Version) {
            "This SpendSense Pro backup version isn’t supported."
        }
        val decoder = Base64.getDecoder()
        val (salt, nonce, encrypted) = try {
            val encoded = envelope.getString("data")
            require(encoded.length <= BackupFileLimit)
            val saltText = envelope.getString("salt")
            val nonceText = envelope.getString("nonce")
            require(saltText.length <= (SaltBytes + 2) / 3 * 4 && nonceText.length <= (NonceBytes + 2) / 3 * 4)
            val salt = decoder.decode(saltText)
            val nonce = decoder.decode(nonceText)
            val encrypted = decoder.decode(encoded)
            require(salt.size == SaltBytes && nonce.size == NonceBytes && encrypted.size > TagBits / 8)
            Triple(salt, nonce, encrypted)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("This encrypted backup file is invalid or damaged.")
        } catch (_: JSONException) {
            throw IllegalArgumentException("This encrypted backup file is incomplete.")
        }
        val bytes = try {
            cipher(Cipher.DECRYPT_MODE, password, salt, nonce).doFinal(encrypted)
        } catch (_: BadPaddingException) {
            throw IllegalArgumentException("The password is incorrect or the backup file is damaged.")
        }
        val body = try {
            readBackupObject(bytes.decodeToString(throwOnInvalidSequence = true))
        } catch (error: IOException) {
            throw IllegalArgumentException("The decrypted backup contains invalid JSON.", error)
        } catch (error: JSONException) {
            throw IllegalArgumentException("The decrypted backup contains invalid JSON.", error)
        } finally {
            bytes.fill(0)
        }
        val backup = body.getJSONObject("backup")
        val preferenceData = backup.getJSONObject("preferences")
        require(!preferenceData.optBoolean("includesAvatar") || preferenceData.has("avatarBase64")) {
            "This encrypted backup is missing its profile photo field."
        }
        val (ledger, preferences) = readLedgerBackupInternal(backup)
        val numbers = body.getJSONObject("walletNumbers")
        val walletNumbers = numbers.keys().asSequence().associate { key ->
            val id = key.toLongOrNull()
            require(id != null && id > 0 && id.toString() == key) { "Backup contains an invalid wallet number ID." }
            val number = numbers.get(key)
            require(number is String) { "Backup contains an invalid wallet number." }
            id to number
        }
        ledger.validateWalletNumbers(walletNumbers)
        return RestoredBackupResult(
            ledger = validateRestoredLedger(ledger),
            sourceLabel = "encrypted full backup",
            preferences = checkNotNull(preferences),
            walletNumbers = walletNumbers,
        )
    }

    fun readLegacy(body: JSONObject): RestoredBackupResult {
        require(body.opt("format") == 1) { "This legacy backup format is unsupported." }
        val (ledger, preferences) = readLedgerBackupInternal(body)
        return RestoredBackupResult(
            ledger = validateRestoredLedger(ledger),
            sourceLabel = "legacy JSON backup",
            preferences = preferences,
            walletNumbers = emptyMap(),
            isLegacy = true,
        )
    }

    fun readExport(body: JSONObject): RestoredBackupResult = readExportLedgerBackup(body)

    private fun cipher(mode: Int, password: String, salt: ByteArray, nonce: ByteArray): Cipher {
        val passwordChars = password.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, Iterations, 256)
        passwordChars.fill('\u0000')
        val keyBytes = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TagBits, nonce))
                updateAAD("$Format:$Version".encodeToByteArray())
            }
        } finally {
            keyBytes.fill(0)
        }
    }
}

private fun readBackupObject(text: String): JSONObject {
    // Android's JSONObject parser is lenient and recursive, and silently keeps the last duplicate key.
    JsonReader(StringReader(text)).use { reader ->
        if (reader.peek() != JsonToken.BEGIN_OBJECT) throw JSONException("Expected a backup object.")
        reader.validateBackupValue(depth = 0)
        if (reader.peek() != JsonToken.END_DOCUMENT) throw JSONException("Unexpected data after the backup object.")
    }
    return JSONObject(text)
}

private const val MaxBackupJsonDepth = 32

private fun JsonReader.validateBackupValue(depth: Int) {
    require(depth <= MaxBackupJsonDepth) { "The backup file is nested too deeply." }
    when (peek()) {
        JsonToken.BEGIN_OBJECT -> {
            beginObject()
            val names = mutableSetOf<String>()
            while (hasNext()) {
                require(names.add(nextName())) { "The backup contains a duplicate JSON field." }
                validateBackupValue(depth + 1)
            }
            endObject()
        }
        JsonToken.BEGIN_ARRAY -> {
            beginArray()
            while (hasNext()) validateBackupValue(depth + 1)
            endArray()
        }
        JsonToken.STRING, JsonToken.NUMBER -> nextString()
        JsonToken.BOOLEAN -> nextBoolean()
        JsonToken.NULL -> nextNull()
        else -> throw JSONException("Expected a backup value.")
    }
}

internal fun Ledger.validateWalletNumbers(numbers: Map<Long, String>) {
    val walletsById = wallets.associateBy(Wallet::id)
    numbers.forEach { (id, number) ->
        val maxLength = when (walletsById[id]?.type) {
            WalletType.Bank -> 34
            WalletType.Card -> 19
            else -> 0
        }
        require(number.length in 1..maxLength && number.all { it in '0'..'9' }) {
            "Backup contains an invalid wallet number."
        }
        val ending = number.takeLast(4).takeIf { it.length == 4 }
        require(walletsById[id]?.numberEnding == ending) {
            "A wallet number does not match its saved ending."
        }
    }
}
