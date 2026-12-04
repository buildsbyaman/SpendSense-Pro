package com.buildsbyaman.spendsense.platform

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.buildsbyaman.spendsense.finance.BackupFileLimit
import com.buildsbyaman.spendsense.finance.FullBackup
import java.io.FilterInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.buildsbyaman.spendsense.finance.BackupEnvelope

internal suspend fun inspectBackupDocument(context: Context, uri: Uri): Pair<String, BackupEnvelope> =
    withContext(Dispatchers.IO) {
        val input = checkNotNull(context.contentResolver.openInputStream(uri))
        val text = readBackupText(input)
        val name = queryBackupDisplayName(context, uri) ?: "Selected file"
        name to FullBackup.envelope(text)
    }

internal fun readBackupText(input: InputStream, byteLimit: Int = BackupFileLimit): String {
    require(byteLimit in 1..BackupFileLimit)
    val bounded = object : FilterInputStream(input) {
        private var remaining = byteLimit

        override fun read(): Int {
            val value = super.read()
            if (value >= 0) consume(1)
            return value
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            val count = super.read(buffer, offset, minOf(length, remaining + 1))
            if (count > 0) consume(count)
            return count
        }

        private fun consume(count: Int) {
            require(count <= remaining) { "Backup file exceeds the 16 MB size limit." }
            remaining -= count
        }
    }
    val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    return try {
        InputStreamReader(bounded, decoder).buffered().use { it.readText() }
    } catch (_: CharacterCodingException) {
        throw IllegalArgumentException("This backup is not a valid UTF-8 file.")
    }
}

private fun queryBackupDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index)?.takeIf { it.isNotBlank() } else null
    }
}.getOrNull()
