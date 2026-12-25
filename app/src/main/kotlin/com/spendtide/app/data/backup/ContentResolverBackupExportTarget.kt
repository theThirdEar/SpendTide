package com.spendtide.app.data.backup

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException
import java.io.OutputStream

class ContentResolverBackupExportTarget(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
) : BackupExportTarget {
    override fun openOutputStream(): OutputStream =
        contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("无法打开导出目标 URI")

    override fun delete() {
        contentResolver.delete(uri, null, null)
    }
}
