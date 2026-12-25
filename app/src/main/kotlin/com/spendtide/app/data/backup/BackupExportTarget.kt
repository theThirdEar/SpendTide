package com.spendtide.app.data.backup

import java.io.OutputStream

interface BackupExportTarget {
    fun openOutputStream(): OutputStream

    fun delete()
}
