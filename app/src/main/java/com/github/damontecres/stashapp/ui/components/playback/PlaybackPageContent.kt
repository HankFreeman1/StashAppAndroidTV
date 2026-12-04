package com.github.damontecres.stashapp.ui.components.playback

import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.text.webvtt.WebvttParser
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberNextButtonState
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberPresentationState
import androidx.media3.ui.compose.state.rememberPreviousButtonState
import androidx.tv.material3.MaterialTheme
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Scale
import coil3.toBitmap
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.StashExoPlayer
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.VideoFilter
import com.github.damontecres.stashapp.data.room.PlaybackEffect
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.playback.PlaylistFragment
import com.github.damontecres.stashapp.playback.TrackActivityPlaybackListener
import com.github.damontecres.stashapp.playback.TrackSupport
import com.github.damontecres.stashapp.playback.TrackSupportReason
import com.github.damontecres.stashapp.playback.TrackType
import com.github.damontecres.stashapp.playback.TranscodeDecision
import com.github.damontecres.stashapp.playback.checkForSupport
import com.github.damontecres.stashapp.playback.maybeMuteAudio
import com.github.damontecres.stashapp.playback.switchToTranscode
import com.github.damontecres.stashapp.proto.PlaybackFinishBehavior
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.compat.detectTvDevice
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.DeleteDialog
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.image.DRAG_THROTTLE_DELAY
import com.github.damontecres.stashapp.ui.components.image.ImageFilterDialog
import com.github.damontecres.stashapp.ui.indexOfFirstOrNull
import com.github.damontecres.stashapp.ui.pages.SearchForDialog
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.ComposePager
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashClient
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.findActivity
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.launchDefault
import com.github.damontecres.stashapp.util.launchIO
import com.github.damontecres.stashapp.util.showSetRatingToast
import com.github.damontecres.stashapp.util.toLongMilliseconds
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import timber.log.Timber
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds

const val TAG = "PlaybackPageContent"

class PlaybackViewModel :
    ViewModel(),
    Player.Listener {
    private lateinit var server: StashServer
    private lateinit var exceptionHandler: CoroutineExceptionHandler
    private lateinit var uiConfig: ComposeUiConfig
    private var markersEnabled by Delegates.notNull<Boolean>()
    private var saveFilters = true
    private var videoFiltersEnabled = false

    private lateinit var player: Player
    private var trackActivity by Delegates.notNull<Boolean>()
    private var trackActivityListener: TrackActivityPlaybackListener? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state

    private val _info = MutableStateFlow(PlaybackInfo())
    val info: StateFlow<PlaybackInfo> = _info

    val subtitles = MutableStateFlow<List<Cue>>(emptyList())

    @kotlin.OptIn(FlowPreview::class)
    val videoFilter =
        state
            .map { it.videoFilter ?: VideoFilter() }
            .debounce(if (detectTvDevice) 500L else DRAG_THROTTLE_DELAY)
            .stateIn(viewModelScope, SharingStarted.Lazily, VideoFilter())

    fun init(
        server: StashServer,
        player: Player,
        trackActivity: Boolean,
        markersEnabled: Boolean,
        saveFilters: Boolean,
        videoFiltersEnabled: Boolean,
        uiConfig: ComposeUiConfig,
    ) {
        this.server = server
        this.player = player
        this.trackActivity = trackActivity
        this.markersEnabled = markersEnabled
        this.saveFilters = saveFilters
        this.videoFiltersEnabled = videoFiltersEnabled
        this.exceptionHandler = LoggingCoroutineExceptionHandler(server, viewModelScope)
        player.addListener(this)
        addCloseable { player.removeListener(this@PlaybackViewModel) }
        if (trackActivity) {
            addCloseable("tracking") {
                trackActivityListener?.let {
                    it.release(player.currentPosition)
                    StashExoPlayer.removeListener(it)
                }
            }
        }
    }

    private var sceneJob: Job = Job()

    fun changeScene(tag: PlaylistFragment.MediaItemTag) {
        sceneJob.cancelChildren()
        _state.update {
            PlaybackState(
                mediaItemTag = tag,
            )
        }

        if (trackActivity) {
            Timber.v(
                "Setting up activity tracking scene %s, removing=%s",
                tag.item.id,
                trackActivityListener?.scene?.id,
            )
            trackActivityListener?.apply {
                release()
                StashExoPlayer.removeListener(this)
            }
            tag.item.let {
                trackActivityListener =
                    TrackActivityPlaybackListener(
                        server = server,
                        scene = it,
                        getCurrentPosition = {
                            player.currentPosition
                        },
                    )
            }
            trackActivityListener?.let { StashExoPlayer.addListener(it) }
        }

        refreshScene(tag.item.id)

        if (videoFiltersEnabled) {
            updateVideoFilter(VideoFilter())
            if (saveFilters && videoFiltersEnabled) {
                viewModelScope.launch(sceneJob + StashCoroutineExceptionHandler() + Dispatchers.IO) {
                    val vf =
                        StashApplication
                            .getDatabase()
                            .playbackEffectsDao()
                            .getPlaybackEffect(server.url, tag.item.id, DataType.SCENE)
                    if (vf != null) {
                        Timber.d("Loaded VideoFilter for scene %s", tag.item.id)
                        _state.update {
                            if (it.mediaItemTag?.item?.id == tag.item.id) {
                                it.copy(videoFilter = vf.videoFilter)
                            } else {
                                it
                            }
                        }
                    }
                }
            }
        }

        // Fetch preview sprites
        viewModelScope.launch(sceneJob + StashCoroutineExceptionHandler() + Dispatchers.IO) {
            val context = StashApplication.getApplication()
            val imageLoader = SingletonImageLoader.get(context)
            if (tag.item.spriteUrl.isNotNullOrBlank() && tag.item.vttUrl.isNotNullOrBlank()) {
                val request =
                    ImageRequest
                        .Builder(context)
                        .data(tag.item.spriteUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .scale(Scale.FILL)
                        .build()
                val result = imageLoader.enqueue(request).job.await()
                val sheet = result.image
                if (sheet != null) {
                    val spriteImageLoaded = fetchSprites(tag.item.id, tag.item.vttUrl)
                    // Keyed by the URL the previews use, which is built from the VTT rather than spriteUrl
                    spriteImageLoaded.map { it.url }.distinct().singleOrNull()?.let {
                        SpriteSheetCache.put(it, sheet.toBitmap().asImageBitmap())
                    }
                    _state.update {
                        if (it.mediaItemTag?.item?.id == tag.item.id) {
                            it.copy(spriteImageLoaded = spriteImageLoaded)
                        } else {
                            it
                        }
                    }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun fetchSprites(
        sceneId: String,
        vttUrl: String,
    ): List<SpriteData> =
        withContext(Dispatchers.Default) {
            val res =
                withContext(Dispatchers.IO) {
                    server.okHttpClient
                        .newCall(
                            Request.Builder().url(vttUrl).build(),
                        ).execute()
                }
            if (res.isSuccessful) {
                res.body.use {
                    it?.bytes()?.let {
                        try {
                            val baseUrl = StashClient.getServerRoot(server.url)
                            val regex = Regex("(\\w+\\.\\w+)#xywh=(\\d+),(\\d+),(\\d+),(\\d+)")
                            val spriteData = mutableListOf<SpriteData>()
                            WebvttParser().parse(it, SubtitleParser.OutputOptions.allCues()) {
                                val start = it.startTimeUs.microseconds
                                val end = it.endTimeUs.microseconds
                                it.cues.firstOrNull()?.text?.let { cue ->
                                    val m = regex.matchEntire(cue)
                                    if (m != null) {
                                        val url = "$baseUrl/scene/${m.groupValues[1]}"
                                        val x = m.groupValues[2].toInt()
                                        val y = m.groupValues[3].toInt()
                                        val w = m.groupValues[4].toInt()
                                        val h = m.groupValues[5].toInt()
                                        val sprite =
                                            SpriteData(
                                                start = start,
                                                end = end,
                                                url = url,
                                                x = x,
                                                y = y,
                                                w = w,
                                                h = h,
                                            )
//                                        Log.v(TAG, "sprite=$sprite")
                                        spriteData.add(sprite)
                                    }
                                }
                            }
                            return@withContext spriteData
                        } catch (ex: Exception) {
                            Timber.w(ex, "Error parsing sprites for %s", sceneId)
                            return@withContext emptyList()
                        }
                    }
                    emptyList()
                }
            } else {
                Timber.d("No sprites for %s", sceneId)
                return@withContext emptyList()
            }
        }

    private fun refreshScene(sceneId: String) {
        // Fetch o-count & markers
        viewModelScope.launch(sceneJob + exceptionHandler) {
            val queryEngine = QueryEngine(server)
            val scene = queryEngine.getScene(sceneId)
            if (scene != null) {
                val markers =
                    if (markersEnabled) {
                        scene.scene_markers
                            .sortedBy { it.seconds }
                            .map(::BasicMarker)
                    } else {
                        emptyList()
                    }
                val performers =
                    if (scene.performers.isNotEmpty()) {
                        queryEngine.findPerformers(performerIds = scene.performers.map { it.id })
                    } else {
                        emptyList()
                    }
                _state.update {
                    if (it.mediaItemTag?.item?.id == sceneId) {
                        it.copy(
                            scene = scene,
                            oCount = scene.o_counter ?: 0,
                            rating100 = scene.rating100 ?: 0,
                            markers = markers,
                            performers = performers,
                        )
                    } else {
                        it
                    }
                }
            }
        }
    }

    fun addMarker(
        position: Long,
        tagId: String,
    ) {
        state.value.mediaItemTag?.let {
            viewModelScope.launch(exceptionHandler) {
                val mutationEngine = MutationEngine(server)
                val newMarker = mutationEngine.createMarker(it.item.id, position, tagId)
                if (newMarker != null) {
                    // Refresh markers
                    refreshScene(it.item.id)
                    Toast
                        .makeText(
                            StashApplication.getApplication(),
                            "Created marker at ${position.milliseconds}",
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }
        }
    }

    fun incrementOCount(sceneId: String) {
        viewModelScope.launchIO(exceptionHandler) {
            val mutationEngine = MutationEngine(server)
            val result = mutationEngine.incrementOCounter(sceneId).count
            _state.update { it.copy(oCount = result) }
        }
    }

    fun updateVideoFilter(newFilter: VideoFilter?) {
        _state.update { it.copy(videoFilter = newFilter) }
    }

    fun saveVideoFilter() {
        state.value.mediaItemTag?.item?.let {
            viewModelScope.launchIO(StashCoroutineExceptionHandler(autoToast = true)) {
                val vf = state.value.videoFilter
                if (vf != null) {
                    StashApplication
                        .getDatabase()
                        .playbackEffectsDao()
                        .insert(PlaybackEffect(server.url, it.id, DataType.SCENE, vf))
                    Timber.d("Saved VideoFilter for scene %s", it.id)
                    withContext(Dispatchers.Main) {
                        Toast
                            .makeText(
                                StashApplication.getApplication(),
                                "Saved",
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                }
            }
        }
    }

    fun deleteScene(
        deleteFiles: Boolean,
        deleteGenerated: Boolean,
        onDeleted: (Boolean) -> Unit,
    ) {
        state.value.mediaItemTag?.let { tag ->
            viewModelScope.launch(exceptionHandler) {
                val mutationEngine = MutationEngine(server)
                val success = mutationEngine.deleteScene(tag.item.id, deleteFiles, deleteGenerated)
                onDeleted(success)
            }
        }
    }

    fun updateRating(
        sceneId: String,
        rating100: Int,
    ) {
        viewModelScope.launch(exceptionHandler) {
            val newRating =
                MutationEngine(server).setRating(sceneId, rating100)?.rating100 ?: 0
            _state.update { it.copy(rating100 = newRating) }
            showSetRatingToast(StashApplication.getApplication(), newRating)
        }
    }

    override fun onCues(cueGroup: CueGroup) {
        subtitles.update { cueGroup.cues }
    }

    override fun onTracksChanged(tracks: Tracks) {
        viewModelScope.launchDefault {
            val trackInfo = checkForSupport(tracks)
            val audioTracks =
                trackInfo
                    .filter { it.type == TrackType.AUDIO && it.supported == TrackSupportReason.HANDLED }
            val audioIndex = audioTracks.indexOfFirstOrNull { it.selected }
            val audioOptions =
                audioTracks.map { it.labels.joinToString(", ").ifBlank { "Default" } }
            val captions =
                trackInfo.filter { it.type == TrackType.TEXT && it.supported == TrackSupportReason.HANDLED }
            _info.update {
                it.copy(
                    currentTracks = trackInfo,
                    captions = captions,
                    audioIndex = audioIndex,
                    audioOptions = audioOptions,
                )
            }

            val captionsByDefault =
                uiConfig.preferences.interfacePreferences.captionsByDefault
            if (captionsByDefault && captions.isNotEmpty() && info.value.sceneSubtitlesActivated != state.value.scene?.id) {
                // Captions will be empty when transitioning to new media item
                // Only want to activate subtitles once in case the user turns them off
                val sceneSubtitlesActivated = state.value.scene?.id
                val languageCode = Locale.getDefault().language
                val subtitleIndex =
                    captions.indexOfFirstOrNull { it.format.language == languageCode }?.let {
                        Timber.v("Found default subtitle track for $languageCode: $it")
                        withContext(Dispatchers.Main) {
                            if (toggleSubtitles(player, null, it)) {
                                it
                            } else {
                                null
                            }
                        }
                    }
                _info.update {
                    it.copy(
                        sceneSubtitlesActivated = sceneSubtitlesActivated,
                        subtitleIndex = subtitleIndex,
                    )
                }
            }
        }
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        _info.update { PlaybackInfo(currentPlaylistIndex = player.currentMediaItemIndex) }
        if (mediaItem != null) {
            changeScene(mediaItem.localConfiguration!!.tag as PlaylistFragment.MediaItemTag)
        }
    }

    fun toggleCaptions(index: Int) {
        if (toggleSubtitles(player, info.value.subtitleIndex, index)) {
            _info.update { it.copy(subtitleIndex = index) }
        } else {
            _info.update { it.copy(subtitleIndex = null) }
            subtitles.value = emptyList()
        }
    }

    fun toggleAudion(index: Int) {
        val audioIndex =
            if (toggleAudio(player, info.value.audioIndex, index)) {
                index
            } else {
                null
            }
        _info.update { it.copy(audioIndex = audioIndex) }
    }
}

val playbackScaleOptions =
    mapOf(
        ContentScale.Fit to "Fit",
        ContentScale.None to "None",
        ContentScale.Crop to "Crop",
//        ContentScale.Inside to "Inside",
        ContentScale.FillBounds to "Fill",
        ContentScale.FillWidth to "Fill Width",
        ContentScale.FillHeight to "Fill Height",
    )

data class SpriteData(
    val start: Duration,
    val end: Duration,
    val url: String,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
)

data class PlaybackState(
    val mediaItemTag: PlaylistFragment.MediaItemTag? = null,
    val markers: List<BasicMarker> = emptyList(),
    val performers: List<PerformerData> = emptyList(),
    val oCount: Int = 0,
    val rating100: Int = 0,
    val scene: FullSceneData? = null,
    val videoFilter: VideoFilter? = null,
    val spriteImageLoaded: List<SpriteData> = emptyList(),
)

data class PlaybackInfo(
    val currentPlaylistIndex: Int = 0,
    val currentTracks: List<TrackSupport> = emptyList(),
    val captions: List<TrackSupport> = emptyList(),
    val subtitleIndex: Int? = null,
    val sceneSubtitlesActivated: String? = null,
    val audioIndex: Int? = null,
    val audioOptions: List<String> = emptyList(),
)

@OptIn(UnstableApi::class)
@Composable
fun PlaybackPageContent(
    server: StashServer,
    player: Player,
    playlist: List<MediaItem>,
    startIndex: Int,
    uiConfig: ComposeUiConfig,
    markersEnabled: Boolean,
    playlistPager: ComposePager<StashData>?,
    onClickPlaylistItem: ((Int) -> Unit)?,
    itemOnClick: ItemOnClicker<Any>,
    modifier: Modifier = Modifier,
    controlsEnabled: Boolean = true,
    viewModel: PlaybackViewModel = viewModel(),
    startPosition: Long = C.TIME_UNSET,
) {
    var savedStartPosition by rememberSaveable(startPosition) { mutableLongStateOf(startPosition) }
    var currentPlaylistIndex by rememberSaveable(startIndex) { mutableIntStateOf(startIndex) }
    if (playlist.isEmpty() || playlist.size <= currentPlaylistIndex) {
        return
    }

    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager
    val state by viewModel.state.collectAsState()
    val currentScene = state.mediaItemTag
    val markers = state.markers
    val oCount = state.oCount
    val rating100 = state.rating100
    val spriteImageLoaded = state.spriteImageLoaded
    val scene = state.scene
    val performers = state.performers

    val info by viewModel.info.collectAsState()
    val subtitles by viewModel.subtitles.collectAsState()
    val videoFilter by viewModel.videoFilter.collectAsState()
    val currentTracks = info.currentTracks
    val captions = info.captions
    val subtitleIndex = info.subtitleIndex
    val audioIndex = info.audioIndex
    val audioOptions = info.audioOptions

    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var showSceneDetails by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // The scene a hold-back delete countdown is for, as id to title
    var fastDeleteScene by remember { mutableStateOf<Pair<String, String>?>(null) }

    AmbientPlayerListener(player)

    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            savedStartPosition = player.currentPosition
            currentPlaylistIndex = player.currentMediaItemIndex
            StashExoPlayer.releasePlayer()
        }
    }

    var showPlaylist by remember { mutableStateOf(false) }
    var contentScale by remember { mutableStateOf(ContentScale.Fit) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var repeatOneEnabled by remember { mutableStateOf(false) }
    var showThumbnail by remember { mutableStateOf(false) }
    // Set while advancing to the next item, where the player still reports the outgoing scene
    var pendingThumbnailUrl by remember { mutableStateOf<String?>(null) }
    // The thumbnail that finished loading and when (0 if it failed), so the video waits until it has been seen
    var thumbnailLoad by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var showRepeatIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(showRepeatIndicator) {
        if (showRepeatIndicator) {
            delay(1500)
            showRepeatIndicator = false
        }
    }
    var remainingMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            val dur = player.duration
            if (dur != C.TIME_UNSET && dur > 0) {
                durationMs = dur
                remainingMs = (dur - player.currentPosition).coerceAtLeast(0L)
            } else {
                durationMs = 0L
                remainingMs = 0L
            }
            delay(500)
        }
    }
    var progressPercent by remember { mutableFloatStateOf(0f) }
    var bufferPercent by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            val dur = player.duration
            if (dur != C.TIME_UNSET && dur > 0) {
                progressPercent = player.currentPosition.toFloat() / dur.toFloat()
                bufferPercent = player.bufferedPosition.toFloat() / dur.toFloat()
            } else {
                progressPercent = 0f
                bufferPercent = 0f
            }
            delay(500)
        }
    }
    val videoExtensions = remember { setOf("mp4", "mkv", "avi", "mov", "wmv", "m4v", "webm", "ts", "flv") }
    val displayTitle = remember(currentScene) {
        val title = currentScene?.item?.title?.let { t ->
            val ext = t.substringAfterLast('.', "").lowercase()
            if (ext in videoExtensions) t.substringBeforeLast('.') else t
        } ?: ""
        val tags = currentScene?.item?.tags?.joinToString(", ") ?: ""
        listOf(title, tags).filter { it.isNotEmpty() }.joinToString(", ")
    }
    var skipPreviewProgress by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(skipPreviewProgress) {
        if (skipPreviewProgress >= 0f) {
            delay(1500)
            skipPreviewProgress = -1f
        }
    }
    LaunchedEffect(playbackSpeed) { player.setPlaybackSpeed(playbackSpeed) }

    val presentationState = rememberPresentationState(player)
    val videoSizeDp = rememberTrackCorrectedVideoSize(player, presentationState.videoSizeDp)
    val scaledModifier =
        Modifier.resizeWithContentScale(contentScale, videoSizeDp)

    var createMarkerPosition by remember { mutableLongStateOf(-1L) }
    var playingBeforeDialog by remember { mutableStateOf(false) }

    var showDebugInfo by remember {
        mutableStateOf(
            uiConfig.preferences.playbackPreferences.showDebugInfo,
        )
    }
    val showSkipProgress = uiConfig.preferences.interfacePreferences.showProgressWhenSkipping
    val skipWithLeftRight = uiConfig.preferences.playbackPreferences.dpadSkipping
    // Enabled if the preference is enabled and playing a playlist of markers
    val nextWithUpDown =
        remember {
            playlistPager != null &&
                playlistPager.size > 1 &&
                uiConfig.preferences.interfacePreferences.useUpDownPreviousNext
        }
    val useVideoFilters = uiConfig.preferences.playbackPreferences.videoFiltersEnabled

    val controllerViewState =
        remember {
            ControllerViewState(
                uiConfig.preferences.playbackPreferences.controllerTimeoutMs,
                controlsEnabled,
            )
        }.also {
            LaunchedEffect(it) {
                it.observe()
            }
        }

    val retryMediaItemIds = remember { mutableSetOf<String>() }

    val isMarkerPlaylist = playlistPager?.filter?.dataType == DataType.MARKER

    val isTvDevice = isTvDevice

    var videoDecoder by remember { mutableStateOf<String?>(null) }
    var audioDecoder by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.init(
            server,
            player,
            uiConfig.preferences.playbackPreferences.savePlayHistory &&
                server.serverPreferences.trackActivity &&
                !isMarkerPlaylist,
            markersEnabled,
            uiConfig.persistVideoFilters,
            useVideoFilters,
            uiConfig,
        )
        viewModel.changeScene(playlist[currentPlaylistIndex].localConfiguration!!.tag as PlaylistFragment.MediaItemTag)
        maybeMuteAudio(uiConfig.preferences, false, player)
        // currentPlaylistIndex starts out as startIndex but survives a stop, so resuming picks up
        // on the item that was playing rather than restarting the playlist
        player.setMediaItems(playlist, currentPlaylistIndex, savedStartPosition)
        if (playlistPager == null) {
            player.setupFinishedBehavior(
                uiConfig.preferences.playbackPreferences.playbackFinishBehavior,
                navigationManager,
            ) {
                controllerViewState.showControls()
            }
        }
        StashExoPlayer.addListener(
            StashAnalyticsListener { audio, video ->
                audioDecoder = audio
                videoDecoder = video
            },
        )
        StashExoPlayer.addListener(
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    Timber.e(
                        error,
                        "PlaybackException on scene %s, errorCode=%s",
                        currentScene?.item?.id,
                        error.errorCode,
                    )
                    val showError =
                        when (error.errorCode) {
                            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                            PlaybackException.ERROR_CODE_DECODING_FAILED,
                            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                            PlaybackException.ERROR_CODE_AUDIO_TRACK_OFFLOAD_INIT_FAILED,
                            -> {
                                val current = player.currentMediaItem
                                val currentPosition = player.currentMediaItemIndex
                                if (current != null) {
                                    val tag =
                                        (current.localConfiguration!!.tag as PlaylistFragment.MediaItemTag)
                                    val id = tag.item.id
                                    val isTranscodingOrDirect =
                                        tag.streamDecision.transcodeDecision == TranscodeDecision.Transcode ||
                                            tag.streamDecision.transcodeDecision is TranscodeDecision.ForcedTranscode ||
                                            tag.streamDecision.transcodeDecision is TranscodeDecision.ForcedDirectPlay
                                    if (id !in retryMediaItemIds && !isTranscodingOrDirect) {
                                        retryMediaItemIds.add(id)
                                        val newMediaItem =
                                            switchToTranscode(
                                                context,
                                                current,
                                                uiConfig.preferences.playbackPreferences,
                                            )
                                        if (newMediaItem == null) {
                                            Timber.w("No transcoded stream to fall back to for scene %s", id)
                                            true
                                        } else {
                                            val newTag =
                                                newMediaItem.localConfiguration!!.tag as PlaylistFragment.MediaItemTag
                                            Timber.d(
                                                "Using new transcoding media item: ${newTag.streamDecision}",
                                            )
                                            // Resume where it failed, not where playback started
                                            val resumePosition = player.currentPosition
                                            viewModel.changeScene(newTag)
                                            player.replaceMediaItem(currentPosition, newMediaItem)
                                            player.prepare()
                                            player.seekTo(resumePosition)
                                            player.play()
                                            false
                                        }
                                    } else {
                                        true
                                    }
                                } else {
                                    Timber.w(
                                        "No current media item, cannot fallback to transcoding",
                                    )
                                    true
                                }
                            }

                            else -> {
                                true
                            }
                        }
                    if (showError) {
                        // Otherwise the player stays stopped after an error, so every later video in the playlist
                        // fails too. Retry once from the same spot, then move on to the next video.
                        val id =
                            (player.currentMediaItem?.localConfiguration?.tag as? PlaylistFragment.MediaItemTag)
                                ?.item
                                ?.id
                        val message =
                            if (id != null && id != retriedSceneId) {
                                retriedSceneId = id
                                Timber.i("Retrying scene %s after playback error", id)
                                player.prepare()
                                player.play()
                                "Play error, retrying"
                            } else if (player.repeatMode != Player.REPEAT_MODE_ONE && player.hasNextMediaItem()) {
                                Timber.i("Skipping scene %s after repeated playback error", id)
                                player.seekToNextMediaItem()
                                player.prepare()
                                player.play()
                                "Play error, skipping to the next video"
                            } else {
                                "Play error"
                            }
                        Toast
                            .makeText(
                                context,
                                "$message: ${error.localizedMessage}",
                                Toast.LENGTH_LONG,
                            ).show()
                    }
                }

                // Scene that was already retried after an error, cleared once playback recovers
                private var retriedSceneId: String? = null

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) retriedSceneId = null
                }
            },
        )

        player.prepare()
        if (useVideoFilters) {
            Timber.d("Enabling video effects")
            (player as? ExoPlayer)?.setVideoEffects(emptyList())
        }
    }

    val windowInsetsController =
        remember {
            context
                .findActivity()
                ?.let { WindowCompat.getInsetsController(it.window, it.window.decorView) }
        }

    if (isNotTvDevice && windowInsetsController != null && controllerViewState.controlsEnabled) {
        if (controllerViewState.controlsVisible) {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        } else {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    var skipIndicatorDuration by remember { mutableLongStateOf(0L) }
    LaunchedEffect(controllerViewState.controlsVisible) {
        // If controller shows/hides, immediately cancel the skip indicator
        skipIndicatorDuration = 0L
    }
    var skipPosition by remember { mutableLongStateOf(0L) }
    val updateSkipIndicator = { delta: Long ->
        if ((skipIndicatorDuration > 0 && delta < 0) || (skipIndicatorDuration < 0 && delta > 0)) {
            skipIndicatorDuration = 0
        }
        skipIndicatorDuration += delta
        skipPosition = player.currentPosition
    }
    val scope = rememberCoroutineScope()
    DisposableEffect(player) {
        var hideJob: Job? = null

        fun resumeAndHide() {
            hideJob?.cancel()
            hideJob =
                scope.launch {
                    val url =
                        (player.currentMediaItem?.localConfiguration?.tag as? PlaylistFragment.MediaItemTag)
                            ?.item
                            ?.screenshotUrl
                    if (url != null) {
                        // Show the thumbnail for at least a second once it has actually appeared, but don't let
                        // a slow or broken image hold up the video
                        val loadedAt =
                            withTimeoutOrNull(THUMBNAIL_LOAD_TIMEOUT_MS) {
                                snapshotFlow { thumbnailLoad }.filterNotNull().first { it.first == url }.second
                            }
                        if (loadedAt != null && loadedAt > 0) {
                            val remaining = loadedAt + THUMBNAIL_MIN_SHOW_MS - System.currentTimeMillis()
                            if (remaining > 0) delay(remaining)
                        }
                    }
                    showThumbnail = false
                    pendingThumbnailUrl = null
                    player.play()
                }
        }

        val listener =
            object : Player.Listener {
                // With pauseAtEndOfMediaItems the player stops before advancing, which is the only
                // point where the thumbnail can be raised while the surface still holds the current
                // video. Reacting to onMediaItemTransition is too late: the next item has already
                // rendered into the SurfaceView by the time the callback reaches the main thread.
                override fun onPlayWhenReadyChanged(
                    playWhenReady: Boolean,
                    reason: Int,
                ) {
                    if (reason != Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) return
                    if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                        player.seekTo(0)
                        player.play()
                        return
                    }
                    if (!player.hasNextMediaItem()) return
                    hideJob?.cancel()
                    // Read the incoming scene straight off the player so the correct thumbnail is
                    // shown right away rather than the outgoing one until currentScene catches up
                    val nextIndex = player.nextMediaItemIndex
                    if (nextIndex != C.INDEX_UNSET) {
                        pendingThumbnailUrl =
                            (player.getMediaItemAt(nextIndex).localConfiguration?.tag as? PlaylistFragment.MediaItemTag)
                                ?.item
                                ?.screenshotUrl
                    }
                    showThumbnail = true
                    scope.launch {
                        // Wait for the frame that draws the thumbnail to be composed and dispatched
                        // before letting the player move on
                        withFrameNanos { }
                        withFrameNanos { }
                        player.seekToNextMediaItem()
                    }
                }

                override fun onMediaItemTransition(
                    mediaItem: MediaItem?,
                    reason: Int,
                ) {
                    if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) return
                    hideJob?.cancel()
                    showThumbnail = true
                    player.pause()
                    if (player.playbackState == Player.STATE_READY) {
                        resumeAndHide()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY && showThumbnail) {
                        resumeAndHide()
                    }
                }
            }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            (player as? ExoPlayer)?.setPauseAtEndOfMediaItems(false)
        }
    }
    // Repeat-one loops seamlessly and must not be interrupted by the end-of-item pause
    LaunchedEffect(repeatOneEnabled) {
        (player as? ExoPlayer)?.setPauseAtEndOfMediaItems(!repeatOneEnabled)
    }
    val playPauseState = rememberPlayPauseButtonState(player)
    val previousState = rememberPreviousButtonState(player)
    val nextState = rememberNextButtonState(player)
    val seekBarState = rememberSeekBarState(player, scope)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.tryRequestFocus()
    }
    val density = LocalDensity.current
    val skipPreviewYOffset = remember(density) { with(density) { 200.dp.toPx().toInt() } }
    // Deletes the current scene, then moves on to the next one or goes back if there isn't one
    val deleteCurrentScene by rememberUpdatedState {
        deleteFiles: Boolean, deleteGenerated: Boolean, resume: Boolean, deletedTitle: String? ->
        player.stop()
        viewModel.deleteScene(deleteFiles, deleteGenerated) { success ->
            if (success) {
                deletedTitle?.let { Toast.makeText(context, "Deleted $it", Toast.LENGTH_SHORT).show() }
                if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    if (resume) player.play()
                } else {
                    navigationManager.goBack()
                }
            } else {
                Toast.makeText(context, "Failed to delete scene", Toast.LENGTH_SHORT).show()
                player.prepare()
                if (resume) player.play()
            }
        }
    }
    val latestScene by rememberUpdatedState(currentScene)
    val playbackKeyHandler =
        remember {
            PlaybackKeyHandler(
                isTvDevice = isTvDevice,
                player = player,
                controlsEnabled = controlsEnabled,
                skipWithLeftRight = skipWithLeftRight,
                nextWithUpDown = nextWithUpDown,
                controllerViewState = controllerViewState,
                updateSkipIndicator = updateSkipIndicator,
                scope = scope,
                onWillSeekToNext = {
                    player.pause()
                    showThumbnail = true
                },
                onWillSeekToPrevious = {
                    player.pause()
                    showThumbnail = true
                },
                onLongPressEnter = {
                    repeatOneEnabled = !repeatOneEnabled
                    player.repeatMode =
                        if (repeatOneEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    showRepeatIndicator = true
                },
                onSmallJumpComplete = { position ->
                    val dur = player.duration
                    if (dur > 0) {
                        skipPreviewProgress = position.toFloat() / dur.toFloat()
                    }
                },
                onFastDeleteStart = {
                    fastDeleteScene = latestScene?.let { it.item.id to (it.item.title?.ifBlank { null } ?: it.item.id) }
                },
                onFastDeleteCancel = { fastDeleteScene = null },
                onFastDeleteComplete = {
                    val target = fastDeleteScene
                    fastDeleteScene = null
                    if (target != null) {
                        // In case the video ended and the next one started during the countdown
                        if (latestScene?.item?.id == target.first) {
                            deleteCurrentScene(true, true, player.isPlaying, target.second)
                        } else {
                            Toast.makeText(context, "The video changed, nothing was deleted", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )
        }
    val mobileTouchGesturesEnabled = isNotTvDevice && uiConfig.preferences.playbackPreferences.mobileTouchGestures

    Box(
        modifier
            .background(Color.Black)
            .onKeyEvent(playbackKeyHandler::onKeyEvent)
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        if (mobileTouchGesturesEnabled) {
            PlayerSurface(
                player = player,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                modifier =
                    scaledModifier.then(
                        rememberMobileGestureModifier(
                            player = player,
                            controllerViewState = controllerViewState,
                            updateSkipIndicator = updateSkipIndicator,
                        ),
                    ),
            )
        } else {
            PlayerSurface(
                player = player,
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                modifier =
                    scaledModifier.clickable(
                        enabled = !isTvDevice,
                        indication = null,
                        interactionSource = null,
                    ) {
                        controllerViewState.toggleControls()
                    },
            )
        }
        if (presentationState.coverSurface) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black),
            )
        }
        if (showThumbnail) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black),
            ) {
                (pendingThumbnailUrl ?: currentScene?.item?.screenshotUrl)?.let { url ->
                    AsyncImage(
                        onSuccess = { thumbnailLoad = url to System.currentTimeMillis() },
                        onError = { thumbnailLoad = url to 0L },
                        model =
                            ImageRequest
                                .Builder(context)
                                .data(url)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        imageLoader = SingletonImageLoader.get(context),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (!controllerViewState.controlsVisible && skipPreviewProgress >= 0f && spriteImageLoaded.isNotEmpty()) {
            SeekPreviewImage(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .offsetByPercent(
                            xPercentage = skipPreviewProgress,
                            yOffset = skipPreviewYOffset,
                        ),
                imageLoader = SingletonImageLoader.get(context),
                duration = player.duration,
                seekProgress = skipPreviewProgress,
                spriteData = spriteImageLoaded,
            )
        }
        if (!controllerViewState.controlsVisible && skipIndicatorDuration != 0L) {
            SkipIndicator(
                durationMs = skipIndicatorDuration,
                onFinish = {
                    skipIndicatorDuration = 0L
                },
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 70.dp),
            )
        }

        if (!controllerViewState.controlsVisible && subtitleIndex != null && skipIndicatorDuration == 0L) {
            AndroidView(
                factory = {
                    SubtitleView(context).apply {
                        setUserDefaultStyle()
                        setUserDefaultTextSize()
                    }
                },
                update = {
                    it.setCues(subtitles)
                },
                onReset = {
                    it.setCues(null)
                },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Transparent),
            )
        }

        if (showRepeatIndicator) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (repeatOneEnabled) R.drawable.baseline_repeat_one_24
                        else R.drawable.baseline_repeat_24,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = Color.White.copy(alpha = 0.7f),
                )
            }
        }

        if (!controllerViewState.controlsVisible && (repeatOneEnabled || remainingMs > 0L)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp, end = 20.dp)
                    .heightIn(min = 16.dp),
            ) {
                if (repeatOneEnabled) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(16.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_repeat_one_24),
                            contentDescription = null,
                            tint = Color.Black.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(16.dp)
                                .blur(6.dp, BlurredEdgeTreatment.Unbounded),
                        )
                        Icon(
                            painter = painterResource(R.drawable.baseline_repeat_one_24),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (remainingMs > 0L) {
                    Text(
                        text = "-${formatPlaybackTime(remainingMs)} / ${formatPlaybackTime(durationMs)}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.7f),
                                offset = Offset(0f, 0f),
                                blurRadius = 6f,
                            ),
                        ),
                    )
                }
            }
        }

        if (!controllerViewState.controlsVisible && displayTitle.isNotEmpty()) {
            Text(
                text = displayTitle,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.7f),
                        offset = Offset(0f, 0f),
                        blurRadius = 6f,
                    ),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 16.dp, start = 20.dp),
            )
        }

        if (!controllerViewState.controlsVisible && progressPercent > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .height(3.dp)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(bufferPercent)
                        .background(MaterialTheme.colorScheme.border.copy(alpha = 0.5f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressPercent)
                        .background(MaterialTheme.colorScheme.border),
                )
            }
        }

        currentScene?.let {
            AnimatedVisibility(
                controllerViewState.controlsVisible,
                Modifier,
                slideInVertically { it },
                slideOutVertically { it },
            ) {
                PlaybackOverlay(
                    modifier =
                        Modifier
                            .padding(WindowInsets.systemBars.asPaddingValues())
                            .fillMaxSize()
                            .background(Color.Transparent),
                    uiConfig = uiConfig,
                    scene = currentScene.item,
                    tracks = currentTracks,
                    captions = captions,
                    markers = markers,
                    streamDecision = currentScene.streamDecision,
                    oCounter = oCount,
                    playerControls = PlayerControlsImpl(player, onWillSeekToNext = {
                        player.pause()
                        showThumbnail = true
                    }),
                    onPlaybackActionClick = {
                        when (it) {
                            PlaybackAction.CreateMarker -> {
                                if (markersEnabled) {
                                    playingBeforeDialog = player.isPlaying
                                    player.pause()
                                    controllerViewState.hideControls()
                                    createMarkerPosition = player.currentPosition
                                }
                            }

                            PlaybackAction.OCount -> {
                                viewModel.incrementOCount(currentScene.item.id)
                            }

                            PlaybackAction.ShowDebug -> {
                                showDebugInfo = !showDebugInfo
                            }

                            PlaybackAction.ShowVideoFilterDialog -> {
                                showFilterDialog = true
                            }

                            PlaybackAction.ShowPlaylist -> {
                                if (playlistPager != null && playlistPager.size > 1) {
                                    showPlaylist = true
                                    controllerViewState.hideControls()
                                }
                            }

                            is PlaybackAction.ToggleCaptions -> {
                                viewModel.toggleCaptions(it.index)
                                controllerViewState.hideControls()
                            }

                            is PlaybackAction.PlaybackSpeed -> {
                                playbackSpeed = it.value
                            }

                            is PlaybackAction.Scale -> {
                                contentScale = it.scale
                            }

                            is PlaybackAction.ToggleAudio -> {
                                viewModel.toggleAudion(it.index)
                            }

                            PlaybackAction.ShowSceneDetails -> {
                                showSceneDetails = true
                            }

                            PlaybackAction.ToggleRepeatOne -> {
                                repeatOneEnabled = !repeatOneEnabled
                                player.repeatMode =
                                    if (repeatOneEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                            }

                            PlaybackAction.DeleteScene -> {
                                playingBeforeDialog = player.isPlaying
                                player.pause()
                                controllerViewState.hideControls()
                                showDeleteDialog = true
                            }
                        }
                    },
                    onSeekBarChange = seekBarState::onValueChange,
                    controllerViewState = controllerViewState,
                    showPlay = playPauseState.showPlay,
                    previousEnabled = previousState.isEnabled,
                    nextEnabled = nextState.isEnabled,
                    seekEnabled = seekBarState.isEnabled,
                    seekPreviewEnabled = !isMarkerPlaylist,
                    showDebugInfo = showDebugInfo,
                    moreButtonOptions =
                        MoreButtonOptions(
                            buildMap {
                                if (markersEnabled) {
                                    put("Create Marker", PlaybackAction.CreateMarker)
                                }
                                if (playlistPager != null && playlistPager.size > 1) {
                                    put("Show Playlist", PlaybackAction.ShowPlaylist)
                                }
                                if (useVideoFilters) {
                                    put("Set video filters", PlaybackAction.ShowVideoFilterDialog)
                                }
                                put("Details", PlaybackAction.ShowSceneDetails)
                            },
                        ),
                    subtitleIndex = subtitleIndex,
                    audioIndex = audioIndex,
                    audioOptions = audioOptions,
                    playbackSpeed = playbackSpeed,
                    scale = contentScale,
                    playlistInfo =
                        playlistPager?.let {
                            PlaylistInfo(
                                info.currentPlaylistIndex,
                                it.size,
                                player.mediaItemCount,
                            )
                        },
                    videoDecoder = videoDecoder,
                    audioDecoder = audioDecoder,
                    spriteData = spriteImageLoaded,
                    repeatOneEnabled = repeatOneEnabled,
                )
            }
        }
        fastDeleteScene?.let { (_, title) ->
            FastDeleteCountdown(
                title = title,
                durationMs = FAST_DELETE_COUNTDOWN_MS,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        val dismiss = {
            createMarkerPosition = -1
            if (playingBeforeDialog) {
                player.play()
            }
        }
        SearchForDialog(
            show = markersEnabled && createMarkerPosition >= 0,
            uiConfig = uiConfig,
            dataType = DataType.TAG,
            onItemClick = { item ->
                viewModel.addMarker(createMarkerPosition, item.id)
                dismiss.invoke()
            },
            onDismissRequest = dismiss,
            dialogTitle = "Create marker at ${createMarkerPosition.milliseconds}?",
            dismissOnClick = false,
        )
        if (showDeleteDialog && currentScene != null) {
            DeleteDialog(
                onDeleteConfirm = { deleteFiles, deleteGenerated ->
                    showDeleteDialog = false
                    deleteCurrentScene(deleteFiles, deleteGenerated, playingBeforeDialog, null)
                },
                onDismissRequest = {
                    showDeleteDialog = false
                    if (playingBeforeDialog) player.play()
                },
                dataType = DataType.SCENE,
                name = currentScene.item.title ?: currentScene.item.id,
                files = emptyList(),
                deleteFilesLabelRes = R.string.stashapp_actions_delete_file_and_funscript,
                initialDeleteFiles = true,
                focusDeleteButton = true,
            )
        }
        if (playlistPager != null && onClickPlaylistItem != null) {
            PlaylistListDialog(
                show = showPlaylist,
                onDismiss = { showPlaylist = false },
                player = player,
                pager = playlistPager,
                onClickPlaylistItem = onClickPlaylistItem,
                modifier = Modifier,
            )
        }
        if (useVideoFilters) {
            LaunchedEffect(videoFilter) {
                val effectList = videoFilter.createEffectList()
                Timber.d("Applying %s effects", effectList.size)
                (player as? ExoPlayer)?.setVideoEffects(effectList)
            }
            AnimatedVisibility(showFilterDialog) {
                ImageFilterDialog(
                    filter = videoFilter,
                    showVideoOptions = true,
                    showSaveGalleryButton = false,
                    uiConfig = uiConfig,
                    onChange = viewModel::updateVideoFilter,
                    onClickSave = viewModel::saveVideoFilter,
                    onClickSaveGallery = {},
                    onDismissRequest = {
                        showFilterDialog = false
                    },
                )
            }
        }
        AnimatedVisibility(showSceneDetails && scene != null) {
            LaunchedEffect(Unit) {
                playingBeforeDialog = player.isPlaying
                player.pause()
                controllerViewState.hideControls()
            }
            scene?.let { scene ->
                Dialog(
                    onDismissRequest = {
                        showSceneDetails = false
                        if (playingBeforeDialog) {
                            player.play()
                        }
                    },
                    properties = DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    SceneDetailsOverlay(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = .75f)),
                        server = server,
                        scene = scene,
                        performers = performers,
                        uiConfig = uiConfig,
                        itemOnClick = itemOnClick,
                        rating100 = rating100,
                        onRatingChange = { viewModel.updateRating(scene.id, it) },
                    )
                }
            }
        }
    }
}

fun Player.setupFinishedBehavior(
    finishedBehavior: PlaybackFinishBehavior,
    navigationManager: NavigationManager,
    showController: () -> Unit,
) {
    when (finishedBehavior) {
        PlaybackFinishBehavior.REPEAT -> {
            repeatMode = Player.REPEAT_MODE_ONE
        }

        PlaybackFinishBehavior.GO_BACK -> {
            StashExoPlayer.addListener(
                object :
                    Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            navigationManager.goBack()
                        }
                    }
                },
            )
        }

        PlaybackFinishBehavior.DO_NOTHING -> {
            StashExoPlayer.addListener(
                object :
                    Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            showController()
                        }
                    }
                },
            )
        }

        else -> {
            Timber.w("Unknown playbackFinishedBehavior: %s", finishedBehavior)
        }
    }
}

private const val THUMBNAIL_MIN_SHOW_MS = 1000L

// Press-and-hold left/right: how long until it counts as a hold, the time between steps, and the faster time
// between steps once it has been held a while
private const val HOLD_START_MS = 400L
private const val HOLD_STEP_MS = 200L
private const val HOLD_RAMP_AFTER_MS = 2000L
private const val HOLD_FAST_STEP_MS = 100L

// Counted from when the video is ready
private const val THUMBNAIL_LOAD_TIMEOUT_MS = 3000L

// Hold back to delete: how long until the countdown shows, and how long the countdown runs
private const val FAST_DELETE_HOLD_MS = 500L
const val FAST_DELETE_COUNTDOWN_MS = 3000L

class PlaybackKeyHandler(
    private val isTvDevice: Boolean,
    private val player: Player,
    private val controlsEnabled: Boolean,
    private val skipWithLeftRight: Boolean,
    private val nextWithUpDown: Boolean,
    private val controllerViewState: ControllerViewState,
    private val updateSkipIndicator: (Long) -> Unit,
    private val scope: CoroutineScope,
    private val onWillSeekToNext: () -> Unit = {},
    private val onWillSeekToPrevious: () -> Unit = {},
    private val onLongPressEnter: () -> Unit = {},
    private val onSmallJumpComplete: (position: Long) -> Unit = {},
    private val onFastDeleteStart: () -> Unit = {},
    private val onFastDeleteCancel: () -> Unit = {},
    private val onFastDeleteComplete: () -> Unit = {},
) {
    private var keyDownKey: Key? = null
    private var holdActionTriggered = false
    private var holdJob: Job? = null

    // Where a press-and-hold has scrubbed to, sought to on release
    private var scrubPosition: Long? = null

    // Holding back starts a countdown to delete the scene, releasing before it ends cancels. A short press still goes
    // back, since back acts on release.
    private var backHeld = false
    private var fastDeleteJob: Job? = null

    private fun onBackDown(event: KeyEvent) {
        if (event.nativeKeyEvent.repeatCount != 0) return
        fastDeleteJob?.cancel()
        backHeld = false
        fastDeleteJob =
            scope.launch {
                delay(FAST_DELETE_HOLD_MS)
                backHeld = true
                onFastDeleteStart()
                delay(FAST_DELETE_COUNTDOWN_MS)
                fastDeleteJob = null
                onFastDeleteComplete()
            }
    }

    /**
     * Returns whether back was held, in which case the release shouldn't also go back
     */
    private fun onBackUp(): Boolean {
        val wasHeld = backHeld
        if (wasHeld && fastDeleteJob?.isActive == true) onFastDeleteCancel()
        fastDeleteJob?.cancel()
        fastDeleteJob = null
        backHeld = false
        return wasHeld
    }

    private fun doSkip(forward: Boolean) {
        val skipped = player.skipWithinVideo(forward) ?: return
        updateSkipIndicator(skipped)
        onSmallJumpComplete(player.currentPosition)
    }

    private fun startHold(key: Key) {
        holdJob?.cancel()
        holdJob = scope.launch {
            delay(HOLD_START_MS)
            holdActionTriggered = true
            // Only move the preview while held and seek once on release, so the hold isn't slowed down by (or
            // restarting a server transcode for) a seek at every step
            val forward = key == Key.DirectionRight
            var position = player.currentPosition
            scrubPosition = position
            val start = System.currentTimeMillis()
            // Stop at the start/end rather than rolling into the next video, long-press up/down does that
            while (true) {
                val offset = player.skipOffset(forward, position, stopBeforeEnd = true) ?: break
                position += offset
                scrubPosition = position
                updateSkipIndicator(offset)
                onSmallJumpComplete(position)
                // Speed up the longer it's held
                delay(if (System.currentTimeMillis() - start < HOLD_RAMP_AFTER_MS) HOLD_STEP_MS else HOLD_FAST_STEP_MS)
            }
        }
    }

    private fun endHold() {
        holdJob?.cancel()
        holdJob = null
        scrubPosition?.let {
            player.seekTo(it)
            onSmallJumpComplete(it)
        }
        scrubPosition = null
    }

    fun onKeyEvent(it: KeyEvent): Boolean {
        if (controlsEnabled && it.key == Key.Back) {
            if (it.type == KeyEventType.KeyDown) {
                onBackDown(it)
                // Not consumed, so a short press goes back as usual on release
                return false
            } else if (it.type == KeyEventType.KeyUp && onBackUp()) {
                return true
            }
        }
        var result = true
        if (!controlsEnabled) {
            result = false
        } else if (it.type == KeyEventType.KeyDown && !controllerViewState.controlsVisible) {
            if (nextWithUpDown && (it.key == Key.DirectionUp || it.key == Key.DirectionDown)) {
                val repeatCount = it.nativeKeyEvent.repeatCount
                if (keyDownKey == null) {
                    keyDownKey = it.key
                    holdActionTriggered = false
                } else if (keyDownKey == it.key && !holdActionTriggered && repeatCount >= 2) {
                    // Each repeat is roughly 250-300ms, so repeatCount==2 is ~500-600ms
                    holdActionTriggered = true
                    if (it.key == Key.DirectionUp) {
                        onWillSeekToPrevious()
                        player.seekToPreviousMediaItem()
                    } else if (it.key == Key.DirectionDown) {
                        onWillSeekToNext()
                        player.seekToNextMediaItem()
                    }
                }
                result = true
            } else if (nextWithUpDown && !controllerViewState.controlsVisible && it.key == Key.DirectionCenter) {
                val repeatCount = it.nativeKeyEvent.repeatCount
                if (keyDownKey == null) {
                    keyDownKey = Key.DirectionCenter
                    holdActionTriggered = false
                } else if (keyDownKey == Key.DirectionCenter && !holdActionTriggered && repeatCount >= 2) {
                    holdActionTriggered = true
                    onLongPressEnter()
                }
                result = true
            } else if (skipWithLeftRight && !controllerViewState.controlsVisible && (it.key == Key.DirectionLeft || it.key == Key.DirectionRight)) {
                if (keyDownKey == null) {
                    keyDownKey = it.key
                    holdActionTriggered = false
                    startHold(it.key)
                }
                result = true
            } else {
                result = false
            }
        } else if (it.type != KeyEventType.KeyUp) {
            result = false
        } else if (isDpad(it)) {
            if (!controllerViewState.controlsVisible) {
                if (skipWithLeftRight && it.key == Key.DirectionLeft) {
                    val wasHeld = keyDownKey == it.key && holdActionTriggered
                    endHold()
                    keyDownKey = null
                    holdActionTriggered = false
                    if (!wasHeld) doSkip(forward = false)
                } else if (skipWithLeftRight && it.key == Key.DirectionRight) {
                    val wasHeld = keyDownKey == it.key && holdActionTriggered
                    endHold()
                    keyDownKey = null
                    holdActionTriggered = false
                    if (!wasHeld) doSkip(forward = true)
                } else if (nextWithUpDown && (it.key == Key.DirectionUp || it.key == Key.DirectionDown)) {
                    val wasHeld = keyDownKey == it.key && holdActionTriggered
                    keyDownKey = null
                    holdActionTriggered = false
                    if (!wasHeld) {
                        // Only show player controls if it was a short press (not a hold)
                        controllerViewState.showControls()
                    }
                } else if (nextWithUpDown && it.key == Key.DirectionCenter) {
                    val wasHeld = keyDownKey == Key.DirectionCenter && holdActionTriggered
                    if (keyDownKey == Key.DirectionCenter) {
                        keyDownKey = null
                        holdActionTriggered = false
                    }
                    if (!wasHeld) {
                        controllerViewState.showControls()
                    }
                } else {
                    controllerViewState.showControls()
                }
            } else {
                // When controller is visible, its buttons will handle pulsing
            }
        } else if (isMedia(it)) {
            when (it.key) {
                Key.MediaPlay -> {
                    Util.handlePlayButtonAction(player)
                }

                Key.MediaPause -> {
                    Util.handlePauseButtonAction(player)
                    controllerViewState.showControls()
                }

                Key.MediaPlayPause -> {
                    val wasPlaying = player.isPlaying
                    Util.handlePlayPauseButtonAction(player)
                    if (wasPlaying) {
                        controllerViewState.showControls()
                    }
                }

                Key.MediaFastForward, Key.MediaSkipForward -> {
                    doSkip(forward = true)
                }

                Key.MediaRewind, Key.MediaSkipBackward -> {
                    doSkip(forward = false)
                }

                Key.MediaNext -> {
                    if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)) {
                        onWillSeekToNext()
                        player.seekToNext()
                    }
                }

                Key.MediaPrevious -> {
                    if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS)) player.seekToPrevious()
                }

                else -> {
                    result = false
                }
            }
        } else if (it.key == Key.Enter && !controllerViewState.controlsVisible) {
            val wasHeld = keyDownKey == Key.Enter && holdActionTriggered
            if (keyDownKey == Key.Enter) {
                keyDownKey = null
                holdActionTriggered = false
            }
            if (!wasHeld) {
                controllerViewState.showControls()
            }
        } else if (it.key == Key.Back && controllerViewState.controlsVisible) {
            // TODO change this to a BackHandler?
            controllerViewState.hideControls()
            if (!isTvDevice) {
                // Allow to propagate up
                result = false
            }
        } else {
            controllerViewState.pulseControls()
            result = false
        }
        return result
    }
}

@OptIn(UnstableApi::class)
fun toggleSubtitles(
    player: Player,
    currentActiveSubtitleIndex: Int?,
    index: Int,
): Boolean {
    val subtitleTracks =
        player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
    if (index !in subtitleTracks.indices || (currentActiveSubtitleIndex != null && currentActiveSubtitleIndex == index)) {
        Timber.v("Deactivating subtitles")
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
        return false
    } else {
        Timber.v("Activating subtitle %s", subtitleTracks[index].mediaTrackGroup.id)
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(
                    TrackSelectionOverride(
                        subtitleTracks[index].mediaTrackGroup,
                        0,
                    ),
                ).build()
        return true
    }
}

@OptIn(UnstableApi::class)
fun toggleAudio(
    player: Player,
    audioIndex: Int?,
    index: Int,
): Boolean {
    val audioTracks =
        player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.isSupported }
    if (index !in audioTracks.indices || (audioIndex != null && audioIndex == index)) {
        Timber.v("Deactivating audio")
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
        return false
    } else {
        Timber.v("Activating audio %s", audioTracks[index].mediaTrackGroup.id)
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .setOverrideForType(
                    TrackSelectionOverride(
                        audioTracks[index].mediaTrackGroup,
                        0,
                    ),
                ).build()
        return true
    }
}

/**
 * Formats milliseconds as a clock-style duration, omitting the hours when zero
 */
private fun formatPlaybackTime(millis: Long): String {
    val h = (millis / 3_600_000).toInt()
    val m = ((millis % 3_600_000) / 60_000).toInt()
    val s = ((millis % 60_000) / 1_000).toInt()
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
