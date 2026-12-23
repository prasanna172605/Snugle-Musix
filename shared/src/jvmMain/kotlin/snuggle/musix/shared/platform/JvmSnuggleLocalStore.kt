package snuggle.musix.shared.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import snuggle.musix.shared.model.SnugglePersistedState
import java.awt.Desktop
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

class JvmSnuggleLocalStore : SnuggleLocalStore {
  private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = false
    encodeDefaults = true
  }

  private val prettyJson = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    encodeDefaults = true
  }

  private val baseDir: File by lazy {
    val localAppData = System.getenv("LOCALAPPDATA")
    val dir = if (!localAppData.isNullOrBlank()) {
      File(localAppData, "SnuggleMusix")
    } else {
      File(System.getProperty("user.home"), ".snugglemusix")
    }
    if (!dir.exists()) dir.mkdirs()
    dir
  }

  private val stateFile: File get() = File(baseDir, "snuggle_state.json")

  override fun storageLocationDescription(): String = stateFile.absolutePath

  override fun storageSizeBytes(): Long = runCatching {
    if (baseDir.exists()) {
      baseDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    } else {
      0L
    }
  }.getOrDefault(0L)

  override fun openDataFolder() {
    runCatching {
      if (!baseDir.exists()) baseDir.mkdirs()
      if (Desktop.isDesktopSupported()) {
        Desktop.getDesktop().open(baseDir)
      }
    }
  }

  override fun clearImageCache() {
    clearDesktopImageCache()
  }

  override suspend fun exportBackup(state: SnugglePersistedState): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val downloads = File(System.getProperty("user.home"), "Downloads").takeIf { it.isDirectory } ?: baseDir
      val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
      val target = File(downloads, "snuggle_backup_$stamp.json")
      val encoded = prettyJson.encodeToString(SnugglePersistedState.serializer(), state)
      target.writeText(encoded, Charsets.UTF_8)
      target.absolutePath
    }
  }

  override suspend fun importBackup(): Result<SnugglePersistedState> = withContext(Dispatchers.IO) {
    runCatching {
      var selected: File? = null
      SwingUtilities.invokeAndWait {
        val chooser = JFileChooser().apply {
          dialogTitle = "Import Snuggle Musix Backup (JSON)"
          fileFilter = FileNameExtensionFilter("JSON Backups (*.json)", "json")
          currentDirectory = File(System.getProperty("user.home"), "Downloads").takeIf { it.isDirectory } ?: baseDir
        }
        val rc = chooser.showOpenDialog(null)
        if (rc == JFileChooser.APPROVE_OPTION) {
          selected = chooser.selectedFile
        }
      }
      val file = selected ?: throw IllegalStateException("Import cancelled")
      val raw = file.readText(Charsets.UTF_8)
      json.decodeFromString(SnugglePersistedState.serializer(), raw)
    }
  }

  override suspend fun load(): SnugglePersistedState = withContext(Dispatchers.IO) {
    if (!stateFile.exists()) return@withContext SnugglePersistedState()
    runCatching {
      json.decodeFromString(SnugglePersistedState.serializer(), stateFile.readText(Charsets.UTF_8))
    }.getOrDefault(SnugglePersistedState())
  }

  override suspend fun save(state: SnugglePersistedState): Unit = withContext(Dispatchers.IO) {
    runCatching {
      val tmp = File(baseDir, "snuggle_state.json.tmp")
      tmp.writeText(json.encodeToString(SnugglePersistedState.serializer(), state), Charsets.UTF_8)
      if (!tmp.renameTo(stateFile)) {
        stateFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
        tmp.delete()
      }
    }
    Unit
  }
}
