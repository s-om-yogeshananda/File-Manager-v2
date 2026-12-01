package com.filemanagerpro.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fmp_settings")

/** Sort and view choice remembered separately for one folder (or one category). */
data class FolderPref(val sortBy: String, val asc: Boolean, val grid: Boolean)

/** SortBy values: NAME, DATE, SIZE, TYPE. ThemeMode values: LIGHT, DARK, GRADIENT. */
data class AppSettings(
    val accent: Long = 0xFF8B5CF6,
    val gridLayout: Boolean = false,
    val sortBy: String = "NAME",
    val sortAscending: Boolean = true,
    val showHidden: Boolean = false,
    val showExtensions: Boolean = true,
    val defaultLocation: String = "",
    val favorites: Set<String> = emptySet(),
    val useTrash: Boolean = true,
    val trashRetentionDays: Int = 30,
    val recent: List<String> = emptyList(),
    val themeMode: String = "GRADIENT",
    val gradA: Long = 0xFF080B16,
    val gradB: Long = 0xFF11182A,
    val confirmDelete: Boolean = true,
    val showThumbs: Boolean = true,
    val builtInViewers: Boolean = true,
    val vaultHash: String = "",
    val folderPrefs: Map<String, FolderPref> = emptyMap(),
    val safTrees: Set<String> = emptySet()
)

object Keys {
    val ACCENT = longPreferencesKey("accent")
    val GRID = booleanPreferencesKey("grid")
    val SORT_BY = stringPreferencesKey("sort_by")
    val SORT_ASC = booleanPreferencesKey("sort_asc")
    val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
    val SHOW_EXT = booleanPreferencesKey("show_ext")
    val DEFAULT_LOC = stringPreferencesKey("default_loc")
    val FAVORITES = stringSetPreferencesKey("favorites")
    val USE_TRASH = booleanPreferencesKey("use_trash")
    val TRASH_DAYS = intPreferencesKey("trash_days")
    val RECENT = stringPreferencesKey("recent_opened")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val GRAD_A = longPreferencesKey("grad_a")
    val GRAD_B = longPreferencesKey("grad_b")
    val CONFIRM_DELETE = booleanPreferencesKey("confirm_delete")
    val SHOW_THUMBS = booleanPreferencesKey("show_thumbs")
    val BUILTIN_VIEWERS = booleanPreferencesKey("builtin_viewers")
    val VAULT_HASH = stringPreferencesKey("vault_hash")
    val FOLDER_PREFS = stringPreferencesKey("folder_prefs")
    val SAF_TREES = stringSetPreferencesKey("saf_trees")
}

private fun parsePrefs(s: String?): LinkedHashMap<String, FolderPref> {
    val m = LinkedHashMap<String, FolderPref>()
    s?.split("\n")?.forEach { line ->
        val p = line.split("\t")
        if (p.size == 4) m[p[0]] = FolderPref(p[1], p[2] == "1", p[3] == "1")
    }
    return m
}

private fun encodePrefs(m: Map<String, FolderPref>): String =
    m.entries.toList().takeLast(300).joinToString("\n") {
        "${it.key}\t${it.value.sortBy}\t${if (it.value.asc) 1 else 0}\t${if (it.value.grid) 1 else 0}"
    }

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            accent = p[Keys.ACCENT] ?: d.accent,
            gridLayout = p[Keys.GRID] ?: d.gridLayout,
            sortBy = p[Keys.SORT_BY] ?: d.sortBy,
            sortAscending = p[Keys.SORT_ASC] ?: d.sortAscending,
            showHidden = p[Keys.SHOW_HIDDEN] ?: d.showHidden,
            showExtensions = p[Keys.SHOW_EXT] ?: d.showExtensions,
            defaultLocation = p[Keys.DEFAULT_LOC] ?: d.defaultLocation,
            favorites = p[Keys.FAVORITES] ?: d.favorites,
            useTrash = p[Keys.USE_TRASH] ?: d.useTrash,
            trashRetentionDays = p[Keys.TRASH_DAYS] ?: d.trashRetentionDays,
            recent = p[Keys.RECENT]?.split("\n")?.filter { it.isNotEmpty() } ?: d.recent,
            themeMode = p[Keys.THEME_MODE] ?: d.themeMode,
            gradA = p[Keys.GRAD_A] ?: d.gradA,
            gradB = p[Keys.GRAD_B] ?: d.gradB,
            confirmDelete = p[Keys.CONFIRM_DELETE] ?: d.confirmDelete,
            showThumbs = p[Keys.SHOW_THUMBS] ?: d.showThumbs,
            builtInViewers = p[Keys.BUILTIN_VIEWERS] ?: d.builtInViewers,
            vaultHash = p[Keys.VAULT_HASH] ?: d.vaultHash,
            folderPrefs = parsePrefs(p[Keys.FOLDER_PREFS]),
            safTrees = p[Keys.SAF_TREES] ?: d.safTrees
        )
    }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    /** Adds the paths to favourites, or removes them all if every one is already a favourite. */
    suspend fun toggleFavorites(paths: Collection<String>) {
        context.dataStore.edit {
            val cur = it[Keys.FAVORITES] ?: emptySet()
            it[Keys.FAVORITES] = if (paths.all { p -> p in cur }) cur - paths.toSet() else cur + paths
        }
    }

    /** Remembers the last 10 files the user opened inside the app. */
    suspend fun addRecent(path: String) {
        context.dataStore.edit {
            val cur = (it[Keys.RECENT]?.split("\n") ?: emptyList()).filter { p -> p.isNotEmpty() && p != path }
            it[Keys.RECENT] = (listOf(path) + cur).take(10).joinToString("\n")
        }
    }

    suspend fun clearRecent() {
        context.dataStore.edit { it.remove(Keys.RECENT) }
    }

    suspend fun setFolderPref(key: String, pref: FolderPref) {
        context.dataStore.edit {
            val m = parsePrefs(it[Keys.FOLDER_PREFS])
            m.remove(key)
            m[key] = pref
            it[Keys.FOLDER_PREFS] = encodePrefs(m)
        }
    }

    suspend fun removeFolderPref(key: String) {
        context.dataStore.edit {
            val m = parsePrefs(it[Keys.FOLDER_PREFS])
            m.remove(key)
            it[Keys.FOLDER_PREFS] = encodePrefs(m)
        }
    }

    suspend fun clearFolderPrefs() {
        context.dataStore.edit { it.remove(Keys.FOLDER_PREFS) }
    }

    suspend fun addSafTree(uri: String) {
        context.dataStore.edit { it[Keys.SAF_TREES] = (it[Keys.SAF_TREES] ?: emptySet()) + uri }
    }

    suspend fun removeSafTree(uri: String) {
        context.dataStore.edit { it[Keys.SAF_TREES] = (it[Keys.SAF_TREES] ?: emptySet()) - uri }
    }
}
