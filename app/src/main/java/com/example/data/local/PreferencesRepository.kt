package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PlayerStyle
import com.example.model.SurfaceStyle
import com.example.model.UserProfile
import com.example.ui.theme.AppFontChoice
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "xplay_prefs")

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val DISPLAY_NAME = stringPreferencesKey("display_name")
    val AVATAR_URI = stringPreferencesKey("avatar_uri")
    val COVER_URI = stringPreferencesKey("cover_uri")
    val PLAYER_STYLE = stringPreferencesKey("player_style")
    val SURFACE_STYLE = stringPreferencesKey("surface_style")
    val FONT_CHOICE = stringPreferencesKey("font_choice")
    val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
  }

  val userProfileFlow: Flow<UserProfile> = context.dataStore.data.map { prefs ->
    UserProfile(
      displayName = prefs[Keys.DISPLAY_NAME] ?: "Xplay Listener",
      avatarUri = prefs[Keys.AVATAR_URI],
      coverUri = prefs[Keys.COVER_URI],
      playerStyle = PlayerStyle.fromId(prefs[Keys.PLAYER_STYLE]),
      surfaceStyle = SurfaceStyle.fromId(prefs[Keys.SURFACE_STYLE]),
      fontChoice = AppFontChoice.fromId(prefs[Keys.FONT_CHOICE]),
      offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
    )
  }

  suspend fun updateDisplayName(name: String) {
    val trimmed = name.trim()
    if (trimmed.isNotEmpty()) {
      context.dataStore.edit { it[Keys.DISPLAY_NAME] = trimmed }
    }
  }

  suspend fun updatePlayerStyle(style: PlayerStyle) {
    context.dataStore.edit { it[Keys.PLAYER_STYLE] = style.id }
  }

  suspend fun updateSurfaceStyle(style: SurfaceStyle) {
    context.dataStore.edit { it[Keys.SURFACE_STYLE] = style.id }
  }

  suspend fun updateFontChoice(font: AppFontChoice) {
    context.dataStore.edit { it[Keys.FONT_CHOICE] = font.id }
  }

  suspend fun updateOfflineMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
  }

  suspend fun saveAvatarFromUri(uri: Uri): String? =
    savePickedImage(uri, "avatar_${System.currentTimeMillis()}.jpg")?.also { savedPath ->
      context.dataStore.edit { it[Keys.AVATAR_URI] = savedPath }
    }

  suspend fun saveCoverFromUri(uri: Uri): String? =
    savePickedImage(uri, "cover_${System.currentTimeMillis()}.jpg")?.also { savedPath ->
      context.dataStore.edit { it[Keys.COVER_URI] = savedPath }
    }

  private suspend fun savePickedImage(uri: Uri, fileName: String): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, "profile_media").apply { mkdirs() }
        val prefix = fileName.substringBefore("_")
        dir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { it.delete() }
        val outFile = File(dir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
          outFile.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        Uri.fromFile(outFile).toString()
      }.getOrNull()
    }
}
