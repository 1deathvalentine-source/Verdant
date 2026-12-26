package com.example.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLanguage(val code: String, val nativeName: String) {
    SYSTEM("system", "System"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    RUSSIAN("ru", "Русский"),
    JAPANESE("ja", "日本語");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code == code } ?: SYSTEM
        }
    }
}

/**
 * Resolves [selected] against the current device locale.
 * Supported device languages: EN, ES, RU, JA.
 * Any unsupported device language falls back to ENGLISH.
 */
fun resolveAppLanguage(
    selected: AppLanguage,
    locale: Locale = Locale.getDefault()
): AppLanguage {
    if (selected != AppLanguage.SYSTEM) return selected
    return when (locale.language.lowercase(Locale.ROOT)) {
        "ru" -> AppLanguage.RUSSIAN
        "es" -> AppLanguage.SPANISH
        "ja" -> AppLanguage.JAPANESE
        else -> AppLanguage.ENGLISH
    }
}

/**
 * Immutable interface implemented by singleton language objects.
 * Avoids a 250+ argument constructor that overflows ART's 255-register invoke limit (VerifyError).
 */
@Immutable
interface VerdantStrings {
    val language: AppLanguage
    // Nav
    val navHome: String
    val navLibrary: String
    val navSettings: String
    // Greetings
    val greetingMorning: String
    val greetingDay: String
    val greetingEvening: String
    val greetingNight: String
    // Welcome
    val welcomeBadge: String
    val welcomeBadgeLost: String
    val welcomeTitle: String
    val welcomeTitleLost: String
    val welcomeDesc: String
    val welcomeDescLost: String
    val welcomeChooseFolder: String
    val welcomeChooseFolderAgain: String
    val welcomeCreateFolder: String
    val welcomeBottomNote: String
    val scanningFolder: (Int) -> String
    // Create folder dialog
    val createFolderTitle: String
    val createFolderIntro: String
    val createFolderStep1: String
    val createFolderStep2: String
    val createFolderStep3: String
    val createFolderStep4: String
    val createFolderPickNow: String
    // Home
    val localLibraryFallback: String
    val heroCount: (Int, Int) -> String
    val actionListen: String
    val actionRefresh: String
    val actionMix: String
    val actionSeeAll: String
    val tabAllSongs: String
    val tabAlbums: String
    val tabArtists: String
    val tabPlaylists: String
    val tabFavorites: String
    val tabRecent: String
    val emptyFolderTitle: String
    val emptyFolderSubtitle: String
    val actionRescan: String
    val actionChangeFolder: String
    val sectionRecentlyPlayed: String
    val sectionFavoriteTracks: String
    val sectionRecentlyAdded: String
    val tracksCountShort: (Int) -> String
    // Library
    val searchPlaceholder: String
    val sortTitle: String
    val sortArtist: String
    val sortAlbum: String
    val sortRecent: String
    val emptySearchTitle: String
    val emptySearchSubtitle: String
    val emptyAlbumsTitle: String
    val emptyAlbumsSubtitle: String
    val emptyArtistsTitle: String
    val emptyArtistsSubtitle: String
    val emptyPlaylistsTitle: String
    val emptyPlaylistsSubtitle: String
    val emptyFavoritesTitle: String
    val emptyFavoritesSubtitle: String
    val emptyRecentTitle: String
    val emptyRecentSubtitle: String
    val artistMeta: (Int, Int) -> String
    val albumMetaShort: (String, Int) -> String
    val cdSort: String
    val cdClear: String
    val cdMore: String
    val cdNewPlaylist: String
    // Track actions & metadata
    val playNext: String
    val addToQueue: String
    val addToPlaylist: String
    val removeFromPlaylist: String
    val fileInfo: String
    val rename: String
    val delete: String
    val cancel: String
    val save: String
    val create: String
    val close: String
    val done: String
    val apply: String
    val reset: String
    val system: String
    val back: String
    val edit: String
    val unknownArtist: String
    val unknownAlbum: String
    val untitledTrack: String
    // Detail screen
    val detailMeta: (String, Int) -> String
    val detailPlaylistSubtitle: String
    val detailAlbumsSubtitle: (Int) -> String
    val detailEmptyCollection: String
    // Now Playing
    val nowPlayingLabel: String
    val noActiveTrack: String
    val chooseTrackPrompt: String
    val cdCollapsePlayer: String
    val cdQueue: String
    val cdFavorite: String
    val cdShuffle: String
    val cdPrevious: String
    val cdNext: String
    val cdPlay: String
    val cdPause: String
    val cdRepeat: String
    val cdVolume: String
    val cdSleepTimer: String
    val cdLyrics: String
    val cdVinyl: String
    val cdAlbumArt: String
    val cdDragHandle: String
    val cdRemoveFromQueue: String
    // Queue
    val queueTitle: String
    val queueSubtitle: (Int) -> String
    val queueClear: String
    val queueEmptyTitle: String
    val queueEmptySubtitle: String
    // Dialogs & Sheets
    val newPlaylistTitle: String
    val playlistNameHint: String
    val renamePlaylistTitle: String
    val newNameHint: String
    val deletePlaylistTitle: String
    val deletePlaylistConfirm: (String) -> String
    val infoTitle: String
    val infoName: String
    val infoArtist: String
    val infoAlbum: String
    val infoDuration: String
    val infoFile: String
    val infoFormat: String
    val infoSize: String
    val infoBitrate: String
    val infoSampleRate: String
    val infoFolder: String
    val kbpsUnit: String
    val hzUnit: String
    val khzUnit: String
    val mbUnit: String
    val gbUnit: String
    val dbUnit: String
    val sleepTimerTitle: String
    val sleepRemaining: (String) -> String
    val minUnit: (Int) -> String
    val sleepDisable: String
    val lyricsUnavailableTitle: String
    val lyricsUnavailableBody: String
    val equalizerTitle: String
    val equalizerUnavailable: String
    // Settings
    val settingsTitle: String
    val sectionLibrary: String
    val folderStatusOk: String
    val folderStatusLost: String
    val folderStatusNone: String
    val folderNotSelected: String
    val folderPickHint: String
    val tracksInLibrary: (Int) -> String
    val actionChange: String
    val actionUpdate: String
    val sectionAppearance: String
    val themeAndIconTitle: String
    val themeAndIconDesc: String
    val themeStudioTitle: String
    val themeStudioDesc: String
    val uiAnimationsTitle: String
    val uiAnimationsDesc: String
    val launchAnimTitle: String
    val launchAnimDesc: String
    val artworkGlowTitle: String
    val artworkGlowDesc: String
    val sectionPlayback: String
    val gaplessTitle: String
    val gaplessDesc: String
    val crossfadeTitle: String
    val off: String
    val secondsShort: (Int) -> String
    val repeatDefaultTitle: String
    val repeatOff: String
    val repeatAll: String
    val repeatOne: String
    val shuffleTitle: String
    val shuffleDesc: String
    val audioFocusTitle: String
    val audioFocusDesc: String
    val sleepActive: (String) -> String
    val sectionAudio: String
    val equalizerDesc: String
    val audioOutputTitle: String
    val loudnessTitle: String
    val loudnessDesc: String
    val sectionGeneral: String
    val languageTitle: String
    val languageSystemOption: String
    val languageDialogTitle: String
    val clearCacheTitle: String
    val cacheUsed: (String) -> String
    val resetSettingsTitle: String
    val resetSettingsDesc: String
    val resetConfirmTitle: String
    val resetConfirmBody: String
    val aboutTitle: String
    val aboutSubtitle: String
    val aboutBody: String
    val creatorTelegramTitle: String
    val creatorTelegramSubtitle: String
    val creatorTelegramError: String
    // Theme Studio
    val studioPreview: String
    val studioSampleTrack: String
    val studioDefaultName: String
    val studioNameHint: String
    val studioGradientToggle: String
    val studioSavedThemes: String
    val studioSaveTitle: String
    val studioRenameTitle: String
    val studioTargetAccent: String
    val studioTargetSecondary: String
    val studioTargetBackground: String
    val studioTargetSurface: String
    val studioTargetGradient: String
    val studioRestoreDefault: String
    // Preset names
    val presetEmerald: String
    val presetOrange: String
    val presetPurple: String
    val presetBlue: String
    val presetCrimson: String
    val presetWhite: String
    val presetAmoled: String
    // Widget & audio outputs & toasts
    val widgetIdleSubtitle: String
    val outputDeviceGeneric: String
    val outputSpeaker: String
    val outputWired: String
    val outputUsb: String
    val outputBtGeneric: String
    val toastFoundTracks: (Int) -> String
    val toastFolderReadError: String
    val toastScanError: String
    val toastFolderLost: String
    val toastRefreshError: String
    val toastWillPlayNext: String
    val toastAddedToQueue: String
    val toastSleepOff: String
    val toastSleepSet: (Int) -> String
    val toastPlaylistCreated: (String) -> String
    val toastPlaylistRenamed: String
    val toastPlaylistDeleted: String
    val toastAddedToPlaylist: (String) -> String
    val toastThemeSaved: (String) -> String
    val toastThemeRenamed: String
    val toastThemeDeleted: String
    val toastThemeRestored: String
    val toastCacheCleared: String
    val toastSettingsReset: String
    val toastPlaybackError: String
    val contextLibrary: String
    val contextAllSongs: String
    val contextShuffled: String
    val contextFavorites: String
    val contextRecent: String
    val contextAdded: String
    val contextPlaylist: String
}

fun presetThemeName(id: String, fallback: String, s: VerdantStrings): String = when (id) {
    "emerald_black" -> s.presetEmerald
    "orange_black" -> s.presetOrange
    "purple_black" -> s.presetPurple
    "blue_black" -> s.presetBlue
    "crimson_black" -> s.presetCrimson
    "white_black" -> s.presetWhite
    "amoled_emerald" -> s.presetAmoled
    else -> fallback
}

fun stringsFor(language: AppLanguage): VerdantStrings = when (resolveAppLanguage(language)) {
    AppLanguage.RUSSIAN -> RussianStrings
    AppLanguage.SPANISH -> SpanishStrings
    AppLanguage.JAPANESE -> JapaneseStrings
    else -> EnglishStrings
}

val LocalVerdantStrings = staticCompositionLocalOf<VerdantStrings> { EnglishStrings }

val VerdantStringsCurrent: VerdantStrings
    @Composable
    @ReadOnlyComposable
    get() = LocalVerdantStrings.current
