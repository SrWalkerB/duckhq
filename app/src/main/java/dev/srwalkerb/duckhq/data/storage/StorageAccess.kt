package dev.srwalkerb.duckhq.data.storage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import androidx.core.content.ContextCompat
import java.io.File

/** Acesso ao armazenamento inteiro ("Acesso a todos os arquivos" no Android 11+). */
object StorageAccess {
    /** Identifica, no banco, as HQs achadas pela busca no celular inteiro. */
    const val DEVICE_SOURCE = "device:all"

    fun hasAllFiles(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    /** Memória interna e cartões SD montados. */
    fun roots(context: Context): List<File> {
        val list = mutableListOf(Environment.getExternalStorageDirectory())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.getSystemService(StorageManager::class.java)?.storageVolumes?.mapNotNull { it.directory }?.forEach { dir ->
                if (list.none { it.absolutePath == dir.absolutePath }) list += dir
            }
        }
        return list.filter { it.canRead() }
    }
}
