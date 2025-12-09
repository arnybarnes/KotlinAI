package com.kruel.localai.mlc

import android.content.Context
import android.content.res.AssetManager
import com.kruel.localai.chat.ModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

private const val MLC_MODEL_ROOT = "models"

class MlcModelInstaller(private val context: Context) {
    private val installRoot = File(context.filesDir, "mlc-models")

    suspend fun ensureInstalled(model: ModelConfig): File = withContext(Dispatchers.IO) {
        val targetDir = File(installRoot, model.id)
        if (targetDir.exists()) return@withContext targetDir
        copyAssetFolder("$MLC_MODEL_ROOT/${model.assetSubDir}", targetDir)
        targetDir
    }

    private fun copyAssetFolder(assetPath: String, targetDir: File) {
        val assetManager = context.assets
        val files = assetManager.list(assetPath) ?: emptyArray()
        if (files.isEmpty()) {
            throw IllegalStateException("No assets found at $assetPath. Place your compiled MLC model there.")
        }
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }

        files.forEach { name ->
            val path = "$assetPath/$name"
            val subFiles = assetManager.list(path) ?: emptyArray()
            val outFile = File(targetDir, name)
            if (subFiles.isEmpty()) {
                copyAssetFile(assetManager, path, outFile)
            } else {
                copyAssetFolder(path, outFile)
            }
        }
    }

    private fun copyAssetFile(assetManager: AssetManager, assetPath: String, outFile: File) {
        assetManager.open(assetPath).use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
    }
}
