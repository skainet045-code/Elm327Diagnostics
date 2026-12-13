package com.example.elmdiag.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Shares an app-generated report without exposing a file:// URI. */
object ReportFileSharer {
    fun shareBytes(
        context: Context,
        fileName: String,
        mimeType: String,
        content: ByteArray
    ) {
        require(fileName.isNotBlank()) { "Report file name is required" }
        require(mimeType == "application/pdf" || mimeType == "text/csv") {
            "Only PDF and CSV reports can be shared"
        }
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { if (mimeType == "application/pdf") "report.pdf" else "session.csv" }
        val directory = File(context.cacheDir, "reports").apply {
            check(isDirectory || mkdirs()) { "Could not create report cache directory" }
        }
        val file = File(directory, safeName)
        file.writeBytes(content)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, safeName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, "Поделиться файлом")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
