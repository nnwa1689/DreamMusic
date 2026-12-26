package tw.teddream.dreammusic

import android.content.Context
import android.graphics.Bitmap
import android.view.KeyEvent
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BgDark = Color(0xFF0C0C0E)
private val ApplePink = Color(0xFFFA243C)
private val FocusPillWhite = Color(0xF0F5F5F7)
private val FocusInkDark = Color(0xFF141416)
private val FrostedPanelDark = Color(0x6616161C)
private val FrostedItemDark = Color(0x521A1A22)
private val FrostedModalDark = Color(0xEB101014)
private val TextPrimary = Color(0xFFFFFFFF)
private val TextSecondary = Color(0xFFB4B4C0)

private val LocalHazeState = compositionLocalOf<HazeState?> { null }

private val GenSenRoundedFont = FontFamily(
    Font(R.font.gensen_regular, FontWeight.Light),
    Font(R.font.gensen_regular, FontWeight.Normal),
    Font(R.font.gensen_regular, FontWeight.Medium),
    Font(R.font.gensen_medium, FontWeight.SemiBold),
    Font(R.font.gensen_bold, FontWeight.Bold)
)

/**
 * Real GPU frosted-glass backdrop blur (Haze) for EVERY UI component, using 0.25x
 * downscaled input (1/16th pixels = 16x less GPU work) so buttons, cards, sidebar,
 * mini-player, active lyrics, and modals all blur smoothly on Android TV GPUs.
 * Keeps the Modifier chain 100% stable across focus/color changes.
 */
@Composable
private fun Modifier.frostedGlass(
    shape: Shape,
    color: Color,
    realBlur: Boolean = true
): Modifier {
    val hazeState = if (realBlur) LocalHazeState.current else null
    if (hazeState == null) {
        return this
            .clip(shape)
            .background(color)
    }
    val shouldBlur = color != Color.Transparent && color != FocusPillWhite
    return this
        .clip(shape)
        .hazeEffect(state = hazeState) {
            blurEnabled = shouldBlur
            inputScale = HazeInputScale.Fixed(0.25f)
            blurRadius = 12.dp
            noiseFactor = 0f
            backgroundColor = when (color) {
                Color.Transparent -> Color.Transparent
                FocusPillWhite -> FocusPillWhite
                else -> Color(0xFF121216)
            }
            tints = if (shouldBlur) listOf(HazeTint(color)) else emptyList()
            fallbackTint = HazeTint(color)
        }
}

private data class NavSnapshot(
    val tab: TvTab,
    val collection: MediaCardItem? = null,
    val artist: ArtistItem? = null,
    val showAllAlbumsGrid: Boolean = false,
    val showAboutScreen: Boolean = false
)

enum class PlaylistSortMode(@StringRes val labelRes: Int) {
    DEFAULT(R.string.sort_default),
    RECENTLY_UPDATED(R.string.sort_recently_updated),
    RECENTLY_ADDED(R.string.sort_recently_added),
    NAME_ASC(R.string.sort_name_asc),
    NAME_DESC(R.string.sort_name_desc)
}

enum class TrackSortMode(@StringRes val labelRes: Int) {
    DEFAULT(R.string.track_sort_default),
    REVERSE(R.string.track_sort_reverse),
    TITLE_ASC(R.string.track_sort_title_asc),
    ARTIST_ASC(R.string.track_sort_artist_asc),
    FAVORITES_FIRST(R.string.track_sort_favorites)
}

enum class SidebarMode(
    @param:StringRes val labelRes: Int,
    @param:StringRes val descRes: Int
) {
    ALWAYS_EXPANDED(R.string.sidebar_mode_expanded, R.string.sidebar_mode_expanded_desc),
    AUTO_HIDE(R.string.sidebar_mode_auto_hide, R.string.sidebar_mode_auto_hide_desc),
    ALWAYS_COLLAPSED(R.string.sidebar_mode_collapsed, R.string.sidebar_mode_collapsed_desc)
}

enum class TvTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    SEARCH(R.string.tab_search, Icons.Filled.Search),
    HOME(R.string.tab_home, Icons.Filled.Home),
    PLAYLISTS(R.string.tab_playlists, Icons.AutoMirrored.Filled.QueueMusic),
    LIBRARY(R.string.tab_library, Icons.Filled.LibraryMusic),
    NOW_PLAYING(R.string.tab_now_playing, Icons.Filled.MusicNote),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings)
}

@Composable
fun NativeTvApp(
    playbackStateFlow: StateFlow<PlaybackUiState>,
    playbackTimeSecFlow: StateFlow<Double>,
    repeatModeFlow: StateFlow<Int>,
    shuffleEnabledFlow: StateFlow<Boolean>,
    autoplayEnabledFlow: StateFlow<Boolean>,
    authCredentialsFlow: StateFlow<AuthCredentials>,
    apiClient: AppleMusicApiClient,
    onRegisterFullscreenKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onRequestLiveAudioCapture: () -> Unit = {},
    onStopLiveAudioCapture: () -> Unit = {},
    onPlayItem: (type: String, id: String, startIndex: Int) -> Unit,
    onPlaySongs: (ids: List<String>, startIndex: Int, fallbackType: String, fallbackCollectionId: String, fallbackLibId: String) -> Unit,
    onRegisterClearPending: (() -> Unit) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Double) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onSetShuffle: (Boolean) -> Unit,
    onToggleAutoplay: () -> Unit,
    onRefreshCredentials: () -> Unit,
    onSwitchToWebView: () -> Unit,
    currentLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
    onLogout: () -> Unit,
    onExitApp: () -> Unit,
    onRegisterBackHandler: ((() -> Boolean)?) -> Unit
) {
    val playback by playbackStateFlow.collectAsState()
    val repeatMode by repeatModeFlow.collectAsState()
    val shuffleEnabled by shuffleEnabledFlow.collectAsState()
    val autoplayEnabled by autoplayEnabledFlow.collectAsState()
    val creds by authCredentialsFlow.collectAsState()
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(TvTab.HOME) }
    var selectedArtist by remember { mutableStateOf<ArtistItem?>(null) }
    var selectedCollection by remember { mutableStateOf<MediaCardItem?>(null) }
    var showAllAlbumsGrid by remember { mutableStateOf(false) }
    var sidebarCollapsed by remember { mutableStateOf(false) }
    var isSidebarFocused by remember { mutableStateOf(false) }
    val sidebarFocusRequester = remember { FocusRequester() }
    val contentAreaFocusRequester = remember { FocusRequester() }
    val playlistSortBtnFocusRequester = remember { FocusRequester() }
    val trackSortBtnFocusRequester = remember { FocusRequester() }
    val languageRowFocusRequester = remember { FocusRequester() }
    val sidebarModeRowFocusRequester = remember { FocusRequester() }
    val nowPlayingPlayFocusRequester = remember { FocusRequester() }
    val nowPlayingLyricsFocusRequester = remember { FocusRequester() }
    val nowPlayingVizFocusRequester = remember { FocusRequester() }
    val nowPlayingFsFocusRequester = remember { FocusRequester() }
    val nowPlayingAddPlFocusRequester = remember { FocusRequester() }
    val nowPlayingMetaFocusRequester = remember { FocusRequester() }
    var nowPlayingReturnTarget by remember { mutableStateOf<NavSnapshot?>(null) }
    var contentFocusRestoreTick by remember { mutableStateOf(0) }
    var showTrackInfoNavOverlay by remember { mutableStateOf(false) }

    var isLoadingData by remember { mutableStateOf(false) }
    var isResyncing by remember { mutableStateOf(false) }
    var lastSyncedTime by remember { mutableStateOf<String?>(null) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var qrPopupTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var recentlyPlayed by remember { mutableStateOf<List<MediaCardItem>>(emptyList()) }
    var playlists by remember { mutableStateOf<List<MediaCardItem>>(emptyList()) }
    var libraryArtists by remember { mutableStateOf<List<ArtistItem>>(emptyList()) }
    var libraryAlbums by remember { mutableStateOf<List<MediaCardItem>>(emptyList()) }
    var librarySongs by remember { mutableStateOf<List<TrackItem>>(emptyList()) }

    var artistDetail by remember { mutableStateOf(ArtistDetail()) }
    var isLoadingArtist by remember { mutableStateOf(false) }

    var collectionTracks by remember { mutableStateOf<List<TrackItem>>(emptyList()) }
    var isLoadingTracks by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(SearchResults()) }
    var isSearching by remember { mutableStateOf(false) }

    var showLyrics by remember { mutableStateOf(false) }
    var lyricsTrackKey by remember { mutableStateOf("") }
    var lyricsLines by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var isLoadingLyrics by remember { mutableStateOf(false) }

    var pendingPlayId by remember { mutableStateOf<String?>(null) }
    var pendingPlayLabel by remember { mutableStateOf<String?>(null) }
    var pendingOriginKey by remember { mutableStateOf("") }

    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("dreammusic_tv_prefs", Context.MODE_PRIVATE)
    }
    var playlistSortMode by remember {
        val saved = prefs.getString("playlist_sort_mode", PlaylistSortMode.DEFAULT.name)
        val parsed = PlaylistSortMode.entries.firstOrNull { it.name == saved } ?: PlaylistSortMode.DEFAULT
        mutableStateOf(parsed)
    }
    var pinnedPlaylistIds by remember {
        mutableStateOf(prefs.getStringSet("pinned_playlist_ids", emptySet())?.toSet().orEmpty())
    }
    var showPlaylistSortOverlay by remember { mutableStateOf(false) }
    var showTrackSortOverlay by remember { mutableStateOf(false) }
    var trackSortMode by remember { mutableStateOf(TrackSortMode.DEFAULT) }
    var sidebarMode by remember {
        val saved = prefs.getString("sidebar_mode", SidebarMode.ALWAYS_EXPANDED.name)
        val parsed = SidebarMode.entries.firstOrNull { it.name == saved } ?: SidebarMode.ALWAYS_EXPANDED
        mutableStateOf(parsed)
    }
    var showSidebarModePicker by remember { mutableStateOf(false) }

    fun updateSidebarMode(mode: SidebarMode) {
        sidebarMode = mode
        prefs.edit().putString("sidebar_mode", mode.name).apply()
        sidebarCollapsed = when (mode) {
            SidebarMode.ALWAYS_EXPANDED -> false
            SidebarMode.ALWAYS_COLLAPSED -> true
            SidebarMode.AUTO_HIDE -> !isSidebarFocused
        }
    }

    val effectiveSidebarCollapsed = when (sidebarMode) {
        SidebarMode.AUTO_HIDE -> !isSidebarFocused
        SidebarMode.ALWAYS_COLLAPSED -> true
        SidebarMode.ALWAYS_EXPANDED -> sidebarCollapsed
    }

    var visualizerStyle by remember {
        val saved = prefs.getString("visualizer_style", VisualizerStyle.OFF.name)
        val parsed = VisualizerStyle.entries.firstOrNull { it.name == saved } ?: VisualizerStyle.OFF
        mutableStateOf(parsed)
    }
    var showVisualizerPicker by remember { mutableStateOf(false) }
    var fullscreenVisualizer by remember { mutableStateOf(false) }
    var showAudioCaptureExplain by remember { mutableStateOf(false) }
    var audioCaptureDeclined by remember { mutableStateOf(false) }

    fun updateVisualizerStyle(style: VisualizerStyle) {
        visualizerStyle = style
        prefs.edit().putString("visualizer_style", style.name).apply()
        if (style == VisualizerStyle.OFF) {
            fullscreenVisualizer = false
            showAudioCaptureExplain = false
            onStopLiveAudioCapture()
        } else {
            audioCaptureDeclined = false
        }
    }

    LaunchedEffect(fullscreenVisualizer, visualizerStyle, showAudioCaptureExplain) {
        if (fullscreenVisualizer && visualizerStyle != VisualizerStyle.OFF && !showAudioCaptureExplain) {
            onRegisterFullscreenKeyHandler { event ->
                if (event.action == KeyEvent.ACTION_DOWN) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            updateVisualizerStyle(visualizerStyle.nextActive())
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            updateVisualizerStyle(visualizerStyle.prevActive())
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            onPrevious()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            onNext()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            onTogglePlayPause()
                            true
                        }
                        else -> false
                    }
                } else {
                    event.keyCode in setOf(
                        KeyEvent.KEYCODE_DPAD_LEFT,
                        KeyEvent.KEYCODE_DPAD_RIGHT,
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER
                    )
                }
            }
        } else {
            onRegisterFullscreenKeyHandler(null)
        }
    }

    fun loadTrackSortModeFor(collectionId: String): TrackSortMode {
        val saved = prefs.getString("track_sort_$collectionId", TrackSortMode.DEFAULT.name)
        return TrackSortMode.entries.firstOrNull { it.name == saved } ?: TrackSortMode.DEFAULT
    }

    fun updateTrackSortMode(collectionId: String, mode: TrackSortMode) {
        trackSortMode = mode
        if (collectionId.isNotBlank()) {
            prefs.edit().putString("track_sort_$collectionId", mode.name).apply()
        }
    }

    val sortedPlaylists = remember(playlists, playlistSortMode, pinnedPlaylistIds) {
        val baseSorted = when (playlistSortMode) {
            PlaylistSortMode.DEFAULT -> playlists
            PlaylistSortMode.RECENTLY_UPDATED -> playlists.sortedByDescending {
                it.lastModifiedDate.ifBlank { it.dateAdded }
            }
            PlaylistSortMode.RECENTLY_ADDED -> playlists.sortedByDescending {
                it.dateAdded.ifBlank { it.lastModifiedDate }
            }
            PlaylistSortMode.NAME_ASC -> playlists.sortedBy { it.title.lowercase(Locale.getDefault()) }
            PlaylistSortMode.NAME_DESC -> playlists.sortedByDescending { it.title.lowercase(Locale.getDefault()) }
        }
        val pinned = baseSorted.filter { pinnedPlaylistIds.contains(it.id) }
        val unpinned = baseSorted.filterNot { pinnedPlaylistIds.contains(it.id) }
        pinned + unpinned
    }

    fun updatePlaylistSortMode(mode: PlaylistSortMode) {
        playlistSortMode = mode
        prefs.edit().putString("playlist_sort_mode", mode.name).apply()
    }

    fun togglePinPlaylist(playlistId: String) {
        if (playlistId.isBlank()) return
        val wasPinned = pinnedPlaylistIds.contains(playlistId)
        val updated = if (wasPinned) pinnedPlaylistIds - playlistId else pinnedPlaylistIds + playlistId
        pinnedPlaylistIds = updated
        prefs.edit().putStringSet("pinned_playlist_ids", updated).apply()
        Toast.makeText(
            context,
            context.getString(if (wasPinned) R.string.toast_playlist_unpinned else R.string.toast_playlist_pinned),
            Toast.LENGTH_SHORT
        ).show()
    }

    var favoriteSongIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var playlistPickerTrack by remember { mutableStateOf<TrackItem?>(null) }
    var isAddingToPlaylist by remember { mutableStateOf(false) }

    val editablePlaylists = remember(sortedPlaylists) {
        val editable = sortedPlaylists.filter { it.canEdit }
        editable.ifEmpty { sortedPlaylists.filter { it.id.startsWith("p.") } }
    }

    LaunchedEffect(playback.songId, playback.title, playback.artist, creds.isAuthorized) {
        val songId = playback.songId
        if (creds.isAuthorized && (songId.isNotBlank() || playback.title.isNotBlank())) {
            val isFav = apiClient.getSongFavoriteStatus(songId, playback.title, playback.artist, creds)
            if (songId.isNotBlank()) {
                favoriteSongIds = if (isFav) favoriteSongIds + songId else favoriteSongIds - songId
            }
        }
    }

    LaunchedEffect(collectionTracks, creds.isAuthorized) {
        if (creds.isAuthorized && collectionTracks.isNotEmpty()) {
            val favs = apiClient.getSongsFavoriteStatuses(collectionTracks, creds)
            if (favs.isNotEmpty()) favoriteSongIds = favoriteSongIds + favs
        }
    }

    LaunchedEffect(librarySongs, creds.isAuthorized) {
        if (creds.isAuthorized && librarySongs.isNotEmpty()) {
            val favs = apiClient.getSongsFavoriteStatuses(librarySongs, creds)
            if (favs.isNotEmpty()) favoriteSongIds = favoriteSongIds + favs
        }
    }

    LaunchedEffect(artistDetail.topSongs, creds.isAuthorized) {
        if (creds.isAuthorized && artistDetail.topSongs.isNotEmpty()) {
            val favs = apiClient.getSongsFavoriteStatuses(artistDetail.topSongs, creds)
            if (favs.isNotEmpty()) favoriteSongIds = favoriteSongIds + favs
        }
    }

    LaunchedEffect(searchResults.songs, creds.isAuthorized) {
        if (creds.isAuthorized && searchResults.songs.isNotEmpty()) {
            val favs = apiClient.getSongsFavoriteStatuses(searchResults.songs, creds)
            if (favs.isNotEmpty()) favoriteSongIds = favoriteSongIds + favs
        }
    }

    fun toggleFavoriteSong(songId: String, altId: String = "") {
        if (songId.isBlank() || !creds.isAuthorized) return
        val idsToUpdate = listOf(songId, altId).filter { it.isNotBlank() }.toSet()
        val wasFav = idsToUpdate.any { favoriteSongIds.contains(it) }
        val targetFav = !wasFav
        favoriteSongIds = if (targetFav) favoriteSongIds + idsToUpdate else favoriteSongIds - idsToUpdate
        scope.launch {
            var ok = apiClient.setSongFavorite(songId, targetFav, creds)
            if (!ok && altId.isNotBlank() && altId != songId) {
                ok = apiClient.setSongFavorite(altId, targetFav, creds)
            }
            if (ok) {
                Toast.makeText(
                    context,
                    context.getString(if (targetFav) R.string.toast_favorited else R.string.toast_unfavorited),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                favoriteSongIds = if (wasFav) favoriteSongIds + idsToUpdate else favoriteSongIds - idsToUpdate
                Toast.makeText(context, context.getString(R.string.toast_favorite_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openPlaylistPicker(track: TrackItem) {
        if (!creds.isAuthorized) return
        playlistPickerTrack = track
    }

    fun addTrackToSelectedPlaylist(playlist: MediaCardItem) {
        val track = playlistPickerTrack ?: return
        if (isAddingToPlaylist) return
        isAddingToPlaylist = true
        scope.launch {
            val primaryId = track.playId.ifBlank { track.id }
            var ok = apiClient.addTrackToPlaylist(playlist.id, primaryId, creds)
            if (!ok && track.id.isNotBlank() && track.id != primaryId) {
                ok = apiClient.addTrackToPlaylist(playlist.id, track.id, creds)
            }
            isAddingToPlaylist = false
            playlistPickerTrack = null
            Toast.makeText(
                context,
                if (ok) {
                    context.getString(R.string.toast_added_to_playlist, playlist.title)
                } else {
                    context.getString(R.string.toast_add_to_playlist_failed)
                },
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun triggerPlayItem(type: String, id: String, startIndex: Int, label: String) {
        pendingPlayId = id
        pendingPlayLabel = label
        pendingOriginKey = "${playback.songId}|${playback.title}|${playback.isPlaying}"
        onPlayItem(type, id, startIndex)
    }

    fun triggerPlaySongs(
        ids: List<String>,
        startIndex: Int,
        label: String,
        fallbackType: String = "",
        fallbackCollectionId: String = "",
        fallbackLibId: String = ""
    ) {
        pendingPlayId = ids.getOrNull(startIndex) ?: fallbackLibId
        pendingPlayLabel = label
        pendingOriginKey = "${playback.songId}|${playback.title}|${playback.isPlaying}"
        onPlaySongs(ids, startIndex, fallbackType, fallbackCollectionId, fallbackLibId)
    }

    LaunchedEffect(Unit) {
        onRegisterClearPending {
            pendingPlayId = null
            pendingPlayLabel = null
        }
    }

    LaunchedEffect(pendingPlayLabel, playback.songId, playback.title, playback.isPlaying) {
        if (pendingPlayLabel != null) {
            val currentKey = "${playback.songId}|${playback.title}|${playback.isPlaying}"
            if (playback.isPlaying && currentKey != pendingOriginKey) {
                pendingPlayId = null
                pendingPlayLabel = null
            }
        }
    }

    LaunchedEffect(pendingPlayLabel) {
        if (pendingPlayLabel != null) {
            delay(15000L)
            pendingPlayId = null
            pendingPlayLabel = null
        }
    }

    LaunchedEffect(showLyrics, visualizerStyle, playback.songId, playback.title, playback.artist, creds.isAuthorized) {
        val trackKey = "${playback.songId}|${playback.title}|${playback.artist}"
        val hasTrackInfo = playback.songId.isNotBlank() || playback.title.isNotBlank()
        val needLyrics = showLyrics || visualizerStyle != VisualizerStyle.OFF
        if (needLyrics && creds.isAuthorized && hasTrackInfo && trackKey != lyricsTrackKey) {
            lyricsTrackKey = trackKey
            lyricsLines = emptyList()
            isLoadingLyrics = true
            lyricsLines = apiClient.getSongLyrics(
                songId = playback.songId,
                title = playback.title,
                artist = playback.artist,
                creds = creds
            )
            isLoadingLyrics = false
        }
    }

    fun loadAllUserData(showFeedback: Boolean = false) {
        if (!creds.isAuthorized) return
        scope.launch {
            isLoadingData = true
            if (showFeedback) isResyncing = true
            val recentDef = async { apiClient.getRecentlyPlayed(creds) }
            val playlistsDef = async { apiClient.getLibraryPlaylists(creds) }
            val artistsDef = async { apiClient.getLibraryArtists(creds) }
            val albumsDef = async { apiClient.getLibraryAlbums(creds) }
            val songsDef = async { apiClient.getLibrarySongs(creds) }

            val newRecent = recentDef.await()
            val newPlaylists = playlistsDef.await()
            val newArtists = artistsDef.await()
            val newAlbums = albumsDef.await()
            val newSongs = songsDef.await()

            recentlyPlayed = newRecent
            playlists = newPlaylists
            libraryArtists = newArtists
            libraryAlbums = newAlbums
            librarySongs = newSongs
            lastSyncedTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            isLoadingData = false
            if (showFeedback) {
                isResyncing = false
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_resync_done, newPlaylists.size, newAlbums.size),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun openArtist(artist: ArtistItem) {
        selectedCollection = null
        selectedArtist = artist
        artistDetail = ArtistDetail()
        scope.launch {
            isLoadingArtist = true
            artistDetail = apiClient.getArtistDetail(artist, creds)
            isLoadingArtist = false
        }
    }

    fun openArtistByName(artistName: String) {
        val trimmed = artistName.trim()
        if (trimmed.isBlank()) return
        val cached = libraryArtists.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (cached != null) {
            openArtist(cached)
            return
        }
        selectedCollection = null
        selectedArtist = ArtistItem(id = "", catalogId = "", name = trimmed, artworkUrl = "")
        artistDetail = ArtistDetail()
        scope.launch {
            isLoadingArtist = true
            val resolved = apiClient.findArtistByName(trimmed, creds)
            if (resolved != null) {
                selectedArtist = resolved
                artistDetail = apiClient.getArtistDetail(resolved, creds)
            }
            isLoadingArtist = false
        }
    }

    fun openNowPlaying(openLyrics: Boolean = false) {
        val alreadyFullNowPlaying = currentTab == TvTab.NOW_PLAYING &&
            selectedCollection == null &&
            selectedArtist == null &&
            !showAllAlbumsGrid &&
            !showAboutScreen
        if (!alreadyFullNowPlaying) {
            nowPlayingReturnTarget = NavSnapshot(
                tab = currentTab,
                collection = selectedCollection,
                artist = selectedArtist,
                showAllAlbumsGrid = showAllAlbumsGrid,
                showAboutScreen = showAboutScreen
            )
        }
        selectedCollection = null
        selectedArtist = null
        showAllAlbumsGrid = false
        showAboutScreen = false
        if (openLyrics) showLyrics = true
        currentTab = TvTab.NOW_PLAYING
    }

    fun openCollection(item: MediaCardItem) {
        if (item.type == "station" || item.type == "song") {
            triggerPlayItem(item.type, item.id, 0, item.title)
            openNowPlaying(openLyrics = false)
            return
        }
        selectedCollection = item
        trackSortMode = if (item.type == "playlist") loadTrackSortModeFor(item.id) else TrackSortMode.DEFAULT
        collectionTracks = emptyList()
        scope.launch {
            isLoadingTracks = true
            collectionTracks = apiClient.getCollectionTracks(item, creds)
            isLoadingTracks = false
        }
    }

    fun openAlbumByName(albumName: String, artistName: String) {
        val trimmedAlbum = albumName.trim()
        if (trimmedAlbum.isBlank()) return
        val cached = libraryAlbums.firstOrNull {
            it.title.equals(trimmedAlbum, ignoreCase = true) &&
                (artistName.isBlank() || it.subtitle.contains(artistName.trim(), ignoreCase = true))
        } ?: libraryAlbums.firstOrNull { it.title.equals(trimmedAlbum, ignoreCase = true) }
        if (cached != null) {
            openCollection(cached)
            return
        }
        scope.launch {
            isLoadingTracks = true
            val resolved = apiClient.findAlbumByName(trimmedAlbum, artistName, creds)
            if (resolved != null) {
                openCollection(resolved)
            } else {
                isLoadingTracks = false
                Toast.makeText(context, context.getString(R.string.toast_album_not_found), Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(creds.isAuthorized, creds.musicUserToken) {
        if (creds.isAuthorized) {
            loadAllUserData()
        } else {
            recentlyPlayed = emptyList()
            playlists = emptyList()
            libraryArtists = emptyList()
            libraryAlbums = emptyList()
            librarySongs = emptyList()
            selectedArtist = null
            selectedCollection = null
            showAllAlbumsGrid = false
            artistDetail = ArtistDetail()
            collectionTracks = emptyList()
            searchResults = SearchResults()
            lyricsLines = emptyList()
            lyricsTrackKey = ""
            showLyrics = false
            pendingPlayId = null
            pendingPlayLabel = null
            favoriteSongIds = emptySet()
            playlistPickerTrack = null
            nowPlayingReturnTarget = null
        }
    }

    LaunchedEffect(contentFocusRestoreTick) {
        if (contentFocusRestoreTick > 0) {
            delay(50L)
            try {
                contentAreaFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(showSidebarModePicker, showTrackInfoNavOverlay, showAudioCaptureExplain, fullscreenVisualizer, showVisualizerPicker, qrPopupTarget, showTrackSortOverlay, showPlaylistSortOverlay, showLanguagePicker, playlistPickerTrack, showAboutScreen, selectedCollection, selectedArtist, showAllAlbumsGrid, currentTab, showLyrics, isSidebarFocused, nowPlayingReturnTarget) {
        onRegisterBackHandler {
            when {
                showSidebarModePicker -> {
                    showSidebarModePicker = false
                    true
                }
                showTrackInfoNavOverlay -> {
                    showTrackInfoNavOverlay = false
                    true
                }
                showAudioCaptureExplain -> {
                    showAudioCaptureExplain = false
                    audioCaptureDeclined = true
                    true
                }
                fullscreenVisualizer -> {
                    fullscreenVisualizer = false
                    true
                }
                showVisualizerPicker -> {
                    showVisualizerPicker = false
                    true
                }
                qrPopupTarget != null -> {
                    qrPopupTarget = null
                    contentFocusRestoreTick++
                    true
                }
                showTrackSortOverlay -> {
                    showTrackSortOverlay = false
                    true
                }
                showPlaylistSortOverlay -> {
                    showPlaylistSortOverlay = false
                    true
                }
                showLanguagePicker -> {
                    showLanguagePicker = false
                    true
                }
                playlistPickerTrack != null -> {
                    playlistPickerTrack = null
                    true
                }
                showAboutScreen -> {
                    showAboutScreen = false
                    contentFocusRestoreTick++
                    true
                }
                selectedCollection != null -> {
                    selectedCollection = null
                    contentFocusRestoreTick++
                    true
                }
                selectedArtist != null -> {
                    selectedArtist = null
                    contentFocusRestoreTick++
                    true
                }
                showAllAlbumsGrid -> {
                    showAllAlbumsGrid = false
                    contentFocusRestoreTick++
                    true
                }
                currentTab == TvTab.NOW_PLAYING && showLyrics -> {
                    showLyrics = false
                    true
                }
                currentTab == TvTab.NOW_PLAYING -> {
                    val target = nowPlayingReturnTarget
                    if (target != null) {
                        nowPlayingReturnTarget = null
                        currentTab = target.tab
                        selectedCollection = target.collection
                        selectedArtist = target.artist
                        showAllAlbumsGrid = target.showAllAlbumsGrid
                        showAboutScreen = target.showAboutScreen
                        if (target.collection == null && target.artist == null && !target.showAllAlbumsGrid && !target.showAboutScreen) {
                            contentFocusRestoreTick++
                        }
                    } else {
                        currentTab = TvTab.HOME
                        contentFocusRestoreTick++
                    }
                    true
                }
                currentTab != TvTab.HOME -> {
                    currentTab = TvTab.HOME
                    contentFocusRestoreTick++
                    true
                }
                !isSidebarFocused -> {
                    try { sidebarFocusRequester.requestFocus() } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }
    }

    val isNowPlayingFull = currentTab == TvTab.NOW_PLAYING && selectedCollection == null && selectedArtist == null && !showAllAlbumsGrid && !showAboutScreen
    val isVisualizerVisible = visualizerStyle != VisualizerStyle.OFF && (isNowPlayingFull || fullscreenVisualizer)

    // Automatically stop MediaProjection audio capture the instant the user exits the visualizer,
    // and show our explanation modal before launching the native system prompt when entering it.
    LaunchedEffect(isVisualizerVisible, playback.isPlaying, audioCaptureDeclined) {
        if (!isVisualizerVisible) {
            showAudioCaptureExplain = false
            if (AudioVisualizerEngine.isSessionRunning) {
                onStopLiveAudioCapture()
            }
        } else if (
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
            playback.isPlaying &&
            !AudioVisualizerEngine.isSessionRunning &&
            !audioCaptureDeclined &&
            !showAudioCaptureExplain
        ) {
            showAudioCaptureExplain = true
        }
    }

    var prevShowCaptureExplain by remember { mutableStateOf(false) }
    LaunchedEffect(showAudioCaptureExplain) {
        if (prevShowCaptureExplain && !showAudioCaptureExplain && isNowPlayingFull && !fullscreenVisualizer) {
            delay(50L)
            try { nowPlayingPlayFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowCaptureExplain = showAudioCaptureExplain
    }

    var prevShowTrackInfoNav by remember { mutableStateOf(false) }
    LaunchedEffect(showTrackInfoNavOverlay) {
        if (prevShowTrackInfoNav && !showTrackInfoNavOverlay && isNowPlayingFull && !fullscreenVisualizer) {
            delay(50L)
            try { nowPlayingMetaFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowTrackInfoNav = showTrackInfoNavOverlay
    }

    var prevShowVizPicker by remember { mutableStateOf(false) }
    LaunchedEffect(showVisualizerPicker, fullscreenVisualizer, showAudioCaptureExplain) {
        if (prevShowVizPicker && !showVisualizerPicker && !fullscreenVisualizer && !showAudioCaptureExplain && isNowPlayingFull) {
            delay(50L)
            try { nowPlayingVizFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowVizPicker = showVisualizerPicker
    }

    var prevFullscreenViz by remember { mutableStateOf(false) }
    LaunchedEffect(fullscreenVisualizer) {
        if (prevFullscreenViz && !fullscreenVisualizer && isNowPlayingFull) {
            delay(50L)
            try {
                if (visualizerStyle != VisualizerStyle.OFF) {
                    nowPlayingFsFocusRequester.requestFocus()
                } else {
                    nowPlayingPlayFocusRequester.requestFocus()
                }
            } catch (_: Exception) {}
        }
        prevFullscreenViz = fullscreenVisualizer
    }

    var prevShowTrackSort by remember { mutableStateOf(false) }
    LaunchedEffect(showTrackSortOverlay) {
        if (prevShowTrackSort && !showTrackSortOverlay && selectedCollection != null) {
            delay(50L)
            try { trackSortBtnFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowTrackSort = showTrackSortOverlay
    }

    var prevShowPlaylistSort by remember { mutableStateOf(false) }
    LaunchedEffect(showPlaylistSortOverlay) {
        if (prevShowPlaylistSort && !showPlaylistSortOverlay && currentTab == TvTab.PLAYLISTS) {
            delay(50L)
            try { playlistSortBtnFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowPlaylistSort = showPlaylistSortOverlay
    }

    var prevShowLanguagePicker by remember { mutableStateOf(false) }
    LaunchedEffect(showLanguagePicker) {
        if (prevShowLanguagePicker && !showLanguagePicker && currentTab == TvTab.SETTINGS) {
            delay(50L)
            try { languageRowFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowLanguagePicker = showLanguagePicker
    }

    var prevShowSidebarModePicker by remember { mutableStateOf(false) }
    LaunchedEffect(showSidebarModePicker) {
        if (prevShowSidebarModePicker && !showSidebarModePicker && currentTab == TvTab.SETTINGS) {
            delay(50L)
            try { sidebarModeRowFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        prevShowSidebarModePicker = showSidebarModePicker
    }

    var prevPlaylistPickerOpen by remember { mutableStateOf(false) }
    LaunchedEffect(playlistPickerTrack) {
        val isOpen = playlistPickerTrack != null
        if (prevPlaylistPickerOpen && !isOpen) {
            delay(50L)
            try {
                if (isNowPlayingFull) {
                    nowPlayingAddPlFocusRequester.requestFocus()
                } else {
                    contentAreaFocusRequester.requestFocus()
                }
            } catch (_: Exception) {}
        }
        prevPlaylistPickerOpen = isOpen
    }
    val hazeState = remember { HazeState() }

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = GenSenRoundedFont),
        LocalHazeState provides hazeState
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDark)
        ) {
        // Backdrop source layer for real GPU frosted-glass backdrop blur (Haze)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        ) {
        // Full-screen background: WMP Visualizer (when enabled on Now Playing) OR 720p blurred album artwork
        if (isNowPlayingFull && visualizerStyle != VisualizerStyle.OFF && !fullscreenVisualizer) {
            WmpVisualizerCanvas(
                style = visualizerStyle,
                isPlaying = playback.isPlaying,
                playbackTimeSecFlow = playbackTimeSecFlow,
                lyricsLines = lyricsLines,
                modifier = Modifier.fillMaxSize()
            )
            // Soft scrim so metadata, buttons & lyrics remain effortlessly readable
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (showLyrics) Color(0x48000000) else Color(0x2E000000))
            )
        } else if (playback.artworkUrl.isNotBlank()) {
            val backdropUrl = remember(playback.artworkUrl) {
                playback.artworkUrl.replace("600x600", "720x720")
            }
            val blurRadius = when {
                isNowPlayingFull && showLyrics -> 28.dp
                isNowPlayingFull -> 18.dp
                else -> 24.dp
            }
            val scrimColor = when {
                isNowPlayingFull && showLyrics -> Color(0x66000000)
                isNowPlayingFull -> Color(0x56000000)
                else -> Color(0xB80A0A0E)
            }
            AsyncImage(
                model = backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.06f)
                    .blur(blurRadius)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
            )
            // Very subtle light-gray matte veil over the blurred album cover
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isNowPlayingFull) Color(0x1AE5E5EA) else Color(0x0EE5E5EA)
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDark)
            )
        }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Apple TV Collapsible Floating Frosted Sidebar
            Sidebar(
                currentTab = currentTab,
                hasCollectionOpen = selectedCollection != null || selectedArtist != null || showAllAlbumsGrid || showAboutScreen,
                collapsed = effectiveSidebarCollapsed,
                sidebarFocusRequester = sidebarFocusRequester,
                onSidebarFocusChanged = { hasFocus -> isSidebarFocused = hasFocus },
                onToggleCollapse = {
                    if (effectiveSidebarCollapsed) {
                        updateSidebarMode(SidebarMode.ALWAYS_EXPANDED)
                    } else {
                        updateSidebarMode(SidebarMode.ALWAYS_COLLAPSED)
                    }
                },
                onSelectTab = { tab ->
                    if (tab == TvTab.NOW_PLAYING) {
                        openNowPlaying(openLyrics = false)
                    } else {
                        nowPlayingReturnTarget = null
                        selectedCollection = null
                        selectedArtist = null
                        showAllAlbumsGrid = false
                        showAboutScreen = false
                        currentTab = tab
                    }
                }
            )

            // Main Content + Bottom Floating Frosted Mini-Player
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .focusRequester(contentAreaFocusRequester)
                        .focusGroup()
                ) {
                    if (showAboutScreen) {
                        AboutScreen(
                            onBack = {
                                showAboutScreen = false
                                contentFocusRestoreTick++
                            },
                            onShowQrCode = { title, url -> qrPopupTarget = title to url }
                        )
                    } else if (!creds.isAuthorized && currentTab != TvTab.SETTINGS) {
                        AuthRequiredView(
                            hasDevToken = creds.developerToken.isNotBlank(),
                            onOpenWebLogin = onSwitchToWebView,
                            onRetrySync = onRefreshCredentials
                        )
                    } else if (selectedCollection != null) {
                        val activeCol = selectedCollection!!
                        val displayedTracks = remember(collectionTracks, trackSortMode, favoriteSongIds, activeCol.type) {
                            if (activeCol.type != "playlist") {
                                collectionTracks
                            } else {
                                when (trackSortMode) {
                                    TrackSortMode.DEFAULT -> collectionTracks
                                    TrackSortMode.REVERSE -> collectionTracks.reversed()
                                    TrackSortMode.TITLE_ASC -> collectionTracks.sortedBy { it.title.lowercase(Locale.getDefault()) }
                                    TrackSortMode.ARTIST_ASC -> collectionTracks.sortedBy { it.artist.lowercase(Locale.getDefault()) }
                                    TrackSortMode.FAVORITES_FIRST -> {
                                        val favs = collectionTracks.filter {
                                            favoriteSongIds.contains(it.playId) || favoriteSongIds.contains(it.id)
                                        }
                                        val others = collectionTracks.filterNot {
                                            favoriteSongIds.contains(it.playId) || favoriteSongIds.contains(it.id)
                                        }
                                        favs + others
                                    }
                                }
                            }
                        }
                        CollectionDetailScreen(
                            collection = activeCol,
                            tracks = displayedTracks,
                            isLoading = isLoadingTracks,
                            loadingTrackId = pendingPlayId,
                            onBack = {
                                selectedCollection = null
                                contentFocusRestoreTick++
                            },
                            onPlayAll = {
                                if (activeCol.type == "playlist" && trackSortMode != TrackSortMode.DEFAULT && displayedTracks.isNotEmpty()) {
                                    val ids = displayedTracks.map { it.playId }
                                    val first = displayedTracks.first()
                                    triggerPlaySongs(
                                        ids = ids,
                                        startIndex = 0,
                                        label = first.title,
                                        fallbackType = activeCol.type,
                                        fallbackCollectionId = activeCol.id,
                                        fallbackLibId = first.id
                                    )
                                } else {
                                    triggerPlayItem(activeCol.type, activeCol.id, 0, activeCol.title)
                                }
                            },
                            onShufflePlay = if (displayedTracks.isNotEmpty()) {
                                {
                                    onSetShuffle(true)
                                    val shuffled = displayedTracks.shuffled()
                                    val ids = shuffled.map { it.playId }
                                    val first = shuffled.first()
                                    triggerPlaySongs(
                                        ids = ids,
                                        startIndex = 0,
                                        label = first.title,
                                        fallbackLibId = first.id
                                    )
                                }
                            } else null,
                            repeatMode = repeatMode,
                            onCycleRepeat = onCycleRepeat,
                            autoplayEnabled = autoplayEnabled,
                            onToggleAutoplay = onToggleAutoplay,
                            onShowCompleteAlbum = if (activeCol.rawType == "library-albums" || activeCol.id.startsWith("l.")) {
                                {
                                    val libId = activeCol.id
                                    scope.launch {
                                        isLoadingTracks = true
                                        val fullAlbum = apiClient.getCatalogAlbumForLibraryAlbum(libId, creds)
                                        if (fullAlbum != null) {
                                            selectedCollection = fullAlbum
                                            collectionTracks = apiClient.getCollectionTracks(fullAlbum, creds)
                                        }
                                        isLoadingTracks = false
                                    }
                                }
                            } else null,
                            onArtistClick = ::openArtistByName,
                            isPinned = activeCol.type == "playlist" && pinnedPlaylistIds.contains(activeCol.id),
                            onTogglePin = if (activeCol.type == "playlist") {
                                { togglePinPlaylist(activeCol.id) }
                            } else null,
                            trackSortMode = if (activeCol.type == "playlist") trackSortMode else null,
                            sortButtonFocusRequester = trackSortBtnFocusRequester,
                            onOpenTrackSort = if (activeCol.type == "playlist") {
                                { showTrackSortOverlay = true }
                            } else null,
                            favoriteSongIds = favoriteSongIds,
                            onToggleFavorite = { track -> toggleFavoriteSong(track.playId.ifBlank { track.id }, track.id) },
                            onAddToPlaylist = ::openPlaylistPicker,
                            onPlayTrackAt = { idx ->
                                val track = displayedTracks.getOrNull(idx)
                                val trackIds = displayedTracks.map { it.playId }
                                if (trackIds.isNotEmpty()) {
                                    triggerPlaySongs(
                                        ids = trackIds,
                                        startIndex = idx,
                                        label = track?.title ?: activeCol.title,
                                        fallbackType = if (trackSortMode == TrackSortMode.DEFAULT) activeCol.type else "",
                                        fallbackCollectionId = if (trackSortMode == TrackSortMode.DEFAULT) activeCol.id else "",
                                        fallbackLibId = track?.id.orEmpty()
                                    )
                                } else {
                                    triggerPlayItem(activeCol.type, activeCol.id, idx, activeCol.title)
                                }
                            }
                        )
                    } else if (selectedArtist != null) {
                        ArtistDetailScreen(
                            artist = selectedArtist!!,
                            detail = artistDetail,
                            isLoading = isLoadingArtist,
                            loadingTrackId = pendingPlayId,
                            onBack = {
                                selectedArtist = null
                                contentFocusRestoreTick++
                            },
                            onAlbumClick = ::openCollection,
                            favoriteSongIds = favoriteSongIds,
                            onToggleFavorite = { track -> toggleFavoriteSong(track.playId.ifBlank { track.id }, track.id) },
                            onAddToPlaylist = ::openPlaylistPicker,
                            onTopSongClick = { idx ->
                                val ids = artistDetail.topSongs.map { it.playId }
                                val title = artistDetail.topSongs.getOrNull(idx)?.title ?: selectedArtist!!.name
                                if (ids.isNotEmpty()) triggerPlaySongs(ids, idx, title)
                            }
                        )
                    } else if (showAllAlbumsGrid) {
                        AllAlbumsGridScreen(
                            albums = libraryAlbums,
                            isLoading = isLoadingData,
                            onBack = {
                                showAllAlbumsGrid = false
                                contentFocusRestoreTick++
                            },
                            onAlbumClick = ::openCollection
                        )
                    } else {
                        when (currentTab) {
                            TvTab.HOME -> HomeScreen(
                                isLoading = isLoadingData,
                                recentlyPlayed = recentlyPlayed,
                                playlists = sortedPlaylists,
                                pinnedPlaylistIds = pinnedPlaylistIds,
                                albums = libraryAlbums,
                                onItemClick = ::openCollection
                            )
                            TvTab.PLAYLISTS -> PlaylistsGridScreen(
                                playlists = sortedPlaylists,
                                pinnedPlaylistIds = pinnedPlaylistIds,
                                sortMode = playlistSortMode,
                                isLoading = isLoadingData,
                                sortButtonFocusRequester = playlistSortBtnFocusRequester,
                                onOpenSortPicker = { showPlaylistSortOverlay = true },
                                onItemClick = ::openCollection
                            )
                            TvTab.LIBRARY -> {
                                val defaultSongLabel = stringResource(R.string.default_track_label)
                                LibraryScreen(
                                    artists = libraryArtists,
                                    albums = libraryAlbums,
                                    songs = librarySongs,
                                    isLoading = isLoadingData,
                                    loadingTrackId = pendingPlayId,
                                    onArtistClick = ::openArtist,
                                    onArtistNameClick = ::openArtistByName,
                                    onAlbumClick = ::openCollection,
                                    onOpenAllAlbums = { showAllAlbumsGrid = true },
                                    favoriteSongIds = favoriteSongIds,
                                    onToggleFavorite = { track -> toggleFavoriteSong(track.playId.ifBlank { track.id }, track.id) },
                                    onAddToPlaylist = ::openPlaylistPicker,
                                    onSongClick = { idx ->
                                        val ids = librarySongs.map { it.playId }
                                        val track = librarySongs.getOrNull(idx)
                                        triggerPlaySongs(
                                            ids = ids,
                                            startIndex = idx,
                                            label = track?.title ?: defaultSongLabel,
                                            fallbackLibId = track?.id.orEmpty()
                                        )
                                    }
                                )
                            }
                            TvTab.SEARCH -> SearchScreen(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                results = searchResults,
                                isSearching = isSearching,
                                loadingTrackId = pendingPlayId,
                                onExecuteSearch = {
                                    scope.launch {
                                        isSearching = true
                                        searchResults = apiClient.searchCatalog(searchQuery, creds)
                                        isSearching = false
                                    }
                                },
                                onArtistClick = ::openArtist,
                                onArtistNameClick = ::openArtistByName,
                                onSongClick = { song ->
                                    triggerPlayItem("song", song.playId, 0, song.title)
                                },
                                favoriteSongIds = favoriteSongIds,
                                onToggleFavorite = { track -> toggleFavoriteSong(track.playId.ifBlank { track.id }, track.id) },
                                onAddToPlaylist = ::openPlaylistPicker,
                                onCollectionClick = ::openCollection
                            )
                            TvTab.NOW_PLAYING -> NowPlayingScreen(
                                playback = playback,
                                playbackTimeSecFlow = playbackTimeSecFlow,
                                isBuffering = pendingPlayLabel != null,
                                showLyrics = showLyrics,
                                lyricsLines = lyricsLines,
                                isLoadingLyrics = isLoadingLyrics,
                                onToggleLyrics = { showLyrics = !showLyrics },
                                onTogglePlayPause = onTogglePlayPause,
                                onNext = onNext,
                                onPrevious = onPrevious,
                                onSeekTo = onSeekTo,
                                repeatMode = repeatMode,
                                shuffleEnabled = shuffleEnabled,
                                autoplayEnabled = autoplayEnabled,
                                onCycleRepeat = onCycleRepeat,
                                onToggleShuffle = onToggleShuffle,
                                onToggleAutoplay = onToggleAutoplay,
                                visualizerStyle = visualizerStyle,
                                hasModalOpen = showTrackInfoNavOverlay || showAudioCaptureExplain || showVisualizerPicker || playlistPickerTrack != null,
                                onOpenVisualizerPicker = { showVisualizerPicker = true },
                                onEnterFullscreenVisualizer = {
                                    if (visualizerStyle != VisualizerStyle.OFF) {
                                        fullscreenVisualizer = true
                                    }
                                },
                                playPauseFocusRequester = nowPlayingPlayFocusRequester,
                                lyricsBtnFocusRequester = nowPlayingLyricsFocusRequester,
                                visualizerBtnFocusRequester = nowPlayingVizFocusRequester,
                                fullscreenBtnFocusRequester = nowPlayingFsFocusRequester,
                                addToPlaylistFocusRequester = nowPlayingAddPlFocusRequester,
                                metaChipFocusRequester = nowPlayingMetaFocusRequester,
                                onOpenTrackInfoNav = { showTrackInfoNavOverlay = true },
                                onArtistClick = ::openArtistByName,
                                onAlbumClick = { albumName -> openAlbumByName(albumName, playback.artist) },
                                isFavorite = playback.songId.isNotBlank() && favoriteSongIds.contains(playback.songId),
                                onToggleFavorite = {
                                    if (playback.songId.isNotBlank()) toggleFavoriteSong(playback.songId)
                                },
                                onAddToPlaylist = {
                                    if (playback.songId.isNotBlank()) {
                                        openPlaylistPicker(
                                            TrackItem(
                                                id = playback.songId,
                                                playId = playback.songId,
                                                title = playback.title,
                                                artist = playback.artist,
                                                album = playback.album,
                                                artworkUrl = playback.artworkUrl,
                                                durationMs = (playback.durationSec * 1000).toLong()
                                            )
                                        )
                                    }
                                }
                            )
                            TvTab.SETTINGS -> SettingsScreen(
                                isAuthorized = creds.isAuthorized,
                                isResyncing = isResyncing,
                                lastSyncedTime = lastSyncedTime,
                                currentLanguageTag = currentLanguageTag,
                                onResync = {
                                    onRefreshCredentials()
                                    if (creds.isAuthorized) {
                                        loadAllUserData(showFeedback = true)
                                    }
                                },
                                onOpenLanguagePicker = { showLanguagePicker = true },
                                languageRowFocusRequester = languageRowFocusRequester,
                                sidebarMode = sidebarMode,
                                onOpenSidebarModePicker = { showSidebarModePicker = true },
                                sidebarModeRowFocusRequester = sidebarModeRowFocusRequester,
                                onOpenAbout = { showAboutScreen = true },
                                onSwitchToWebView = onSwitchToWebView,
                                onLogout = onLogout,
                                onExitApp = onExitApp
                            )
                        }
                    }

                    // Frosted floating loading pill
                    if (pendingPlayLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(20.dp)
                                .frostedGlass(
                                    shape = RoundedCornerShape(24.dp),
                                    color = FrostedPanelDark
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.loading_track, pendingPlayLabel.orEmpty()),
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Bottom Floating Frosted Mini-Player Bar (shown on every screen except full Now Playing)
                if (!isNowPlayingFull && (playback.title.isNotBlank() || pendingPlayLabel != null)) {
                    MiniPlayerBar(
                        playback = playback,
                        pendingLabel = pendingPlayLabel,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        onOpenLyrics = {
                            openNowPlaying(openLyrics = true)
                        },
                        onOpenNowPlaying = {
                            openNowPlaying(openLyrics = false)
                        }
                    )
                }
            }
        }

        if (playlistPickerTrack != null) {
            PlaylistPickerOverlay(
                track = playlistPickerTrack!!,
                playlists = editablePlaylists,
                isSubmitting = isAddingToPlaylist,
                onSelectPlaylist = ::addTrackToSelectedPlaylist,
                onDismiss = { playlistPickerTrack = null }
            )
        }

        if (showTrackSortOverlay && selectedCollection != null) {
            TrackSortOverlay(
                currentMode = trackSortMode,
                onSelectMode = { mode ->
                    updateTrackSortMode(selectedCollection!!.id, mode)
                    showTrackSortOverlay = false
                },
                onDismiss = { showTrackSortOverlay = false }
            )
        }

        if (showPlaylistSortOverlay) {
            PlaylistSortOverlay(
                currentMode = playlistSortMode,
                onSelectMode = { mode ->
                    updatePlaylistSortMode(mode)
                    showPlaylistSortOverlay = false
                },
                onDismiss = { showPlaylistSortOverlay = false }
            )
        }

        if (showLanguagePicker) {
            LanguagePickerOverlay(
                currentLanguageTag = currentLanguageTag,
                onSelectLanguage = { tag ->
                    showLanguagePicker = false
                    onSelectLanguage(tag)
                },
                onDismiss = { showLanguagePicker = false }
            )
        }

        if (showSidebarModePicker) {
            SidebarModeOverlay(
                currentMode = sidebarMode,
                onSelectMode = { mode ->
                    updateSidebarMode(mode)
                    showSidebarModePicker = false
                },
                onDismiss = { showSidebarModePicker = false }
            )
        }

        if (showVisualizerPicker) {
            VisualizerPickerOverlay(
                currentStyle = visualizerStyle,
                onSelectStyle = { style ->
                    updateVisualizerStyle(style)
                    showVisualizerPicker = false
                },
                onEnterFullscreen = {
                    val activeStyle = if (visualizerStyle == VisualizerStyle.OFF) VisualizerStyle.ALCHEMY else visualizerStyle
                    updateVisualizerStyle(activeStyle)
                    showVisualizerPicker = false
                    fullscreenVisualizer = true
                },
                onDismiss = { showVisualizerPicker = false }
            )
        }

        if (fullscreenVisualizer && visualizerStyle != VisualizerStyle.OFF) {
            FullscreenVisualizerOverlay(
                style = visualizerStyle,
                playback = playback,
                playbackTimeSecFlow = playbackTimeSecFlow,
                lyricsLines = lyricsLines
            )
        }

        if (showTrackInfoNavOverlay) {
            TrackInfoNavOverlay(
                artist = playback.artist,
                album = playback.album,
                onGoToArtist = {
                    showTrackInfoNavOverlay = false
                    openArtistByName(playback.artist)
                },
                onGoToAlbum = {
                    showTrackInfoNavOverlay = false
                    openAlbumByName(playback.album, playback.artist)
                },
                onDismiss = { showTrackInfoNavOverlay = false }
            )
        }

        if (showAudioCaptureExplain) {
            AudioCaptureExplainOverlay(
                onContinue = {
                    showAudioCaptureExplain = false
                    onRequestLiveAudioCapture()
                },
                onSkip = {
                    showAudioCaptureExplain = false
                    audioCaptureDeclined = true
                }
            )
        }

        if (qrPopupTarget != null) {
            val (qrTitle, qrUrl) = qrPopupTarget!!
            QrCodeOverlay(
                title = qrTitle,
                url = qrUrl,
                onDismiss = {
                    qrPopupTarget = null
                    contentFocusRestoreTick++
                }
            )
        }
    }
    }
}

@Composable
private fun Sidebar(
    currentTab: TvTab,
    hasCollectionOpen: Boolean,
    collapsed: Boolean,
    sidebarFocusRequester: FocusRequester,
    onSidebarFocusChanged: (Boolean) -> Unit,
    onToggleCollapse: () -> Unit,
    onSelectTab: (TvTab) -> Unit
) {
    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(30_000L)
        }
    }

    val sidebarWidth by animateDpAsState(
        targetValue = if (collapsed) 78.dp else 214.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebarWidth"
    )

    Column(
        modifier = Modifier
            .width(sidebarWidth)
            .fillMaxHeight()
            .onFocusChanged { onSidebarFocusChanged(it.hasFocus) }
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
            .frostedGlass(
                shape = RoundedCornerShape(24.dp),
                color = FrostedPanelDark,
                realBlur = true
            )
            .padding(horizontal = if (collapsed) 7.dp else 10.dp, vertical = 10.dp),
        horizontalAlignment = if (collapsed) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        CompositionLocalProvider(LocalHazeState provides null) {
        if (!collapsed) {
            // Apple TV style header: circular icon + app name + live clock
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD9D9D9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "DreamMusic",
                        tint = Color.Black,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DreamMusic",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    text = clockText,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD9D9D9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "DreamMusic",
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        TvTab.entries.forEach { tab ->
            SidebarItem(
                label = stringResource(tab.labelRes),
                icon = tab.icon,
                selected = !hasCollectionOpen && currentTab == tab,
                collapsed = collapsed,
                modifier = if (tab == TvTab.HOME) Modifier.focusRequester(sidebarFocusRequester) else Modifier,
                onClick = { onSelectTab(tab) }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        SidebarItem(
            label = stringResource(if (collapsed) R.string.sidebar_expand else R.string.sidebar_collapse),
            icon = if (collapsed) Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,
            selected = false,
            collapsed = collapsed,
            onClick = onToggleCollapse
        )

        if (!collapsed) {
            val context = LocalContext.current
            val versionName = remember(context) {
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
                } catch (_: Exception) {
                    ""
                }
            }
            if (versionName.isNotBlank()) {
                Text(
                    text = stringResource(R.string.footer_concept, versionName),
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
            Text(
                text = stringResource(R.string.footer_dev),
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 10.sp,
                lineHeight = 13.sp,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
        }
    }
}

@Composable
private fun SidebarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    collapsed: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebarScale"
    )
    val shape = if (collapsed) CircleShape else RoundedCornerShape(12.dp)

    val bgColor = when {
        focused -> FocusPillWhite
        selected -> Color.White.copy(alpha = 0.14f)
        collapsed -> Color.White.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val iconCircleBg = when {
        focused -> Color.Black.copy(alpha = 0.08f)
        selected -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val contentColor = when {
        focused -> FocusInkDark
        selected -> Color.White
        else -> Color.White.copy(alpha = 0.80f)
    }

    // Single stable focusable Row (never swaps Box <-> Row) so Auto-Hide expand/collapse never drops D-pad focus
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
        modifier = modifier
            .then(if (collapsed) Modifier.size(36.dp) else Modifier.fillMaxWidth())
            .scale(scale)
            .frostedGlass(shape = shape, color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(
                horizontal = if (collapsed) 0.dp else 8.dp,
                vertical = if (collapsed) 0.dp else 5.dp
            )
    ) {
        if (collapsed) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(iconCircleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = if (focused || selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthRequiredView(
    hasDevToken: Boolean,
    onOpenWebLogin: () -> Unit,
    onRetrySync: () -> Unit
) {
    var timedOut by remember { mutableStateOf(false) }
    var retryTick by remember { mutableStateOf(0) }

    LaunchedEffect(retryTick) {
        timedOut = false
        delay(60_000L)
        timedOut = true
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(24.dp),
                    color = FrostedPanelDark
                )
                .padding(36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (timedOut) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = ApplePink,
                    modifier = Modifier.size(44.dp)
                )
            } else {
                CircularProgressIndicator(color = Color.White)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = when {
                    timedOut -> stringResource(R.string.auth_timeout_title)
                    hasDevToken -> stringResource(R.string.auth_not_signed_in_title)
                    else -> stringResource(R.string.auth_connecting_title)
                },
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (timedOut) {
                    stringResource(R.string.auth_timeout_desc)
                } else {
                    stringResource(R.string.auth_onboarding_desc)
                },
                color = TextSecondary,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvActionButton(
                    text = stringResource(if (timedOut) R.string.auth_retry_sign_in else R.string.auth_open_webview),
                    primary = true,
                    onClick = onOpenWebLogin
                )
                TvActionButton(
                    text = stringResource(R.string.auth_redetect),
                    primary = false,
                    onClick = {
                        retryTick++
                        onRetrySync()
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    isLoading: Boolean,
    recentlyPlayed: List<MediaCardItem>,
    playlists: List<MediaCardItem>,
    pinnedPlaylistIds: Set<String> = emptySet(),
    albums: List<MediaCardItem>,
    onItemClick: (MediaCardItem) -> Unit
) {
    if (isLoading && recentlyPlayed.isEmpty() && playlists.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        if (recentlyPlayed.isNotEmpty()) {
            item {
                MediaCardRowSection(stringResource(R.string.section_recently_played), recentlyPlayed, onItemClick)
            }
        }
        if (playlists.isNotEmpty()) {
            item {
                MediaCardRowSection(
                    title = stringResource(R.string.section_synced_playlists),
                    items = playlists,
                    onItemClick = onItemClick,
                    pinnedIds = pinnedPlaylistIds
                )
            }
        }
        if (albums.isNotEmpty()) {
            item {
                MediaCardRowSection(stringResource(R.string.section_library_albums), albums, onItemClick)
            }
        }
        if (recentlyPlayed.isEmpty() && playlists.isEmpty() && albums.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.empty_home_hint),
                    color = TextSecondary,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun MediaCardRowSection(
    title: String,
    items: List<MediaCardItem>,
    onItemClick: (MediaCardItem) -> Unit,
    pinnedIds: Set<String> = emptySet()
) {
    Column {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 14.dp, bottom = 6.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
        ) {
            items(items, key = { "${it.rawType}_${it.id}" }) { item ->
                MediaCard(
                    item = item,
                    isPinned = pinnedIds.contains(item.id),
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

/**
 * Apple TV style clean borderless artwork card:
 * Pure rounded artwork with smooth focus elevation & scale, title and subtitle floating below.
 */
@Composable
private fun MediaCard(
    item: MediaCardItem,
    isPinned: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardScale"
    )

    Column(
        modifier = Modifier
            .width(156.dp)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(156.dp)
                .scale(scale)
                .shadow(
                    elevation = if (focused) 18.dp else 4.dp,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF222226)),
            contentAlignment = Alignment.Center
        ) {
            if (item.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = item.artworkUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Album,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(48.dp)
                )
            }
            if (isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = ApplePink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = item.title,
            color = if (focused) Color.White else Color.White.copy(alpha = 0.88f),
            fontSize = 14.sp,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                color = if (focused) Color.White.copy(alpha = 0.80f) else TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlaylistsGridScreen(
    playlists: List<MediaCardItem>,
    pinnedPlaylistIds: Set<String> = emptySet(),
    sortMode: PlaylistSortMode = PlaylistSortMode.DEFAULT,
    isLoading: Boolean,
    sortButtonFocusRequester: FocusRequester = remember { FocusRequester() },
    onOpenSortPicker: () -> Unit = {},
    onItemClick: (MediaCardItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.section_synced_playlists_count, playlists.size),
                color = TextPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TvActionButton(
                text = stringResource(R.string.btn_sort, stringResource(sortMode.labelRes)),
                icon = Icons.AutoMirrored.Filled.Sort,
                primary = false,
                modifier = Modifier.focusRequester(sortButtonFocusRequester),
                onClick = onOpenSortPicker
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (isLoading && playlists.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                items(playlists, key = { it.id }) { pl ->
                    MediaCard(
                        item = pl,
                        isPinned = pinnedPlaylistIds.contains(pl.id),
                        onClick = { onItemClick(pl) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistRowSection(
    title: String,
    artists: List<ArtistItem>,
    onArtistClick: (ArtistItem) -> Unit
) {
    Column {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 14.dp, bottom = 6.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
        ) {
            items(artists, key = { it.id }) { artist ->
                ArtistCard(artist = artist, onClick = { onArtistClick(artist) })
            }
        }
    }
}

@Composable
private fun ArtistCard(
    artist: ArtistItem,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "artistScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(124.dp)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .scale(scale)
                .shadow(
                    elevation = if (focused) 16.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(Color(0xFF222226)),
            contentAlignment = Alignment.Center
        ) {
            if (artist.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = artist.artworkUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = artist.name,
            color = if (focused) Color.White else Color.White.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArtistDetailScreen(
    artist: ArtistItem,
    detail: ArtistDetail,
    isLoading: Boolean,
    loadingTrackId: String?,
    onBack: () -> Unit,
    onAlbumClick: (MediaCardItem) -> Unit,
    favoriteSongIds: Set<String> = emptySet(),
    onToggleFavorite: (TrackItem) -> Unit = {},
    onAddToPlaylist: (TrackItem) -> Unit = {},
    onTopSongClick: (Int) -> Unit
) {
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(artist.id, artist.name) {
        try { backFocusRequester.requestFocus() } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, bottom = 14.dp)
        ) {
            TvIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                modifier = Modifier.focusRequester(backFocusRequester),
                onClick = onBack
            )
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF222226)),
                contentAlignment = Alignment.Center
            ) {
                if (artist.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = artist.artworkUrl,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.Person, null, tint = TextSecondary, modifier = Modifier.size(42.dp))
                }
            }
            Spacer(modifier = Modifier.width(18.dp))
            Column {
                Text(
                    text = artist.name,
                    color = TextPrimary,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.artist_page_subtitle, detail.albums.size),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (detail.albums.isNotEmpty()) {
                    item {
                        MediaCardRowSection(stringResource(R.string.section_albums_count, detail.albums.size), detail.albums, onAlbumClick)
                    }
                }
                if (detail.topSongs.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.section_top_songs),
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    itemsIndexed(detail.topSongs, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                        TrackRow(
                            index = idx + 1,
                            track = track,
                            isLoading = loadingTrackId != null && (loadingTrackId == track.playId || loadingTrackId == track.id),
                            isFavorite = favoriteSongIds.contains(track.playId) || favoriteSongIds.contains(track.id),
                            onClick = { onTopSongClick(idx) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) }
                        )
                    }
                }
                if (detail.albums.isEmpty() && detail.topSongs.isEmpty()) {
                    item {
                        Text(stringResource(R.string.empty_artist_hint), color = TextSecondary, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AllAlbumsGridScreen(
    albums: List<MediaCardItem>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onAlbumClick: (MediaCardItem) -> Unit
) {
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try { backFocusRequester.requestFocus() } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, bottom = 10.dp)
        ) {
            TvIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                modifier = Modifier.focusRequester(backFocusRequester),
                onClick = onBack
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.title_full_album_list_count, albums.size),
                color = TextPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (isLoading && albums.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                items(albums, key = { it.id }) { album ->
                    MediaCard(item = album, onClick = { onAlbumClick(album) })
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    artists: List<ArtistItem>,
    albums: List<MediaCardItem>,
    songs: List<TrackItem>,
    isLoading: Boolean,
    loadingTrackId: String?,
    onArtistClick: (ArtistItem) -> Unit,
    onArtistNameClick: (String) -> Unit,
    onAlbumClick: (MediaCardItem) -> Unit,
    onOpenAllAlbums: () -> Unit,
    favoriteSongIds: Set<String> = emptySet(),
    onToggleFavorite: (TrackItem) -> Unit = {},
    onAddToPlaylist: (TrackItem) -> Unit = {},
    onSongClick: (Int) -> Unit
) {
    if (isLoading && artists.isEmpty() && albums.isEmpty() && songs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (artists.isNotEmpty()) {
            item {
                ArtistRowSection(stringResource(R.string.section_library_artists_count, artists.size), artists, onArtistClick)
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
        if (albums.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.section_library_albums_count, albums.size),
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TvActionButton(
                        text = stringResource(R.string.btn_full_album_list),
                        primary = false,
                        onClick = onOpenAllAlbums
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    items(albums, key = { "${it.rawType}_${it.id}" }) { item ->
                        MediaCard(item = item, onClick = { onAlbumClick(item) })
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
        item {
            Text(
                text = stringResource(R.string.section_library_songs_count, songs.size),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        itemsIndexed(songs, key = { idx, s -> "${s.id}_$idx" }) { idx, track ->
            TrackRow(
                index = idx + 1,
                track = track,
                isLoading = loadingTrackId != null && (loadingTrackId == track.playId || loadingTrackId == track.id),
                isFavorite = favoriteSongIds.contains(track.playId) || favoriteSongIds.contains(track.id),
                onClick = { onSongClick(idx) },
                onArtistClick = { onArtistNameClick(track.artist) },
                onToggleFavorite = { onToggleFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(track) }
            )
        }
    }
}

@Composable
private fun CollectionDetailScreen(
    collection: MediaCardItem,
    tracks: List<TrackItem>,
    isLoading: Boolean,
    loadingTrackId: String?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: (() -> Unit)? = null,
    repeatMode: Int = 0,
    onCycleRepeat: (() -> Unit)? = null,
    autoplayEnabled: Boolean = false,
    onToggleAutoplay: (() -> Unit)? = null,
    onShowCompleteAlbum: (() -> Unit)? = null,
    onArtistClick: (String) -> Unit,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    trackSortMode: TrackSortMode? = null,
    sortButtonFocusRequester: FocusRequester = remember { FocusRequester() },
    onOpenTrackSort: (() -> Unit)? = null,
    favoriteSongIds: Set<String> = emptySet(),
    onToggleFavorite: (TrackItem) -> Unit = {},
    onAddToPlaylist: (TrackItem) -> Unit = {},
    onPlayTrackAt: (Int) -> Unit
) {
    val playAllFocusRequester = remember { FocusRequester() }
    LaunchedEffect(collection.id) {
        try { playAllFocusRequester.requestFocus() } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            TvIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), onClick = onBack)
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF222226)),
                contentAlignment = Alignment.Center
            ) {
                if (collection.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = collection.artworkUrl,
                        contentDescription = collection.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.Album, null, tint = TextSecondary, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(modifier = Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = collection.title,
                    color = TextPrimary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (collection.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = collection.subtitle,
                        color = TextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    TvActionButton(
                        text = stringResource(R.string.btn_play_all),
                        primary = true,
                        modifier = Modifier.focusRequester(playAllFocusRequester),
                        onClick = onPlayAll
                    )
                    if (onShufflePlay != null) {
                        TvActionButton(
                            text = stringResource(R.string.btn_shuffle_play),
                            icon = Icons.Filled.Shuffle,
                            primary = false,
                            onClick = onShufflePlay
                        )
                    }
                    if (onCycleRepeat != null) {
                        val repeatLabelRes = when (repeatMode) {
                            2 -> R.string.btn_repeat_all
                            1 -> R.string.btn_repeat_one
                            else -> R.string.btn_repeat_off
                        }
                        TvActionButton(
                            text = stringResource(repeatLabelRes),
                            icon = if (repeatMode == 1) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            iconTintOverride = if (repeatMode != 0) ApplePink else null,
                            primary = false,
                            onClick = onCycleRepeat
                        )
                    }
                    if (onToggleAutoplay != null) {
                        TvActionButton(
                            text = stringResource(if (autoplayEnabled) R.string.btn_autoplay_on else R.string.btn_autoplay_off),
                            icon = Icons.Filled.AllInclusive,
                            iconTintOverride = if (autoplayEnabled) ApplePink else null,
                            primary = false,
                            onClick = onToggleAutoplay
                        )
                    }
                    if (onShowCompleteAlbum != null) {
                        TvActionButton(
                            text = stringResource(R.string.btn_show_full_album),
                            primary = false,
                            onClick = onShowCompleteAlbum
                        )
                    }
                    if (trackSortMode != null && onOpenTrackSort != null) {
                        TvActionButton(
                            text = stringResource(R.string.btn_sort, stringResource(trackSortMode.labelRes)),
                            icon = Icons.AutoMirrored.Filled.Sort,
                            primary = false,
                            modifier = Modifier.focusRequester(sortButtonFocusRequester),
                            onClick = onOpenTrackSort
                        )
                    }
                    if (onTogglePin != null) {
                        TvActionButton(
                            text = stringResource(if (isPinned) R.string.btn_unpin_playlist else R.string.btn_pin_playlist),
                            icon = Icons.Filled.PushPin,
                            iconTintOverride = if (isPinned) ApplePink else null,
                            primary = false,
                            onClick = onTogglePin
                        )
                    }
                    if (collection.type == "album" && collection.subtitle.isNotBlank()) {
                        TvActionButton(
                            text = stringResource(R.string.btn_go_to_artist),
                            primary = false,
                            onClick = { onArtistClick(collection.subtitle) }
                        )
                    }
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else if (tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.empty_collection_hint), color = TextSecondary, fontSize = 16.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    TrackRow(
                        index = idx + 1,
                        track = track,
                        isLoading = loadingTrackId != null && (loadingTrackId == track.playId || loadingTrackId == track.id),
                        isFavorite = favoriteSongIds.contains(track.playId) || favoriteSongIds.contains(track.id),
                        onClick = { onPlayTrackAt(idx) },
                        onArtistClick = { onArtistClick(track.artist) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackRow(
    index: Int,
    track: TrackItem,
    isLoading: Boolean = false,
    isFavorite: Boolean = false,
    onClick: () -> Unit,
    onArtistClick: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "trackScale"
    )
    val shape = RoundedCornerShape(12.dp)

    val rowBg = when {
        focused -> FocusPillWhite
        isLoading -> Color.White.copy(alpha = 0.22f)
        else -> FrostedItemDark
    }
    val titleColor = if (focused) FocusInkDark else TextPrimary
    val subColor = if (focused) FocusInkDark.copy(alpha = 0.65f) else TextSecondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .scale(scale)
                .frostedGlass(shape = shape, color = rowBg)
                .onFocusChanged { focused = it.isFocused }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier.width(34.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = if (focused) FocusInkDark else Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = index.toString(),
                        color = subColor,
                        fontSize = 14.sp,
                        fontWeight = if (focused) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (track.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = track.artworkUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.MusicNote, null, tint = subColor, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" • "),
                    color = subColor,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isFavorite) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = ApplePink,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (track.durationMs > 0) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = formatTime(track.durationMs / 1000.0),
                    color = subColor,
                    fontSize = 13.sp
                )
            }
        }

        val hasActions = onToggleFavorite != null || onAddToPlaylist != null || (onArtistClick != null && track.artist.isNotBlank())
        if (hasActions) {
            var menuExpanded by remember { mutableStateOf(false) }
            val moreBtnFocusRequester = remember { FocusRequester() }
            var restoreMoreFocusTick by remember { mutableStateOf(0) }
            LaunchedEffect(restoreMoreFocusTick) {
                if (restoreMoreFocusTick > 0) {
                    delay(50L)
                    try { moreBtnFocusRequester.requestFocus() } catch (_: Exception) {}
                }
            }
            Box {
                TvIconButton(
                    icon = Icons.Filled.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_track_more),
                    modifier = Modifier.focusRequester(moreBtnFocusRequester),
                    onClick = { menuExpanded = true }
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = {
                        menuExpanded = false
                        restoreMoreFocusTick++
                    },
                    containerColor = Color(0xBA1C1C22),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(220.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        if (onToggleFavorite != null) {
                            TrackMenuActionRow(
                                icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                label = stringResource(if (isFavorite) R.string.btn_favorited else R.string.btn_favorite),
                                iconTintOverride = if (isFavorite) ApplePink else null,
                                onClick = {
                                    menuExpanded = false
                                    onToggleFavorite()
                                    restoreMoreFocusTick++
                                }
                            )
                        }
                        if (onAddToPlaylist != null) {
                            TrackMenuActionRow(
                                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                label = stringResource(R.string.btn_add_to_playlist),
                                onClick = {
                                    menuExpanded = false
                                    onAddToPlaylist()
                                }
                            )
                        }
                        if (onArtistClick != null && track.artist.isNotBlank()) {
                            TrackMenuActionRow(
                                icon = Icons.Filled.Person,
                                label = stringResource(R.string.btn_go_to_artist),
                                onClick = {
                                    menuExpanded = false
                                    onArtistClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: SearchResults,
    isSearching: Boolean,
    loadingTrackId: String?,
    onExecuteSearch: () -> Unit,
    onArtistClick: (ArtistItem) -> Unit,
    onArtistNameClick: (String) -> Unit,
    onSongClick: (TrackItem) -> Unit,
    favoriteSongIds: Set<String> = emptySet(),
    onToggleFavorite: (TrackItem) -> Unit = {},
    onAddToPlaylist: (TrackItem) -> Unit = {},
    onCollectionClick: (MediaCardItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder), color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onExecuteSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White.copy(alpha = 0.20f),
                    unfocusedContainerColor = FrostedItemDark
                ),
                modifier = Modifier.weight(1f)
            )
            TvActionButton(text = stringResource(R.string.tab_search), primary = true, onClick = onExecuteSearch)
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (isSearching) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (results.artists.isNotEmpty()) {
                    item {
                        ArtistRowSection(stringResource(R.string.search_artists), results.artists, onArtistClick)
                    }
                }
                if (results.songs.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.search_songs), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    itemsIndexed(results.songs) { idx, song ->
                        TrackRow(
                            index = idx + 1,
                            track = song,
                            isLoading = loadingTrackId != null && (loadingTrackId == song.playId || loadingTrackId == song.id),
                            isFavorite = favoriteSongIds.contains(song.playId) || favoriteSongIds.contains(song.id),
                            onClick = { onSongClick(song) },
                            onArtistClick = { onArtistNameClick(song.artist) },
                            onToggleFavorite = { onToggleFavorite(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) }
                        )
                    }
                }
                if (results.albums.isNotEmpty()) {
                    item {
                        MediaCardRowSection(stringResource(R.string.search_albums), results.albums, onCollectionClick)
                    }
                }
                if (results.playlists.isNotEmpty()) {
                    item {
                        MediaCardRowSection(stringResource(R.string.search_playlists), results.playlists, onCollectionClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    playback: PlaybackUiState,
    playbackTimeSecFlow: StateFlow<Double>,
    isBuffering: Boolean,
    showLyrics: Boolean,
    lyricsLines: List<LyricLine>,
    isLoadingLyrics: Boolean,
    onToggleLyrics: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Double) -> Unit,
    repeatMode: Int = 0,
    shuffleEnabled: Boolean = false,
    autoplayEnabled: Boolean = false,
    onCycleRepeat: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onToggleAutoplay: () -> Unit = {},
    visualizerStyle: VisualizerStyle = VisualizerStyle.OFF,
    hasModalOpen: Boolean = false,
    onOpenVisualizerPicker: () -> Unit = {},
    onEnterFullscreenVisualizer: () -> Unit = {},
    playPauseFocusRequester: FocusRequester = remember { FocusRequester() },
    lyricsBtnFocusRequester: FocusRequester = remember { FocusRequester() },
    visualizerBtnFocusRequester: FocusRequester = remember { FocusRequester() },
    fullscreenBtnFocusRequester: FocusRequester = remember { FocusRequester() },
    addToPlaylistFocusRequester: FocusRequester = remember { FocusRequester() },
    metaChipFocusRequester: FocusRequester = remember { FocusRequester() },
    onOpenTrackInfoNav: () -> Unit = {},
    onArtistClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {}
) {
    val currentTimeSec by playbackTimeSecFlow.collectAsState()

    var hasEnteredNowPlaying by remember { mutableStateOf(false) }
    LaunchedEffect(showLyrics) {
        delay(50L)
        if (hasModalOpen) {
            hasEnteredNowPlaying = true
            return@LaunchedEffect
        }
        try {
            if (!hasEnteredNowPlaying) {
                hasEnteredNowPlaying = true
                if (showLyrics) lyricsBtnFocusRequester.requestFocus()
                else playPauseFocusRequester.requestFocus()
            } else {
                lyricsBtnFocusRequester.requestFocus()
            }
        } catch (_: Exception) {}
    }

    if (showLyrics) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Left: Compact Frosted Player Controls (sized to always fit 540dp TV height)
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .shadow(14.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF222226)),
                    contentAlignment = Alignment.Center
                ) {
                    if (playback.artworkUrl.isNotBlank()) {
                        AsyncImage(
                            model = playback.artworkUrl,
                            contentDescription = playback.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = playback.title.ifBlank { stringResource(R.string.nothing_playing) },
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (playback.artist.isNotBlank() || playback.album.isNotBlank()) {
                    ArtistAlbumGlassChip(
                        artist = playback.artist,
                        album = playback.album,
                        compact = true,
                        modifier = Modifier.focusRequester(metaChipFocusRequester),
                        onClick = {
                            when {
                                playback.artist.isNotBlank() && playback.album.isNotBlank() -> onOpenTrackInfoNav()
                                playback.artist.isNotBlank() -> onArtistClick(playback.artist)
                                else -> onAlbumClick(playback.album)
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SeekableProgressBar(
                    currentTimeSec = currentTimeSec,
                    durationSec = playback.durationSec,
                    compact = true,
                    onSeekTo = onSeekTo
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvIconButton(
                        icon = Icons.Filled.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        iconTintOverride = if (shuffleEnabled) ApplePink else null,
                        onClick = onToggleShuffle
                    )
                    TvIconButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        onClick = onPrevious
                    )
                    TvIconButton(
                        icon = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(if (playback.isPlaying) R.string.cd_pause else R.string.cd_play),
                        emphasized = true,
                        isLoading = isBuffering,
                        modifier = Modifier.focusRequester(playPauseFocusRequester),
                        onClick = onTogglePlayPause
                    )
                    TvIconButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        onClick = onNext
                    )
                    TvIconButton(
                        icon = if (repeatMode == 1) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = stringResource(R.string.cd_repeat),
                        iconTintOverride = if (repeatMode != 0) ApplePink else null,
                        onClick = onCycleRepeat
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionButton(
                        text = stringResource(R.string.btn_close_lyrics),
                        primary = false,
                        modifier = Modifier.focusRequester(lyricsBtnFocusRequester),
                        onClick = onToggleLyrics
                    )
                    TvIconButton(
                        icon = Icons.Filled.AllInclusive,
                        contentDescription = stringResource(R.string.cd_autoplay),
                        iconTintOverride = if (autoplayEnabled) ApplePink else null,
                        compact = true,
                        onClick = onToggleAutoplay
                    )
                    if (playback.songId.isNotBlank()) {
                        TvIconButton(
                            icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = stringResource(if (isFavorite) R.string.btn_favorited else R.string.btn_favorite),
                            iconTintOverride = if (isFavorite) ApplePink else null,
                            compact = true,
                            onClick = onToggleFavorite
                        )
                        TvIconButton(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = stringResource(R.string.btn_add_to_playlist),
                            compact = true,
                            modifier = Modifier.focusRequester(addToPlaylistFocusRequester),
                            onClick = onAddToPlaylist
                        )
                    }
                }
            }

            // Right: Borderless, transparent Live Synced Lyrics floating directly over artwork/visualizer
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                LyricsPanel(
                    lines = lyricsLines,
                    currentTimeSec = currentTimeSec,
                    isLoading = isLoadingLyrics,
                    onSeekTo = onSeekTo
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(36.dp)
    ) {
        // Album Art (clean, borderless, elevated)
        Box(
            modifier = Modifier
                .size(240.dp)
                .shadow(22.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF222226)),
            contentAlignment = Alignment.Center
        ) {
            if (playback.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = playback.artworkUrl,
                    contentDescription = playback.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(96.dp)
                )
            }
        }

        // Metadata + Controls
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playback.title.ifBlank { stringResource(R.string.nothing_playing) },
                color = TextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (playback.artist.isNotBlank() || playback.album.isNotBlank()) {
                ArtistAlbumGlassChip(
                    artist = playback.artist,
                    album = playback.album,
                    compact = false,
                    modifier = Modifier.focusRequester(metaChipFocusRequester),
                    onClick = {
                        when {
                            playback.artist.isNotBlank() && playback.album.isNotBlank() -> onOpenTrackInfoNav()
                            playback.artist.isNotBlank() -> onArtistClick(playback.artist)
                            else -> onAlbumClick(playback.album)
                        }
                    }
                )
            } else {
                Text(
                    text = stringResource(R.string.choose_song_hint),
                    color = TextSecondary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            SeekableProgressBar(
                currentTimeSec = currentTimeSec,
                durationSec = playback.durationSec,
                compact = false,
                onSeekTo = onSeekTo
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                TvIconButton(
                    icon = Icons.Filled.Shuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    iconTintOverride = if (shuffleEnabled) ApplePink else null,
                    compact = true,
                    onClick = onToggleShuffle
                )
                TvIconButton(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous),
                    compact = true,
                    onClick = onPrevious
                )
                TvIconButton(
                    icon = Icons.Filled.FastRewind,
                    contentDescription = stringResource(R.string.cd_rewind_15),
                    compact = true,
                    onClick = { onSeekTo((currentTimeSec - 15.0).coerceAtLeast(0.0)) }
                )
                TvIconButton(
                    icon = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (playback.isPlaying) R.string.cd_pause else R.string.cd_play),
                    emphasized = true,
                    isLoading = isBuffering,
                    modifier = Modifier.focusRequester(playPauseFocusRequester),
                    onClick = onTogglePlayPause
                )
                TvIconButton(
                    icon = Icons.Filled.FastForward,
                    contentDescription = stringResource(R.string.cd_forward_15),
                    compact = true,
                    onClick = { onSeekTo(currentTimeSec + 15.0) }
                )
                TvIconButton(
                    icon = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    compact = true,
                    onClick = onNext
                )
                TvIconButton(
                    icon = if (repeatMode == 1) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = stringResource(R.string.cd_repeat),
                    iconTintOverride = if (repeatMode != 0) ApplePink else null,
                    compact = true,
                    onClick = onCycleRepeat
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                TvActionButton(
                    text = stringResource(R.string.btn_show_lyrics),
                    icon = Icons.Filled.Subtitles,
                    primary = false,
                    modifier = Modifier.focusRequester(lyricsBtnFocusRequester),
                    onClick = onToggleLyrics
                )
                TvActionButton(
                    text = stringResource(R.string.btn_visualizer),
                    icon = Icons.Filled.GraphicEq,
                    iconTintOverride = if (visualizerStyle != VisualizerStyle.OFF) ApplePink else null,
                    primary = false,
                    modifier = Modifier.focusRequester(visualizerBtnFocusRequester),
                    onClick = onOpenVisualizerPicker
                )
                if (visualizerStyle != VisualizerStyle.OFF) {
                    TvActionButton(
                        text = stringResource(R.string.btn_visualizer_fullscreen),
                        icon = Icons.Filled.Fullscreen,
                        primary = false,
                        modifier = Modifier.focusRequester(fullscreenBtnFocusRequester),
                        onClick = onEnterFullscreenVisualizer
                    )
                }
                TvActionButton(
                    text = stringResource(if (autoplayEnabled) R.string.btn_autoplay_on else R.string.btn_autoplay_off),
                    icon = Icons.Filled.AllInclusive,
                    iconTintOverride = if (autoplayEnabled) ApplePink else null,
                    primary = false,
                    onClick = onToggleAutoplay
                )
                if (playback.songId.isNotBlank()) {
                    TvActionButton(
                        text = stringResource(if (isFavorite) R.string.btn_favorited else R.string.btn_favorite),
                        icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        iconTintOverride = if (isFavorite) ApplePink else null,
                        primary = false,
                        onClick = onToggleFavorite
                    )
                    TvActionButton(
                        text = stringResource(R.string.btn_add_to_playlist),
                        icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                        primary = false,
                        modifier = Modifier.focusRequester(addToPlaylistFocusRequester),
                        onClick = onAddToPlaylist
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistAlbumGlassChip(
    artist: String,
    album: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "artistAlbumChipScale"
    )
    val shape = RoundedCornerShape(20.dp)
    val bgColor = if (focused) FocusPillWhite else Color.White.copy(alpha = 0.16f)
    val inkColor = if (focused) FocusInkDark else Color.White
    val combinedText = remember(artist, album) {
        listOf(artist.trim(), album.trim()).filter { it.isNotBlank() }.joinToString("  •  ")
    }
    val icon = if (artist.isNotBlank()) Icons.Filled.Person else Icons.Filled.Album

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .scale(scale)
            .frostedGlass(shape = shape, color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = if (compact) 5.dp else 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = inkColor,
            modifier = Modifier.size(if (compact) 15.dp else 16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = combinedText,
            color = inkColor,
            fontSize = if (compact) 14.sp else 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.basicMarquee(
                iterations = Int.MAX_VALUE,
                repeatDelayMillis = 1800,
                initialDelayMillis = 1200,
                velocity = 36.dp
            )
        )
    }
}

@Composable
private fun SeekableProgressBar(
    currentTimeSec: Double,
    durationSec: Double,
    compact: Boolean = false,
    onSeekTo: (Double) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    var scrubTimeSec by remember { mutableStateOf<Double?>(null) }
    var scrubTick by remember { mutableStateOf(0) }
    var barWidthPx by remember { mutableStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    // Auto-commit D-pad scrub 450ms after the user stops pressing Left/Right
    LaunchedEffect(scrubTick) {
        if (scrubTick > 0 && !isDragging) {
            delay(450L)
            val target = scrubTimeSec
            if (target != null && !isDragging) {
                scrubTimeSec = null
                onSeekTo(target)
            }
        }
    }

    // Reset scrub state if track duration changes (e.g. skipped to another song)
    LaunchedEffect(durationSec) {
        scrubTimeSec = null
        isDragging = false
    }

    val displayedSec = (scrubTimeSec ?: currentTimeSec).coerceIn(0.0, durationSec.coerceAtLeast(0.0))
    val fraction = if (durationSec > 0.0) (displayedSec / durationSec).toFloat().coerceIn(0f, 1f) else 0f
    val isActiveScrub = scrubTimeSec != null || isDragging
    val containerBg = if (focused) Color.White.copy(alpha = 0.14f) else Color.Transparent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = RoundedCornerShape(14.dp), color = containerBg)
            .onFocusChanged { state ->
                val wasFocused = focused
                focused = state.isFocused
                if (wasFocused && !state.isFocused && scrubTimeSec != null && !isDragging) {
                    val target = scrubTimeSec!!
                    scrubTimeSec = null
                    onSeekTo(target)
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (!focused || durationSec <= 0.0) return@onPreviewKeyEvent false
                val native = keyEvent.nativeKeyEvent
                if (native.action == KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            val step = when {
                                native.repeatCount >= 10 -> 15.0
                                native.repeatCount >= 4 -> 10.0
                                else -> 5.0
                            }
                            scrubTimeSec = ((scrubTimeSec ?: currentTimeSec) - step).coerceIn(0.0, durationSec)
                            scrubTick++
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            val step = when {
                                native.repeatCount >= 10 -> 15.0
                                native.repeatCount >= 4 -> 10.0
                                else -> 5.0
                            }
                            scrubTimeSec = ((scrubTimeSec ?: currentTimeSec) + step).coerceIn(0.0, durationSec)
                            scrubTick++
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            val target = scrubTimeSec
                            if (target != null) {
                                scrubTimeSec = null
                                onSeekTo(target)
                            }
                            true
                        }
                        else -> false
                    }
                } else if (native.action == KeyEvent.ACTION_UP) {
                    native.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                        native.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                        native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                        native.keyCode == KeyEvent.KEYCODE_ENTER
                } else {
                    false
                }
            }
            .focusable()
            .padding(horizontal = if (focused) 10.dp else 2.dp, vertical = if (focused) 8.dp else 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 18.dp else 22.dp)
                .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(durationSec) {
                    if (durationSec <= 0.0) return@pointerInput
                    detectTapGestures { offset ->
                        val ratio = (offset.x / barWidthPx).coerceIn(0f, 1f)
                        scrubTimeSec = null
                        onSeekTo(durationSec * ratio)
                    }
                }
                .pointerInput(durationSec) {
                    if (durationSec <= 0.0) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val ratio = (offset.x / barWidthPx).coerceIn(0f, 1f)
                            scrubTimeSec = durationSec * ratio
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val ratio = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                            scrubTimeSec = durationSec * ratio
                        },
                        onDragEnd = {
                            isDragging = false
                            val target = scrubTimeSec
                            scrubTimeSec = null
                            if (target != null) onSeekTo(target)
                        },
                        onDragCancel = {
                            isDragging = false
                            scrubTimeSec = null
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = if (focused || isActiveScrub) {
                    if (compact) 7.dp.toPx() else 8.dp.toPx()
                } else {
                    if (compact) 5.dp.toPx() else 6.dp.toPx()
                }
                val cy = size.height / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)

                // Background track
                drawRoundRect(
                    color = Color.White.copy(alpha = if (focused) 0.32f else 0.25f),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = corner
                )
                // Active filled track
                val fillW = (size.width * fraction).coerceIn(0f, size.width)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = if (isActiveScrub) ApplePink else Color.White,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner
                    )
                }
                // Glowing thumb when focused or scrubbing
                if (focused || isActiveScrub) {
                    val thumbR = if (compact) 7.dp.toPx() else 8.dp.toPx()
                    val thumbX = fillW.coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
                    drawCircle(
                        color = Color.White,
                        radius = thumbR,
                        center = Offset(thumbX, cy)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTime(displayedSec),
                color = if (isActiveScrub) ApplePink else if (focused) Color.White else Color.White.copy(alpha = 0.85f),
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = if (focused || isActiveScrub) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )
            if (focused && durationSec > 0.0) {
                Text(
                    text = stringResource(R.string.seek_bar_hint),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = if (compact) 10.sp else 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
            }
            Text(
                text = formatTime(durationSec),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = if (compact) 12.sp else 13.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun TrackInfoNavOverlay(
    artist: String,
    album: String,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequesters = remember { List(3) { FocusRequester() } }
    LaunchedEffect(Unit) {
        delay(80L)
        try {
            focusRequesters[0].requestFocus()
        } catch (_: Exception) {}
    }

    val options = listOf(
        Triple(Icons.Filled.Person, stringResource(R.string.btn_go_to_artist), artist) to onGoToArtist,
        Triple(Icons.Filled.Album, stringResource(R.string.btn_go_to_album), album) to onGoToAlbum
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(480.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.track_nav_title),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.track_nav_subtitle),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.forEachIndexed { idx, (triple, action) ->
                    val (icon, title, subtitle) = triple
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.03f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "trackNavScale"
                    )
                    val rowBg = if (focused) FocusPillWhite else Color.White.copy(alpha = 0.11f)
                    val inkColor = if (focused) FocusInkDark else TextPrimary
                    val subColor = if (focused) Color(0xFF44444A) else TextSecondary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .focusRequester(focusRequesters[idx])
                            .focusProperties {
                                up = focusRequesters[(idx - 1 + 3) % 3]
                                down = focusRequesters[(idx + 1) % 3]
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .frostedGlass(shape = RoundedCornerShape(14.dp), color = rowBg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = action
                            )
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (focused) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = inkColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = inkColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                color = subColor,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = subColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(focusRequesters[2])
                        .focusProperties {
                            up = focusRequesters[1]
                            down = focusRequesters[0]
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    lines: List<LyricLine>,
    currentTimeSec: Double,
    isLoading: Boolean,
    onSeekTo: (Double) -> Unit
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }
    if (lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.lyrics_unavailable),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 18.sp
            )
        }
        return
    }

    val hasTimestamps = remember(lines) { lines.any { it.startTimeSec > 0.0 || it.endTimeSec > 0.0 } }
    val activeIndex = if (hasTimestamps) {
        lines.indexOfLast { currentTimeSec >= it.startTimeSec - 0.85 }
    } else {
        -1
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(lines, key = { idx, line -> "${idx}_${line.startTimeSec}" }) { idx, line ->
            val isActive = idx == activeIndex
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(14.dp)

            val bgColor = when {
                focused -> FocusPillWhite
                isActive -> Color(0x52181820)
                else -> Color.Transparent
            }
            val textColor = when {
                focused -> FocusInkDark
                isActive -> Color.White
                else -> Color.White.copy(alpha = 0.56f)
            }

            Text(
                text = line.text,
                color = textColor,
                fontSize = if (isActive) 25.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (isActive) 35.sp else 27.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(
                        shape = shape,
                        color = bgColor,
                        realBlur = isActive && !focused
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (hasTimestamps) {
                            onSeekTo(line.startTimeSec)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun MiniPlayerBar(
    playback: PlaybackUiState,
    pendingLabel: String?,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 20.dp, bottom = 14.dp, top = 4.dp)
            .frostedGlass(
                shape = RoundedCornerShape(22.dp),
                color = FrostedPanelDark
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        CompositionLocalProvider(LocalHazeState provides null) {
        var infoFocused by remember { mutableStateOf(false) }
        val infoShape = RoundedCornerShape(14.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .frostedGlass(
                    shape = infoShape,
                    color = if (infoFocused) FocusPillWhite else Color.Transparent
                )
                .onFocusChanged { infoFocused = it.isFocused }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenNowPlaying
                )
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                if (playback.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = playback.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (pendingLabel != null) stringResource(R.string.loading_track, pendingLabel) else playback.title,
                    color = if (infoFocused) FocusInkDark else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (pendingLabel != null) stringResource(R.string.please_wait) else playback.artist,
                    color = if (infoFocused) FocusInkDark.copy(alpha = 0.65f) else TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))
        TvIconButton(
            icon = Icons.Filled.Subtitles,
            contentDescription = stringResource(R.string.cd_synced_lyrics),
            onClick = onOpenLyrics
        )
        Spacer(modifier = Modifier.width(8.dp))
        TvIconButton(
            icon = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            isLoading = pendingLabel != null,
            onClick = onTogglePlayPause
        )
        Spacer(modifier = Modifier.width(8.dp))
        TvIconButton(
            icon = Icons.Filled.SkipNext,
            contentDescription = stringResource(R.string.cd_next),
            onClick = onNext
        )
        }
    }
}

@Composable
private fun TvActionButton(
    text: String,
    primary: Boolean,
    icon: ImageVector? = null,
    iconTintOverride: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "actionBtnScale"
    )
    val shape = RoundedCornerShape(24.dp)

    val bgColor = when {
        focused -> FocusPillWhite
        primary -> ApplePink.copy(alpha = 0.82f)
        else -> Color(0x36FFFFFF)
    }
    val inkColor = if (focused) FocusInkDark else Color.White

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .scale(scale)
            .frostedGlass(shape = shape, color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 11.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintOverride ?: inkColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = inkColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvIconButton(
    icon: ImageVector,
    contentDescription: String,
    emphasized: Boolean = false,
    compact: Boolean = false,
    isLoading: Boolean = false,
    iconTintOverride: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.10f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iconBtnScale"
    )
    val size = when {
        emphasized -> 56.dp
        compact -> 40.dp
        else -> 46.dp
    }

    val bgColor = when {
        focused -> FocusPillWhite
        emphasized -> Color(0x46FFFFFF)
        else -> Color(0x30FFFFFF)
    }
    val inkColor = if (focused) FocusInkDark else Color.White

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(scale)
            .frostedGlass(shape = CircleShape, color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = inkColor,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(if (emphasized) 28.dp else 20.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTintOverride ?: inkColor,
                modifier = Modifier.size(if (emphasized) 30.dp else 22.dp)
            )
        }
    }
}

@Composable
private fun PlaylistPickerOverlay(
    track: TrackItem,
    playlists: List<MediaCardItem>,
    isSubmitting: Boolean,
    onSelectPlaylist: (MediaCardItem) -> Unit,
    onDismiss: () -> Unit
) {
    val firstItemFocusRequester = remember { FocusRequester() }
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(playlists.size) {
        try {
            if (playlists.isNotEmpty()) firstItemFocusRequester.requestFocus()
            else cancelFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.playlist_picker_title),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.playlist_picker_subtitle, track.title),
                color = TextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (isSubmitting) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.playlist_picker_empty),
                        color = TextSecondary,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(playlists, key = { idx, p -> "${p.id}_$idx" }) { idx, playlist ->
                        var focused by remember { mutableStateOf(false) }
                        val rowBg = if (focused) FocusPillWhite else Color.White.copy(alpha = 0.10f)
                        val titleColor = if (focused) FocusInkDark else TextPrimary
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (idx == 0) Modifier.focusRequester(firstItemFocusRequester) else Modifier)
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                    if (idx == 0) up = cancelFocusRequester
                                    if (idx == playlists.lastIndex) down = cancelFocusRequester
                                }
                                .frostedGlass(shape = RoundedCornerShape(14.dp), color = rowBg)
                                .onFocusChanged { focused = it.isFocused }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectPlaylist(playlist) }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (playlist.artworkUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = playlist.artworkUrl,
                                        contentDescription = playlist.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                        contentDescription = null,
                                        tint = if (focused) FocusInkDark else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = playlist.title,
                                color = titleColor,
                                fontSize = 16.sp,
                                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = if (focused) FocusInkDark else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(cancelFocusRequester)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                            if (playlists.isNotEmpty()) {
                                down = firstItemFocusRequester
                            } else {
                                up = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                            }
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}

private fun formatTime(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return "%d:%02d".format(mins, secs)
}

@Composable
private fun SettingsScreen(
    isAuthorized: Boolean,
    isResyncing: Boolean,
    lastSyncedTime: String?,
    currentLanguageTag: String,
    onResync: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    languageRowFocusRequester: FocusRequester = remember { FocusRequester() },
    sidebarMode: SidebarMode = SidebarMode.ALWAYS_EXPANDED,
    onOpenSidebarModePicker: () -> Unit = {},
    sidebarModeRowFocusRequester: FocusRequester = remember { FocusRequester() },
    onOpenAbout: () -> Unit,
    onSwitchToWebView: () -> Unit,
    onLogout: () -> Unit,
    onExitApp: () -> Unit
) {
    val currentLanguageLabel = when {
        currentLanguageTag.startsWith("zh", ignoreCase = true) -> stringResource(R.string.language_zh_tw)
        currentLanguageTag.startsWith("en", ignoreCase = true) -> stringResource(R.string.language_en)
        else -> stringResource(R.string.language_system)
    }

    val resyncSubtitle = when {
        isResyncing -> stringResource(R.string.settings_resync_syncing)
        lastSyncedTime != null -> "${stringResource(R.string.settings_resync_desc)} • ${stringResource(R.string.settings_resync_last_synced, lastSyncedTime)}"
        else -> stringResource(R.string.settings_resync_desc)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_subtitle),
            color = TextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(22.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                SettingsRowItem(
                    icon = Icons.Filled.Refresh,
                    title = stringResource(R.string.sidebar_resync),
                    subtitle = resyncSubtitle,
                    isLoading = isResyncing,
                    onClick = onResync
                )
            }
            item {
                SettingsRowItem(
                    icon = Icons.Filled.Translate,
                    title = stringResource(R.string.sidebar_language),
                    subtitle = stringResource(R.string.settings_language_desc, currentLanguageLabel),
                    trailingText = currentLanguageLabel,
                    modifier = Modifier.focusRequester(languageRowFocusRequester),
                    onClick = onOpenLanguagePicker
                )
            }
            item {
                val sidebarModeLabel = stringResource(sidebarMode.labelRes)
                SettingsRowItem(
                    icon = Icons.Filled.MenuOpen,
                    title = stringResource(R.string.settings_sidebar_mode),
                    subtitle = stringResource(R.string.settings_sidebar_mode_desc, sidebarModeLabel),
                    trailingText = sidebarModeLabel,
                    modifier = Modifier.focusRequester(sidebarModeRowFocusRequester),
                    onClick = onOpenSidebarModePicker
                )
            }
            item {
                SettingsRowItem(
                    icon = Icons.Filled.Language,
                    title = stringResource(R.string.sidebar_webview),
                    subtitle = stringResource(R.string.settings_webview_desc),
                    onClick = onSwitchToWebView
                )
            }
            item {
                SettingsRowItem(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.settings_about),
                    subtitle = stringResource(R.string.settings_about_desc),
                    onClick = onOpenAbout
                )
            }
            if (isAuthorized) {
                item {
                    SettingsRowItem(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = stringResource(R.string.sidebar_logout),
                        subtitle = stringResource(R.string.settings_logout_desc),
                        onClick = onLogout
                    )
                }
            }
            item {
                SettingsRowItem(
                    icon = Icons.Filled.PowerSettingsNew,
                    title = stringResource(R.string.sidebar_exit),
                    subtitle = stringResource(R.string.settings_exit_desc),
                    destructive = true,
                    onClick = onExitApp
                )
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    isLoading: Boolean = false,
    destructive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "settingsRowScale"
    )
    val bgColor = when {
        focused -> FocusPillWhite
        isLoading -> Color.White.copy(alpha = 0.22f)
        else -> FrostedItemDark
    }
    val titleColor = when {
        focused -> FocusInkDark
        destructive -> Color(0xFFFF6B7A)
        else -> TextPrimary
    }
    val subColor = if (focused) Color(0xFF44444A) else TextSecondary
    val iconTint = when {
        focused -> FocusInkDark
        destructive -> Color(0xFFFF6B7A)
        else -> Color.White
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .frostedGlass(shape = RoundedCornerShape(16.dp), color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (focused) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = iconTint,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = subColor,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = trailingText,
                color = subColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = subColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun LanguagePickerOverlay(
    currentLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedTag = when {
        currentLanguageTag.startsWith("zh", ignoreCase = true) -> "zh-TW"
        currentLanguageTag.startsWith("en", ignoreCase = true) -> "en"
        else -> ""
    }
    val options = listOf(
        "" to stringResource(R.string.language_system),
        "zh-TW" to stringResource(R.string.language_zh_tw),
        "en" to stringResource(R.string.language_en)
    )
    val totalFocusItems = options.size + 1 // options + Cancel button
    val focusRequesters = remember { List(totalFocusItems) { FocusRequester() } }
    val selectedIdx = options.indexOfFirst { it.first == selectedTag }.coerceAtLeast(0)
    LaunchedEffect(Unit) {
        try {
            focusRequesters[selectedIdx].requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(460.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.language_title),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.language_picker_subtitle),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.forEachIndexed { idx, (tag, label) ->
                    val isSelected = tag == selectedTag
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.03f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "langOptionScale"
                    )
                    val rowBg = when {
                        focused -> FocusPillWhite
                        isSelected -> Color.White.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.11f)
                    }
                    val inkColor = if (focused) FocusInkDark else TextPrimary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .focusRequester(focusRequesters[idx])
                            .focusProperties {
                                up = focusRequesters[(idx - 1 + totalFocusItems) % totalFocusItems]
                                down = focusRequesters[(idx + 1) % totalFocusItems]
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .frostedGlass(shape = RoundedCornerShape(14.dp), color = rowBg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectLanguage(tag) }
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = label,
                            color = inkColor,
                            fontSize = 16.sp,
                            fontWeight = if (focused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (focused) FocusInkDark else ApplePink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val cancelIdx = options.size
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(focusRequesters[cancelIdx])
                        .focusProperties {
                            up = focusRequesters[(cancelIdx - 1 + totalFocusItems) % totalFocusItems]
                            down = focusRequesters[0]
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}

@Composable
private fun AboutScreen(
    onBack: () -> Unit,
    onShowQrCode: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.11.0"
        } catch (_: Exception) {
            "2.11.0"
        }
    }
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            backFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TvIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                modifier = Modifier.focusRequester(backFocusRequester),
                onClick = onBack
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD9D9D9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "DreamMusic",
                    tint = Color.Black,
                    modifier = Modifier.size(56.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.about_title),
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.about_tagline),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                val conceptLabel = stringResource(R.string.about_concept_label)
                AboutInfoCard(title = stringResource(R.string.about_section_credits)) {
                    AboutLinkRow(
                        label = conceptLabel,
                        value = "https://teddream.tw/",
                        onClick = { onShowQrCode("teddream.tw", "https://teddream.tw/") }
                    )
                    AboutKeyValueRow(stringResource(R.string.about_dev_label), "Antigravity")
                    AboutKeyValueRow(stringResource(R.string.about_version_label), "v$versionName")
                    AboutKeyValueRow(stringResource(R.string.about_package_label), context.packageName)
                }
            }
            item {
                AboutInfoCard(title = stringResource(R.string.about_section_tech)) {
                    Text(stringResource(R.string.about_tech_ui), color = TextPrimary, fontSize = 14.sp)
                    Text(stringResource(R.string.about_tech_net), color = TextPrimary, fontSize = 14.sp)
                    Text(stringResource(R.string.about_tech_media), color = TextPrimary, fontSize = 14.sp)
                    Text(stringResource(R.string.about_tech_font), color = TextSecondary, fontSize = 13.sp)
                }
            }
            item {
                val githubLabel = stringResource(R.string.about_github_label)
                AboutInfoCard(title = stringResource(R.string.about_section_project)) {
                    AboutLinkRow(
                        label = githubLabel,
                        value = "https://github.com/nnwa1689/DreamMusic",
                        onClick = { onShowQrCode("DreamMusic GitHub", "https://github.com/nnwa1689/DreamMusic") }
                    )
                    AboutKeyValueRow(stringResource(R.string.about_license_label), "MIT License")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_copyright),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.about_disclaimer),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutInfoCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = RoundedCornerShape(18.dp), color = FrostedItemDark)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        content()
    }
}

@Composable
private fun AboutLinkRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "aboutLinkScale"
    )
    val bgColor = if (focused) FocusPillWhite else Color.White.copy(alpha = 0.09f)
    val labelColor = if (focused) Color(0xFF44444A) else TextSecondary
    val valueColor = if (focused) FocusInkDark else TextPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .frostedGlass(shape = RoundedCornerShape(12.dp), color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = labelColor, fontSize = 12.sp)
            Text(
                text = value,
                color = valueColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.about_tap_for_qr),
            color = labelColor,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Filled.QrCode2,
            contentDescription = null,
            tint = valueColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun QrCodeOverlay(
    title: String,
    url: String,
    onDismiss: () -> Unit
) {
    val closeFocusRequester = remember { FocusRequester() }
    val qrBitmap = remember(url) { generateQrCodeBitmap(url, 480) }

    LaunchedEffect(Unit) {
        try {
            closeFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(420.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(28.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.qr_scan_hint),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(18.dp))

            if (qrBitmap != null) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = url,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = url,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(18.dp))
            TvActionButton(
                text = stringResource(R.string.close),
                primary = false,
                modifier = Modifier
                    .focusRequester(closeFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        down = FocusRequester.Cancel
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                    },
                onClick = onDismiss
            )
            }
        }
    }
}

private fun generateQrCodeBitmap(content: String, sizePx: Int): ImageBitmap? {
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        bmp.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun AboutKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 14.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrackMenuActionRow(
    icon: ImageVector,
    label: String,
    iconTintOverride: Color? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bgColor = if (focused) FocusPillWhite else Color.Transparent
    val inkColor = if (focused) FocusInkDark else TextPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = RoundedCornerShape(10.dp), color = bgColor)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTintOverride ?: inkColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = inkColor,
            fontSize = 14.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VisualizerPickerOverlay(
    currentStyle: VisualizerStyle,
    onSelectStyle: (VisualizerStyle) -> Unit,
    onEnterFullscreen: () -> Unit,
    onDismiss: () -> Unit
) {
    val styles = VisualizerStyle.entries
    val totalFocusItems = styles.size + 2 // styles + Fullscreen + Cancel
    val focusRequesters = remember { List(totalFocusItems) { FocusRequester() } }
    val selectedIdx = styles.indexOf(currentStyle).coerceAtLeast(0)
    LaunchedEffect(Unit) {
        try {
            focusRequesters[selectedIdx].requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.viz_picker_title),
                color = TextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.viz_picker_subtitle),
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                styles.forEachIndexed { idx, style ->
                    val isSelected = style == currentStyle
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.02f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "vizOptionScale"
                    )
                    val rowBg = when {
                        focused -> FocusPillWhite
                        isSelected -> Color.White.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.11f)
                    }
                    val inkColor = if (focused) FocusInkDark else TextPrimary
                    val subColor = if (focused) Color(0xFF44444A) else TextSecondary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .focusRequester(focusRequesters[idx])
                            .focusProperties {
                                up = focusRequesters[(idx - 1 + totalFocusItems) % totalFocusItems]
                                down = focusRequesters[(idx + 1) % totalFocusItems]
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .frostedGlass(shape = RoundedCornerShape(12.dp), color = rowBg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectStyle(style) }
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(style.labelRes),
                                color = inkColor,
                                fontSize = 15.sp,
                                fontWeight = if (focused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(style.descRes),
                                color = subColor,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (focused) FocusInkDark else ApplePink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                val fsIdx = styles.size
                val cancelIdx = styles.size + 1
                TvActionButton(
                    text = stringResource(R.string.btn_visualizer_fullscreen),
                    icon = Icons.Filled.Fullscreen,
                    primary = true,
                    modifier = Modifier
                        .focusRequester(focusRequesters[fsIdx])
                        .focusProperties {
                            up = focusRequesters[styles.lastIndex]
                            down = focusRequesters[0]
                            left = FocusRequester.Cancel
                            right = focusRequesters[cancelIdx]
                        },
                    onClick = onEnterFullscreen
                )
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(focusRequesters[cancelIdx])
                        .focusProperties {
                            up = focusRequesters[styles.lastIndex]
                            down = focusRequesters[0]
                            left = focusRequesters[fsIdx]
                            right = FocusRequester.Cancel
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}

@Composable
private fun TrackSortOverlay(
    currentMode: TrackSortMode,
    onSelectMode: (TrackSortMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = TrackSortMode.entries
    val totalFocusItems = modes.size + 1
    val focusRequesters = remember { List(totalFocusItems) { FocusRequester() } }
    val selectedIdx = modes.indexOf(currentMode).coerceAtLeast(0)
    LaunchedEffect(Unit) {
        try {
            focusRequesters[selectedIdx].requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(460.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.track_sort_title),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.track_sort_subtitle),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modes.forEachIndexed { idx, mode ->
                    val isSelected = mode == currentMode
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.03f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "trackSortOptionScale"
                    )
                    val rowBg = when {
                        focused -> FocusPillWhite
                        isSelected -> Color.White.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.11f)
                    }
                    val inkColor = if (focused) FocusInkDark else TextPrimary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .focusRequester(focusRequesters[idx])
                            .focusProperties {
                                up = focusRequesters[(idx - 1 + totalFocusItems) % totalFocusItems]
                                down = focusRequesters[(idx + 1) % totalFocusItems]
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .frostedGlass(shape = RoundedCornerShape(14.dp), color = rowBg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectMode(mode) }
                            )
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = stringResource(mode.labelRes),
                            color = inkColor,
                            fontSize = 16.sp,
                            fontWeight = if (focused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (focused) FocusInkDark else ApplePink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val cancelIdx = modes.size
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(focusRequesters[cancelIdx])
                        .focusProperties {
                            up = focusRequesters[(cancelIdx - 1 + totalFocusItems) % totalFocusItems]
                            down = focusRequesters[0]
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}

@Composable
private fun PlaylistSortOverlay(
    currentMode: PlaylistSortMode,
    onSelectMode: (PlaylistSortMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = PlaylistSortMode.entries
    val totalFocusItems = modes.size + 1
    val focusRequesters = remember { List(totalFocusItems) { FocusRequester() } }
    val selectedIdx = modes.indexOf(currentMode).coerceAtLeast(0)
    LaunchedEffect(Unit) {
        try {
            focusRequesters[selectedIdx].requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(460.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.sort_title),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.sort_subtitle),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modes.forEachIndexed { idx, mode ->
                    val isSelected = mode == currentMode
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.03f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "sortOptionScale"
                    )
                    val rowBg = when {
                        focused -> FocusPillWhite
                        isSelected -> Color.White.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.11f)
                    }
                    val inkColor = if (focused) FocusInkDark else TextPrimary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .focusRequester(focusRequesters[idx])
                            .focusProperties {
                                up = focusRequesters[(idx - 1 + totalFocusItems) % totalFocusItems]
                                down = focusRequesters[(idx + 1) % totalFocusItems]
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .frostedGlass(shape = RoundedCornerShape(14.dp), color = rowBg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectMode(mode) }
                            )
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = stringResource(mode.labelRes),
                            color = inkColor,
                            fontSize = 16.sp,
                            fontWeight = if (focused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (focused) FocusInkDark else ApplePink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val cancelIdx = modes.size
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(focusRequesters[cancelIdx])
                        .focusProperties {
                            up = focusRequesters[(cancelIdx - 1 + totalFocusItems) % totalFocusItems]
                            down = focusRequesters[0]
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}

@Composable
private fun AudioCaptureExplainOverlay(
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val continueFocusRequester = remember { FocusRequester() }
    val skipFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100L)
        try {
            continueFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(540.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ApplePink.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = ApplePink,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.viz_capture_explain_title),
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.viz_capture_explain_body),
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                TvActionButton(
                    text = stringResource(R.string.viz_capture_explain_skip),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(skipFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                            left = continueFocusRequester
                            right = continueFocusRequester
                        },
                    onClick = onSkip
                )
                TvActionButton(
                    text = stringResource(R.string.viz_capture_explain_continue),
                    primary = true,
                    modifier = Modifier
                        .focusRequester(continueFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                            left = skipFocusRequester
                            right = skipFocusRequester
                        },
                    onClick = onContinue
                )
            }
            }
        }
    }
}

@Composable
private fun SidebarModeOverlay(
    currentMode: SidebarMode,
    onSelectMode: (SidebarMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = SidebarMode.entries
    val totalFocusItems = modes.size + 1
    val focusRequesters = remember { List(totalFocusItems) { FocusRequester() } }
    val selectedIdx = modes.indexOf(currentMode).coerceAtLeast(0)
    LaunchedEffect(Unit) {
        delay(60L)
        try {
            focusRequesters[selectedIdx].requestFocus()
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(500.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(26.dp),
                    color = FrostedModalDark,
                    realBlur = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            CompositionLocalProvider(LocalHazeState provides null) {
            Text(
                text = stringResource(R.string.sidebar_mode_title),
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.sidebar_mode_subtitle),
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modes.forEachIndexed { idx, mode ->
                    val isSelected = mode == currentMode
                    var focused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.02f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "sidebarModeScale"
                    )
                    val rowBg = when {
                        focused -> FocusPillWhite
                        isSelected -> Color.White.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.11f)
                    }
                    val inkColor = if (focused) FocusInkDark else TextPrimary
                    val subColor = if (focused) Color(0xFF44444A) else TextSecondary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .focusRequester(focusRequesters[idx])
                            .focusProperties {
                                up = focusRequesters[(idx - 1 + totalFocusItems) % totalFocusItems]
                                down = focusRequesters[(idx + 1) % totalFocusItems]
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }
                            .frostedGlass(shape = RoundedCornerShape(14.dp), color = rowBg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectMode(mode) }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(mode.labelRes),
                                color = inkColor,
                                fontSize = 16.sp,
                                fontWeight = if (focused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(mode.descRes),
                                color = subColor,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (focused) FocusInkDark else ApplePink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val cancelIdx = modes.size
                TvActionButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    modifier = Modifier
                        .focusRequester(focusRequesters[cancelIdx])
                        .focusProperties {
                            up = focusRequesters[(cancelIdx - 1 + totalFocusItems) % totalFocusItems]
                            down = focusRequesters[0]
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
                    onClick = onDismiss
                )
            }
            }
        }
    }
}
