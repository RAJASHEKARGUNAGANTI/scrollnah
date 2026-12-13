package com.unscroll.app.service

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.os.ParcelFileDescriptor

/**
 * Android's own Google backup ("Auto Backup") copies the files listed in res/xml/data_extraction_rules.xml
 * (Android 12+) or backup_rules.xml by itself, about once a day. This agent only hears when a restore
 * has finished (a new phone, or ScrollNah reinstalled with the same Google account), so the app can
 * tidy up on its next start ([RestoreCleanup]). It runs in a bare process: no app container here.
 *
 * The two methods below are for the older key-value backup, which ScrollNah doesn't use
 * (android:fullBackupOnly="true" in the manifest).
 */
class GoogleBackupAgent : BackupAgent() {
    override fun onBackup(oldState: ParcelFileDescriptor?, data: BackupDataOutput?, newState: ParcelFileDescriptor?) = Unit
    override fun onRestore(data: BackupDataInput?, appVersionCode: Int, newState: ParcelFileDescriptor?) = Unit

    override fun onRestoreFinished() {
        RestoreCleanup.markPending(this)
    }
}
