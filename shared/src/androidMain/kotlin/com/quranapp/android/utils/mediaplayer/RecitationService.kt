package com.quranapp.android.utils.mediaplayer

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.PlayerMessage
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.quranapp.android.api.models.mediaplayer.ChapterTimingMetadata
import com.quranapp.android.api.models.mediaplayer.RecitationAudioTrack
import com.quranapp.android.api.models.mediaplayer.ResolvedAudioResult
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.missingTimingData
import com.quranapp.android.generated.resources.strLabelSurah
import com.quranapp.android.generated.resources.strLabelVerseWithChapNameAndNo
import com.quranapp.android.generated.resources.strTitleHolyQuran
import com.quranapp.android.generated.resources.strTitleReaderChapters
import com.quranapp.android.generated.resources.strTitleSelectReciter
import com.quranapp.android.locale.appLocale
import com.quranapp.android.models.ChapterVersePair
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.toIntent
import com.quranapp.android.platform.mediaplayer.AndroidMediaCacheManager
import com.quranapp.android.platform.mediaplayer.AudioClip
import com.quranapp.android.platform.mediaplayer.ClipMetadata
import com.quranapp.android.preferences.RecitationPreferences
import com.quranapp.android.preferences.RecitationPreferences.RECITATION_MIN_REPEAT_COUNT
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.miscellenous.ErrorEvent
import com.quranapp.android.utils.miscellenous.EventBus
import com.quranapp.android.utils.quran.QuranMeta
import com.quranapp.android.utils.reader.factory.ReaderFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

@OptIn(UnstableApi::class)
class RecitationService : MediaLibraryService() {

    companion object {
        const val MILLIS_MULTIPLIER = 100L
        const val ACTION_SEEK_LEFT = SeekToPositionCommand.ACTION_SEEK_LEFT
        const val ACTION_SEEK_RIGHT = SeekToPositionCommand.ACTION_SEEK_RIGHT

        const val EXTRA_CHAPTER = "chapter"
        const val EXTRA_VERSE = "verse"
        const val EXTRA_FROM_VERSE = "from_verse"
        const val EXTRA_TO_VERSE = "to_verse"
        const val EXTRA_JUZ = "juz"
        const val EXTRA_AUDIO_OPTION = "audio_option"
        const val EXTRA_SPEED = "speed"
        const val EXTRA_REPEAT = "repeat"
        const val EXTRA_CONTINUE = "continue"
        const val EXTRA_SYNC = "sync"
        const val EXTRA_SEEK_AMOUNT = "seek_amount"
        const val EXTRA_FROM_USER = "from_user"

        val sharedState = MutableStateFlow(RecitationServiceState.EMPTY)
        val sharedCurrentVerse = MutableStateFlow(ChapterVersePair(-1, -1))
        val sharedWordIndex = MutableStateFlow(-1)
        val sharedPlaybackMode =
            MutableStateFlow<RecitationPlaybackMode>(RecitationPlaybackMode.Continuous)
    }

    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var player: SessionPlayer

    private lateinit var audioRepository: RecitationAudioRepository
    private val headsetReceiver = RecitationHeadsetReceiver(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    var forceManifestFetch = false
    var forceTranslationManifestFetch = false

    @Volatile
    private var _repository = serviceScope.async {
        DatabaseProvider.getQuranRepository()
    }

    private var _singleTrackTimingMetadata = MutableStateFlow<ChapterTimingMetadata?>(null)
    internal var _verseClipPlan = MutableStateFlow<VerseClipPlan?>(null)

    private val singleTrackTimingMetadata get() = _singleTrackTimingMetadata.value

    private var verseTrackingJob: Job? = null
    private var stateInitJob: Job? = null
    private var latestPlaybackRequestId: Long = 0L
    private val chapterResolutionRequests =
        mutableMapOf<AudioResolutionRequest, Deferred<ResolvedAudioResult>>()

    private var repeatMessage: PlayerMessage? = null
    private var repeatRemainingPlaysForCurrentItem: Int = 0
    private var repeatScheduleGeneration: Long = 0L

    private var activeVerseSet: VerseSetQueue? = null
    private var isRangeClipPlanLoaded: Boolean = false
    private val isBoundedMode: Boolean get() = activeVerseSet != null

    val _state: MutableStateFlow<RecitationServiceState> get() = sharedState
    val state: StateFlow<RecitationServiceState> get() = sharedState

    // ==================== Lifecycle ====================

    override fun onCreate() {
        super.onCreate()
        audioRepository = RecitationAudioRepository()

        initializePlayer()
        initializeMediaSession()
        registerHeadsetReceiver()

        scoped {
            stateInitJob = launch { initializeStateFromPreferences() }
            stateInitJob?.join()

            launch {
                combine(
                    _verseClipPlan,
                    _singleTrackTimingMetadata,
                ) { plan, timing ->
                    plan != null || (timing != null && timing.hasVerseTiming)
                }.collectLatest { isAvailable ->
                    if (state.value.isVerseSyncAvailable == isAvailable) return@collectLatest
                    updateState { copy(isVerseSyncAvailable = isAvailable) }
                }
            }

            launch {
                state.map { it.currentVerse }
                    .distinctUntilChanged()
                    .collectLatest { verse ->
                        if (verse.isValid) {
                            updateSessionActivity(verse)
                            RecitationPreferences.setLastPlayedVerse(
                                verse.chapterNo,
                                verse.verseNo,
                            )
                        }
                    }
            }

            launch {
                var extrasSeq = 0L
                state.collectLatest {
                    mediaLibrarySession?.setSessionExtras(
                        Bundle(1).apply {
                            putLong("seq", ++extrasSeq)
                        }
                    )
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaLibrarySession

    override fun onDestroy() {
        unregisterReceiver(headsetReceiver)
        audioRepository.cancelAll()
        WbwAudioPlayer.stop()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        serviceScope.cancel()
        sharedState.value = RecitationServiceState.EMPTY
        sharedCurrentVerse.value = ChapterVersePair(-1, -1)
        sharedWordIndex.value = -1
        sharedPlaybackMode.value = RecitationPlaybackMode.Continuous
        super.onDestroy()
    }

    private fun initializePlayer() {
        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(AndroidMediaCacheManager.getSimpleCache(this))
            .setUpstreamDataSourceFactory(DefaultHttpDataSource.Factory())
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val dataSourceFactory = DefaultDataSource.Factory(this, cacheDataSourceFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val basePlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(RecitationExoPlayers.createAudioLoadControl())
            .build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                    true,
                )
                addListener(playerListener)
            }

        player = SessionPlayer(this, basePlayer)
    }

    private fun reinitializePlayer() {
        val session = mediaLibrarySession ?: return
        val oldPlayer = if (::player.isInitialized) player else null

        // Detach first so callbacks from the dying player cannot touch the replacement.
        oldPlayer?.exoPlayer?.removeListener(playerListener)

        // MediaSession.setPlayer requires a live player, so swap before release.
        initializePlayer()
        session.setPlayer(player)

        if (oldPlayer != null) {
            try {
                oldPlayer.exoPlayer.release()
            } catch (e: Throwable) {
                Logger.saveError(e, "RecitationService.reinitializePlayer.release")
            }
        }

        _singleTrackTimingMetadata.value = null
        _verseClipPlan.value = null
        isRangeClipPlanLoaded = false
        stopTrackings()
        updatePlaybackSnapshot(isPlaying = false, isBuffering = false)
    }

    private fun recoverFromPlaybackOom(error: Throwable) {
        Logger.saveError(error, "RecitationService.OOM")

        try {
            stopMedia()
        } catch (e: Throwable) {
            Logger.saveError(e, "RecitationService.OOM.stopMedia")
        }

        try {
            reinitializePlayer()
        } catch (e: Throwable) {
            Logger.saveError(e, "RecitationService.OOM.reinitializePlayer")
        }

        emitEvent(ErrorEvent("Playback failed due to low memory"))
    }

    private fun initializeMediaSession() {
        mediaLibrarySession = MediaLibrarySession.Builder(this, player, mediaSessionCallback)
            .setId("RecitationService")
            .setSessionActivity(buildReaderPendingIntent(state.value.currentVerse))
            .build()
    }

    private fun updateSessionActivity(verse: ChapterVersePair) {
        mediaLibrarySession?.setSessionActivity(buildReaderPendingIntent(verse))
    }

    private fun buildReaderPendingIntent(verse: ChapterVersePair): PendingIntent {
        val launchIntent = AppRoute.Reader(
            if (verse.isValid) {
                ReaderFactory.verse(verse.chapterNo, verse.verseNo) {
                    enableVerseSync = true
                }
            } else {
                ReaderFactory.chapter(1)
            }
        ).toIntent(this@RecitationService).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        return PendingIntent.getActivity(this, 0, launchIntent, flags)
    }

    private fun registerHeadsetReceiver() {
        ContextCompat.registerReceiver(
            this,
            headsetReceiver,
            IntentFilter(AudioManager.ACTION_HEADSET_PLUG).apply {
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            },
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    private suspend fun repository() = _repository.await()

    private suspend fun initializeStateFromPreferences() {
        val initialSettings = PlayerSettings(
            speed = RecitationPreferences.getSpeed(),
            repeatCount = RecitationPreferences.getRepeatCount(),
            audioEndBehaviour = RecitationPreferences.getAudioEndBehaviour(),
            audioOption = RecitationPreferences.getAudioOption(),
            reciter = RecitationPreferences.getReciterId(),
            translationReciter = RecitationPreferences.getTranslationReciterId(),
        )

        val lastVerse = RecitationPreferences.getLastPlayedVerse() ?: ChapterVersePair(1, 1)

        updateState { copy(settings = initialSettings, currentVerse = lastVerse) }
        player.setPlaybackSpeed(initialSettings.speed)
        invalidateRepeatSchedule()
    }

    // ==================== State helpers ====================

    private fun setResolving(chapterNo: Int?) {
        _state.value = state.value.copy(
            resolvingChapterNo = chapterNo,
            downloadProgress = null,
        )
    }

    private fun emitEvent(event: Any) {
        scoped { EventBus.send(event) }
    }

    private fun updateState(block: RecitationServiceState.() -> RecitationServiceState) {
        val next = state.value.block()
        _state.value = next

        if (sharedCurrentVerse.value != next.currentVerse) {
            sharedCurrentVerse.value = next.currentVerse
        }
    }

    private fun updatePlaybackSnapshot(
        isPlaying: Boolean = player.isPlaying,
        isBuffering: Boolean = state.value.isBuffering,
    ) {
        updateState {
            copy(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
            )
        }
    }

    // ==================== Playback controls ====================

    fun playMedia() {
        WbwAudioPlayer.stop()
        player.play()
        updateState { copy(pausedByHeadset = false) }
    }

    fun pauseMedia(source: PlayerInterationSource = PlayerInterationSource.USER) {
        player.pause()
        updateState { copy(pausedByHeadset = source == PlayerInterationSource.HEADSET) }
    }

    fun playControl() {
        val duration = player.duration
        val position = player.currentPosition

        if (duration > 0 && position < duration) {
            if (player.isPlaying) pauseMedia() else playMedia()
        } else {
            restartVerse()
        }
    }

    fun stopMedia() {
        player.pause()
        player.stop()
        player.clearMediaItems()

        stopTrackings()

        _singleTrackTimingMetadata.value = null
        _verseClipPlan.value = null
        isRangeClipPlanLoaded = false

        clearMode()

        repeatRemainingPlaysForCurrentItem = 0
        chapterResolutionRequests.values.forEach { it.cancel() }
        chapterResolutionRequests.clear()

        updatePlaybackSnapshot(isPlaying = false, isBuffering = false)
    }

    private fun clearMode() {
        activeVerseSet = null
        sharedPlaybackMode.value = RecitationPlaybackMode.Continuous

        if (state.value.playbackScope != PlaybackScopeType.CONTINUOUS) {
            updateState { copy(playbackScope = PlaybackScopeType.CONTINUOUS) }
        }
    }

    private fun seek(amountOrDirection: Long) {
        player.seekTo(amountOrDirection)
    }

    fun seekToVerse(verseNo: Int) {
        invalidateRepeatSchedule()
        sharedWordIndex.value = -1

        val plan = _verseClipPlan.value

        if (plan != null && !plan.isEmpty) {
            player.exoPlayer.seekTo(plan.firstIndexForVerse(verseNo), 0L)
        } else {
            val timing = singleTrackTimingMetadata?.getVerseTiming(verseNo) ?: return
            player.seekTo(timing.startMs)
            updateNotificationMetadata(state.value.currentVerse.chapterNo, verseNo)
        }

        updateState {
            copy(currentVerse = ChapterVersePair(currentVerse.chapterNo, verseNo))
        }
    }

    fun restartVerse() {
        val verseSet = activeVerseSet
        if (verseSet != null) {
            scoped {
                playVerseSetRun(verseSet, isSameRun = true)
            }
            return
        }

        val cv = state.value.currentVerse
        if (!cv.isValid) return
        playVerse(cv.chapterNo, cv.verseNo)
    }

    fun recitePreviousVerse() {
        scoped {
            val verseSet = activeVerseSet
            if (verseSet != null) {
                val prevChapter = verseSet.currentChapter()
                if (verseSet.moveToPrevious()) {
                    playVerseSetRun(
                        queue = verseSet,
                        isSameRun = verseSet.currentChapter() == prevChapter,
                    )
                    return@scoped
                }
            }

            val prev = state.value.getPreviousVerse(repository()) ?: return@scoped
            if (isBoundedMode) {
                clearMode()
            }
            playChapter(prev.chapterNo, prev.verseNo)
        }
    }

    fun reciteNextVerse() {
        scoped {
            val verseSet = activeVerseSet
            if (verseSet != null) {
                val prevChapter = verseSet.currentChapter()
                if (verseSet.moveToNext()) {
                    playVerseSetRun(
                        queue = verseSet,
                        isSameRun = verseSet.currentChapter() == prevChapter,
                    )
                    return@scoped
                }
            }

            val next = state.value.getNextVerse(repository()) ?: return@scoped

            if (isBoundedMode) {
                clearMode()
            }

            playChapter(next.chapterNo, next.verseNo)
        }
    }

    /**
     * Cancels WorkManager chapter downloads
     */
    fun cancelLoading() {
        audioRepository.cancelAll()
        setResolving(null)
    }

    // ==================== Chapter playback ====================

    fun playVerse(chapterNo: Int, verseNo: Int) {
        scoped {
            playChapter(chapterNo, verseNo)
        }
    }

    private suspend fun startWithMode(
        verse: ChapterVersePair?,
        mode: RecitationPlaybackMode,
    ) {
        when (mode) {
            is RecitationPlaybackMode.Continuous -> {
                clearMode()
                val target = verse
                    ?: state.value.currentVerse.takeIf { it.isValid }
                    ?: RecitationPreferences.getLastPlayedVerse()
                    ?: ChapterVersePair(1, 1)
                playChapter(target.chapterNo, target.verseNo)
            }

            is RecitationPlaybackMode.VerseSet -> {
                startVerseSet(verse, mode)
            }
        }
    }

    private suspend fun startVerseSet(
        verse: ChapterVersePair?,
        mode: RecitationPlaybackMode.VerseSet,
    ) {
        val previousQueue = activeVerseSet
        val queue = VerseSetQueue.resolve(
            mode = mode,
            startVerse = verse,
            quranRepo = repository(),
            userRepo = DatabaseProvider.getUserRepository(),
        ) ?: return

        val wasSameRun = previousQueue != null &&
                previousQueue.isSameRun(queue) &&
                state.value.currentVerse.chapterNo == queue.currentChapter()

        activeVerseSet = queue
        sharedPlaybackMode.value = mode
        if (state.value.playbackScope != PlaybackScopeType.SET) {
            updateState { copy(playbackScope = PlaybackScopeType.SET) }
        }

        playVerseSetRun(queue, isSameRun = wasSameRun)
    }

    private suspend fun playVerseSetRun(
        queue: VerseSetQueue,
        isSameRun: Boolean,
    ) {
        val requestId = ++latestPlaybackRequestId
        val chapterNo = queue.currentChapter()
        val startVerse = queue.currentVerseNo()

        if (isSameRun && trySeekToVerseInLoadedChapter(chapterNo, startVerse)) {
            if (requestId == latestPlaybackRequestId) {
                setResolving(null)
            }
            return
        }

        val runVerses = queue.currentRunVerses()

        awaitChapterResolution(requestId, chapterNo) { result ->
            startChapterPlayback(
                result = result,
                chapterNo = chapterNo,
                startVerse = startVerse,
                boundedVersesInChapter = runVerses,
            )
        }
    }

    /**
     * Loads and plays [fromVerse] in [chapterNo], or seeks within the current chapter media
     * when the same chapter is already loaded and verse-level seeking is available.
     */
    private suspend fun playChapter(chapterNo: Int, fromVerse: Int) {
        val repository = repository()

        if (!repository.isVerseValid4Chapter(chapterNo, fromVerse)) {
            return
        }

        val requestId = ++latestPlaybackRequestId

        if (!isRangeClipPlanLoaded && trySeekToVerseInLoadedChapter(chapterNo, fromVerse)) {
            if (requestId == latestPlaybackRequestId) {
                setResolving(null)
            }
            return
        }

        awaitChapterResolution(requestId, chapterNo) {
            startChapterPlayback(it, chapterNo, startVerse = fromVerse)
        }
    }

    private suspend fun awaitChapterResolution(
        requestId: Long, chapterNo: Int, action: suspend (ResolvedAudioResult.Resoved) -> Unit
    ) {
        setResolving(chapterNo)

        try {
            when (val result = resolveChapterAudio(chapterNo)) {
                is ResolvedAudioResult.Downloading -> {
                    // Terminal resolver output is always Error or Resolved.
                }

                is ResolvedAudioResult.Error -> {
                    emitEvent(ErrorEvent(result.error.message))

                    if (requestId != latestPlaybackRequestId) return
                    setResolving(null)
                }

                is ResolvedAudioResult.Resoved -> {
                    if (requestId != latestPlaybackRequestId) return
                    setResolving(null)

                    action(result)
                }
            }
        } catch (e: Exception) {
            if (requestId != latestPlaybackRequestId) return
            setResolving(null)
            Logger.saveError(e, "RecitationService.loadChapterVerse")
            emitEvent(ErrorEvent(e.message))
        }
    }

    /**
     * Reuses an in-flight chapter resolution when available; otherwise starts a new one.
     * This keeps same-chapter requests efficient while allowing different chapters to
     * continue downloading in parallel.
     */
    private suspend fun resolveChapterAudio(chapterNo: Int): ResolvedAudioResult {
        val settings = state.value.settings
        val req = AudioResolutionRequest(chapterNo, settings)

        val inFlight = chapterResolutionRequests[req]
        if (inFlight != null && inFlight.isActive) {
            return inFlight.await()
        }

        val deferred = serviceScope.async {
            try {
                var terminal: ResolvedAudioResult? = null

                audioRepository.resolveAudioUris(
                    chapterNo = chapterNo,
                    settings = settings
                ).collect { result ->
                    when (result) {
                        is ResolvedAudioResult.Downloading -> {
                            // Playback resolution no longer emits this; bulk/explicit downloads use WorkManager UI.
                        }

                        is ResolvedAudioResult.Error -> terminal = result
                        is ResolvedAudioResult.Resoved -> terminal = result
                    }
                }

                terminal ?: ResolvedAudioResult.Error(
                    IllegalStateException("Audio resolution ended without terminal result")
                )
            } catch (e: Exception) {
                ResolvedAudioResult.Error(e)
            }
        }

        chapterResolutionRequests[req] = deferred

        return try {
            deferred.await()
        } finally {
            if (chapterResolutionRequests[req] == deferred && deferred.isCompleted) {
                chapterResolutionRequests.remove(req)
            }
        }
    }

    /**
     * Returns true if playback was adjusted in place (seek + play) without re-resolving audio.
     */
    private fun trySeekToVerseInLoadedChapter(
        chapterNo: Int, verseNo: Int
    ): Boolean {
        if (
            state.value.resolvingChapterNo != null ||
            state.value.currentVerse.chapterNo != chapterNo ||
            player.mediaItemCount == 0 ||
            this@RecitationService.player.playbackState == Player.STATE_IDLE
        ) return false

        val plan = _verseClipPlan.value
        val canSeek = if (plan != null && !plan.isEmpty) {
            plan.hasVerse(verseNo)
        } else {
            val timingMeta = singleTrackTimingMetadata ?: return false
            timingMeta.chapterNo == chapterNo && timingMeta.getVerseTiming(verseNo) != null
        }
        if (!canSeek) return false

        seekToVerse(verseNo)
        playMedia()

        return true
    }

    private suspend fun prepareChapterQueue(
        result: ResolvedAudioResult.Resoved,
        chapterNo: Int,
        startVerse: Int,
        boundedVersesInChapter: IntArray? = null,
    ): MediaSession.MediaItemsWithStartPosition? {
        val plan = buildVerseClipPlan(
            chapterNo = chapterNo,
            result = result,
            boundedVerses = boundedVersesInChapter,
        )

        val fallbackTrack = if (plan == null) result.quran ?: result.translation else null
        if (plan == null && (fallbackTrack == null || activeVerseSet != null)) return null

        _verseClipPlan.value = plan
        isRangeClipPlanLoaded = plan != null && boundedVersesInChapter != null
        _singleTrackTimingMetadata.value = if (plan != null) {
            // Verse boundaries come from clip transitions; retain Quran timing for word highlighting.
            result.quran?.timingMetadata
        } else {
            fallbackTrack!!.timingMetadata
        }

        val queue = if (plan != null) {
            MediaSession.MediaItemsWithStartPosition(
                plan.items.map { it.toMediaItem() },
                plan.firstIndexForVerse(startVerse),
                0L,
            )
        } else {
            val item = buildFullChapterMediaItem(fallbackTrack!!, chapterNo, startVerse)
            val seekMs = fallbackTrack.timingMetadata?.getVerseTiming(startVerse)?.startMs ?: 0L
            MediaSession.MediaItemsWithStartPosition(listOf(item), 0, seekMs)
        }

        WbwAudioPlayer.stop()
        player.repeatMode = Player.REPEAT_MODE_OFF
        invalidateRepeatSchedule()
        sharedWordIndex.value = -1

        updateState {
            copy(
                settings = settings.copy(
                    reciter = result.quran?.reciterId,
                    translationReciter = result.translation?.reciterId,
                ),
                currentVerse = ChapterVersePair(chapterNo, startVerse),
                pausedByHeadset = false,
            )
        }

        return queue
    }

    private suspend fun startChapterPlayback(
        result: ResolvedAudioResult.Resoved,
        chapterNo: Int,
        startVerse: Int,
        boundedVersesInChapter: IntArray? = null,
    ) {
        val queue = prepareChapterQueue(result, chapterNo, startVerse, boundedVersesInChapter)
        if (queue == null) {
            if (activeVerseSet == null || (result.quran == null && result.translation == null)) {
                emitEvent(ErrorEvent("No audio for this chapter"))
            }
            return
        }

        try {
            player.stop()
            player.clearMediaItems()
            player.setMediaItems(queue.mediaItems, queue.startIndex, queue.startPositionMs)
            player.prepare()
            player.play()
        } catch (oom: OutOfMemoryError) {
            recoverFromPlaybackOom(oom)
        }
    }

    // ==================== Playlist building ====================
    /**
     * Determines which audio sources to include as separate tracks in the clipped playlist.
     * Result already contains resolved URIs and timing metadata based on current settings,
     * so this just maps to internal TrackSource objects.
     */
    private suspend fun resolveTrackSources(
        result: ResolvedAudioResult.Resoved,
    ): List<RecitationAudioTrack>? {
        val sources = mutableListOf<RecitationAudioTrack>()

        if (result.quran != null) {
            if (result.quran.hasVerseTiming) {
                sources.add(result.quran)
            } else {
                emitEvent(
                    ErrorEvent(
                        getString(
                            Res.string.missingTimingData, result.quran.getReciterName(
                                RecitationModelManager
                            )
                        )
                    )
                )
            }
        }

        if (result.translation != null) {
            if (result.translation.hasVerseTiming) {
                sources.add(result.translation)
            } else {
                emitEvent(
                    ErrorEvent(
                        getString(
                            Res.string.missingTimingData, result.translation.getReciterName(
                                RecitationModelManager
                            )
                        )
                    )
                )
            }
        }

        return if (sources.isEmpty()) {
            null
        } else {
            sources.sortedBy { track ->
                when (track.kind) {
                    RecitationAudioKind.QURAN -> 0
                    RecitationAudioKind.TRANSLATION -> 1
                }
            }
        }
    }

    /**
     * Builds a clipped playlist for verse-level playback.
     * In continuous mode this is only built for multi-track (Quran + translation) playback;
     * single-track continuous playback falls back to the unclipped chapter file.
     * In bounded mode ([boundedVerses] != null), this is built whenever verse timing is available
     * so only the requested verses are played.
     */
    private suspend fun buildVerseClipPlan(
        chapterNo: Int,
        result: ResolvedAudioResult.Resoved,
        boundedVerses: IntArray? = null,
    ): VerseClipPlan? {
        val tracks = resolveTrackSources(result) ?: return null

        if (boundedVerses == null && tracks.size < 2) {
            // In continuous mode, not worth building a playlist for a single track.
            // Caller can just play the single file and seek to verse timing.
            return null
        }

        val verses = boundedVerses ?: run {
            val verseCount = repository().getChapterVerseCount(chapterNo)
            IntArray(verseCount) { it + 1 }
        }

        if (verses.isEmpty()) return null

        val trackCount = tracks.size
        val clips = ArrayList<AudioClip>(verses.size * trackCount)
        val chunkSize = if (trackCount > 1) RecitationPreferences.getVerseGroupSize() else 1
        val albumTitle = getString(Res.string.strTitleHolyQuran)
        val artist = buildArtist()
        val artworkUri = RecitationChapterArtwork.getChapterArtworkUri(this, chapterNo).toString()
        var index = 0

        while (index < verses.size) {
            val endIndex = minOf(index + chunkSize, verses.size)
            for (track in tracks) {
                for (i in index until endIndex) {
                    val verseNo = verses[i]
                    val vt = track.timingMetadata!!.getVerseTiming(verseNo) ?: return null
                    if (!isValidTimingWindow(vt.startMs, vt.endMs)) continue

                    clips.add(
                        AudioClip(
                            id = "${
                                if (track.kind == RecitationAudioKind.QURAN) RecitationAudioKind.QURAN.type
                                else RecitationAudioKind.TRANSLATION.type
                            }:$chapterNo:$verseNo",
                            uri = track.audioUri,
                            startMs = vt.startMs,
                            endMs = vt.endMs,
                            metadata = ClipMetadata(
                                title = buildTitle(chapterNo, verseNo),
                                artist = artist,
                                albumTitle = albumTitle,
                                chapterNo = chapterNo,
                                verseNo = verseNo,
                                artworkUri = artworkUri,
                            ),
                        ),
                    )
                }
            }
            index = endIndex
        }

        return if (clips.isEmpty()) null else VerseClipPlan.from(clips)
    }

    private fun isValidTimingWindow(startMs: Long, endMs: Long): Boolean {
        if (
            startMs == C.TIME_UNSET ||
            endMs == C.TIME_UNSET ||
            startMs < 0L ||
            endMs < 0L ||
            endMs <= startMs
        ) return false

        return try {
            Math.subtractExact(endMs, startMs) > 0L
        } catch (_: ArithmeticException) {
            false
        }
    }

    /**
     * Single unclipped MediaItem used when no verse timing is available.
     */
    private suspend fun buildFullChapterMediaItem(
        audio: RecitationAudioTrack,
        chapterNo: Int,
        startVerse: Int
    ): MediaItem {
        return MediaItem.Builder()
            .setMediaId("chapter_$chapterNo")
            .setUri(audio.audioUri.toUri())
            .setMediaMetadata(buildMediaMetadata(chapterNo, startVerse).build())
            .build()
    }

    // ==================== Metadata ====================

    private suspend fun buildTitle(chapterNo: Int, verseNo: Int?): String {
        val repository = repository()
        val chapterName = repository.getChapterName(chapterNo)
        return if (verseNo != null) getString(
            Res.string.strLabelVerseWithChapNameAndNo,
            chapterName,
            chapterNo,
            verseNo
        ) else chapterName
    }

    private suspend fun buildArtist(): String? {
        val manager = RecitationModelManager
        return manager.getCurrentReciterNameForAudioOption()
    }

    private suspend fun buildMediaMetadata(
        chapterNo: Int,
        verseNo: Int
    ): MediaMetadata.Builder {

        return MediaMetadata.Builder()
            .setAlbumTitle(getString(Res.string.strTitleHolyQuran))
            .setTitle(buildTitle(chapterNo, verseNo))
            .setArtist(buildArtist())
            .setArtworkUri(
                RecitationChapterArtwork.getChapterArtworkUri(
                    this,
                    chapterNo
                )
            )
    }

    // ==================== Verse tracking ====================

    /**
     * Starts position-based verse tracking for single-track mode and, when
     * available, word-segment tracking for both playback modes. Clip-plan
     * verse changes still come from [checkVerseChanged] media transitions.
     */
    private fun startVerseTracking() {
        verseTrackingJob?.cancel()

        val timing = singleTrackTimingMetadata
        if (timing == null || !timing.hasVerseTiming) {
            return
        }

        val isClippedPlaylist = _verseClipPlan.value != null
        val hasWordTiming = timing.hasWordTiming

        // Clipped playlists already receive verse changes from media-item
        // transitions. Only keep this job for word highlighting in that mode.
        if (isClippedPlaylist && !hasWordTiming) {
            if (isClipPlanRepeatEligible()) {
                rescheduleRepeatForCurrentPosition()
            }
            return
        }

        // A newly started single-file chapter begins inside its current verse,
        // so there is no verse transition yet to trigger repeat scheduling.
        // Resume from the remaining repeat budget after pauses as well.
        if (!isClippedPlaylist || isClipPlanRepeatEligible()) {
            rescheduleRepeatForCurrentPosition()
        }

        val quranClipPrefix = "${RecitationAudioKind.QURAN.type}:"

        verseTrackingJob = serviceScope.launch {
            while (isActive && player.isPlaying) {
                val current = state.value.currentVerse
                val isQuranClip = !isClippedPlaylist ||
                        player.exoPlayer.currentMediaItem?.mediaId?.startsWith(quranClipPrefix) == true

                if (isClippedPlaylist && !isQuranClip) {
                    if (sharedWordIndex.value != -1) {
                        sharedWordIndex.value = -1
                    }
                    break
                }

                val currentVt =
                    if (isClippedPlaylist) timing.getVerseTiming(current.verseNo) else null
                val position = if (isClippedPlaylist && currentVt != null) {
                    // SessionPlayer exposes a virtual position for playlists.
                    // Segment timestamps are chapter-relative, so use the raw
                    // position within the active clipped media item here.
                    currentVt.startMs + player.exoPlayer.currentPosition
                } else {
                    player.currentPosition
                }

                val activeVt = if (!isClippedPlaylist) {
                    val verseAtPosition = timing.getVerseAtPosition(position)

                    if (verseAtPosition != null && verseAtPosition.verseNo != current.verseNo) {
                        val newVerse = ChapterVersePair(timing.chapterNo, verseAtPosition.verseNo)
                        updateState { copy(currentVerse = newVerse) }
                        updateNotificationMetadata(timing.chapterNo, verseAtPosition.verseNo)
                        invalidateRepeatSchedule()
                        scheduleRepeatForVerse(verseAtPosition.startMs, verseAtPosition.endMs)
                    }

                    verseAtPosition ?: timing.getVerseTiming(state.value.currentVerse.verseNo)
                } else {
                    currentVt
                }

                if (hasWordTiming) {
                    val wordIndex = activeVt?.getSegmentAtPosition(position)?.index ?: -1
                    if (wordIndex != sharedWordIndex.value) {
                        sharedWordIndex.value = wordIndex
                    }
                } else if (sharedWordIndex.value != -1) {
                    sharedWordIndex.value = -1
                }

                val delayDuration = AdaptiveTimingCalculator.calculateDelay(
                    positionMs = position,
                    playbackSpeed = player.playbackParameters.speed,
                    activeTiming = activeVt,
                    chapterTiming = timing,
                    isClippedPlaylist = isClippedPlaylist,
                    hasWordTiming = hasWordTiming,
                )

                delay(delayDuration)
            }
        }
    }

    private fun stopTrackings() {
        verseTrackingJob?.cancel()
        verseTrackingJob = null

        // only cancel the job without resetting state of repeat schedule
        repeatMessage?.cancel()
        repeatMessage = null

        if (sharedWordIndex.value != -1) {
            sharedWordIndex.value = -1
        }
    }

    /**
     * Rebuilds the current chapter queue after settings changes that impact resolved sources
     * or clip construction, restoring the user's virtual position afterwards.
     */
    private suspend fun invalidateChapterPlayback() {
        if (state.value.resolvingChapterNo != null) return
        if (player.mediaItemCount == 0 || this@RecitationService.player.playbackState == Player.STATE_IDLE) return

        val current = state.value.currentVerse

        val chapterNo = current.chapterNo
        val verseNo = current.verseNo

        val shouldResumePlaying = player.isPlaying

        if (shouldResumePlaying) {
            player.pause()
        }

        val requestId = ++latestPlaybackRequestId

        val boundedVerses = activeVerseSet
            ?.takeIf { it.isInCurrentRun(chapterNo) }
            ?.currentRunVerses()

        awaitChapterResolution(requestId, chapterNo) {
            startChapterPlayback(
                result = it,
                chapterNo = chapterNo,
                startVerse = verseNo,
                boundedVersesInChapter = boundedVerses,
            )

            if (!shouldResumePlaying) {
                pauseMedia()
            }
        }
    }

    fun invalidateRepeatSchedule() {
        repeatScheduleGeneration++
        repeatMessage?.cancel()
        repeatMessage = null
        repeatRemainingPlaysForCurrentItem =
            state.value.settings.repeatCount.coerceAtLeast(RECITATION_MIN_REPEAT_COUNT)
    }

    private fun scheduleRepeatForVerse(startMs: Long, endMs: Long) {
        repeatMessage?.cancel()

        if (!isSingleTrackRepeatEligible()) return

        val myGeneration = repeatScheduleGeneration

        val message = player.exoPlayer.createMessage { _, _ ->
            if (myGeneration != repeatScheduleGeneration || !isSingleTrackRepeatEligible()) return@createMessage

            repeatRemainingPlaysForCurrentItem--

            // Do not use SessionPlayer.seekTo: it correctly invalidates repeat
            // state for user seeks, but doing so here would reset this verse's
            // remaining repeat budget and make it repeat forever.
            player.exoPlayer.seekTo(startMs)

            // reschedule for next repeat
            scheduleRepeatForVerse(startMs, endMs)
        }

        // Offset by 100ms to account for thread-hopping and audio-sink buffer
        // which prevents bleeding of the next verse.
        val triggerMs = if (endMs > startMs) {
            (endMs - 100L).coerceAtLeast(startMs + 1L)
        } else {
            endMs.coerceAtLeast(0L)
        }

        message
            .setPosition(triggerMs)
            .setLooper(Looper.getMainLooper())
            .setDeleteAfterDelivery(true)
            .send()

        repeatMessage = message
    }

    private fun rescheduleRepeatForCurrentPosition() {
        val plan = _verseClipPlan.value
        if (plan != null) {
            scheduleRepeatForCurrentClip(plan)
            return
        }

        val timing = singleTrackTimingMetadata ?: return
        if (!timing.hasVerseTiming) return

        val vt = timing.getVerseAtPosition(player.currentPosition) ?: return

        scheduleRepeatForVerse(vt.startMs, vt.endMs)
    }

    private fun scheduleRepeatForCurrentClip(plan: VerseClipPlan) {
        repeatMessage?.cancel()

        if (!isClipPlanRepeatEligible()) return

        val currentIndex = player.exoPlayer.currentMediaItemIndex
        val item = plan.items.getOrNull(currentIndex) ?: return
        val startMs = item.startMs
        val endMs = item.endMs
        if (!isValidTimingWindow(startMs, endMs)) return

        val clipDurationMs = endMs - startMs
        val myGeneration = repeatScheduleGeneration

        val message = player.exoPlayer.createMessage { _, _ ->
            if (myGeneration != repeatScheduleGeneration || !isClipPlanRepeatEligible()) return@createMessage

            repeatRemainingPlaysForCurrentItem--
            player.exoPlayer.seekTo(currentIndex, 0L)
            scheduleRepeatForCurrentClip(plan)
        }

        val triggerMs = (clipDurationMs - 100L).coerceAtLeast(1L)

        message
            .setPosition(currentIndex, triggerMs)
            .setLooper(Looper.getMainLooper())
            .setDeleteAfterDelivery(true)
            .send()

        repeatMessage = message
    }

    private fun isSingleTrackRepeatEligible(): Boolean {
        return state.value.settings.audioOption == AudioOption.ONLY_QURAN &&
                repeatRemainingPlaysForCurrentItem > 0 &&
                _verseClipPlan.value == null &&
                singleTrackTimingMetadata != null
    }

    private fun isClipPlanRepeatEligible(): Boolean {
        return state.value.settings.audioOption == AudioOption.ONLY_QURAN &&
                repeatRemainingPlaysForCurrentItem > 0 &&
                _verseClipPlan.value != null
    }

    /**
     * Updates the current media item's metadata so the notification reflects the current verse.
     * Only needed for single-track mode where one media item spans the whole chapter.
     */
    private fun updateNotificationMetadata(chapterNo: Int, verseNo: Int) {
        scoped {
            val meta = buildMediaMetadata(chapterNo, verseNo).build()

            val realPlayer = player.exoPlayer
            val updated = realPlayer.currentMediaItem?.buildUpon()
                ?.setMediaMetadata(meta)
                ?.build()
                ?: return@scoped

            realPlayer.replaceMediaItem(realPlayer.currentMediaItemIndex, updated)
        }
    }

    /**
     * Called on media item transitions and seek discontinuities.
     * Parses the mediaId ("kind:chapterNo:verseNo") to update the current verse.
     * Only meaningful for clip-plan playlists where each item is a verse.
     */
    private fun checkVerseChanged(isAutoTransition: Boolean = false) {
        val mediaId = player.exoPlayer.currentMediaItem?.mediaId ?: return
        val firstColon = mediaId.indexOf(':')
        if (firstColon <= 0 || firstColon >= mediaId.lastIndex) return

        val secondColon = mediaId.indexOf(':', firstColon + 1)
        val isQuranClip: Boolean
        val chapter: Int
        val verse: Int

        if (secondColon == -1) {
            // Supports an already-built legacy clip queue ("chapter:verse").
            isQuranClip = true
            chapter = mediaId.substring(0, firstColon).toIntOrNull() ?: return
            verse = mediaId.substring(firstColon + 1).toIntOrNull() ?: return
        } else {
            if (secondColon >= mediaId.lastIndex || mediaId.indexOf(':', secondColon + 1) != -1) {
                return
            }
            isQuranClip = mediaId.startsWith(RecitationAudioKind.QURAN.type) &&
                    firstColon == RecitationAudioKind.QURAN.type.length
            chapter = mediaId.substring(firstColon + 1, secondColon).toIntOrNull() ?: return
            verse = mediaId.substring(secondColon + 1).toIntOrNull() ?: return
        }

        val resolved = ChapterVersePair(chapter, verse)
        if (resolved != state.value.currentVerse) {
            if (isAutoTransition && isRangeClipPlanLoaded && activeVerseSet == null) {
                player.pause()
                handlePlaybackEnded()
                return
            }

            sharedWordIndex.value = -1
            activeVerseSet?.syncToVerse(chapter, verse)

            updateState {
                copy(currentVerse = resolved)
            }

            if (_verseClipPlan.value == null) {
                updateNotificationMetadata(chapter, verse)
            }
        } else if (!isQuranClip && sharedWordIndex.value != -1) {
            sharedWordIndex.value = -1
        }
    }

    private fun handlePlaybackEnded() {
        val verseSet = activeVerseSet
        if (verseSet != null) {
            if (verseSet.advanceToNextRun()) {
                scoped {
                    playVerseSetRun(verseSet, isSameRun = false)
                }
                return
            }

            handleChapterPlaybackEnded()
            return
        }

        if (isRangeClipPlanLoaded) {
            scoped {
                val cv = state.value.currentVerse
                if (cv.isValid && cv.verseNo < repository().getChapterVerseCount(cv.chapterNo)) {
                    playChapter(cv.chapterNo, cv.verseNo + 1)
                    return@scoped
                }

                handleChapterPlaybackEnded()
            }
            return
        }

        handleChapterPlaybackEnded()
    }

    private fun handleChapterPlaybackEnded() {
        when (state.value.settings.audioEndBehaviour) {
            AudioEndBehaviour.STOP_PLAYBACK -> {
                // do nothing - playback has already ended, so just leave it at that.
            }

            AudioEndBehaviour.NEXT_CHAPTER -> scoped {
                // next verse logic will handle chapter transitions as well, so just try to go to the next verse.
                reciteNextVerse()
            }

            AudioEndBehaviour.REPEAT_CHAPTER -> scoped {
                val verseSet = activeVerseSet
                if (verseSet != null) {
                    val wasInFirstRun = verseSet.resetToStart()
                    playVerseSetRun(verseSet, isSameRun = wasInFirstRun)
                    return@scoped
                }

                val currentChapterNo = state.value.currentVerse.chapterNo

                if (repository().isVerseValid4Chapter(currentChapterNo, 1)) {
                    playChapter(currentChapterNo, 1)
                }
            }
        }
    }

    fun refreshLibrary() {
        mediaLibrarySession?.notifyChildrenChanged("root", Int.MAX_VALUE, null)
    }

    // ==================== Session callback & command dispatch ====================
    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                invalidateRepeatSchedule()
            }

            checkVerseChanged(isAutoTransition = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)

            if (player.isPlaying) {
                startVerseTracking()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                checkVerseChanged()

                if (player.isPlaying) {
                    startVerseTracking()
                }
            }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            if (player.isPlaying) {
                startVerseTracking()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackSnapshot(isBuffering = playbackState == Player.STATE_BUFFERING)

            if (playbackState == Player.STATE_ENDED) {
                handlePlaybackEnded()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateState {
                copy(
                    isPlaying = isPlaying,
                    pausedByHeadset = if (isPlaying) false else pausedByHeadset,
                )
            }

            if (isPlaying) {
                startVerseTracking()
            } else {
                stopTrackings()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Logger.saveError(error, "RecitationService.ExoPlayer")
            error.printStackTrace()

            if (RecitationExoPlayers.isOutOfMemoryError(error)) {
                // Leave the listener callback before stopping and replacing the player.
                Handler(Looper.getMainLooper()).post {
                    if (mediaLibrarySession == null) return@post
                    recoverFromPlaybackOom(error)
                }
            }
        }
    }

    private val mediaSessionCallback = object : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val connectionResult = MediaSession.ConnectionResult.AcceptedResultBuilder(
                session, controller
            ).build()

            val sessionCommands = connectionResult.availableSessionCommands.buildUpon()
                .apply {
                    ALL_PLAYER_ACTIONS.forEach { add(SessionCommand(it, Bundle.EMPTY)) }
                }.build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            command: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            dispatchCommand(command.customAction, args)

            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootItem = MediaItem.Builder()
                .setMediaId("root")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .setIsPlayable(false)
                        .setIsBrowsable(true)
                        .build()
                )
                .build()

            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch {
                try {
                    val children = mutableListOf<MediaItem>()
                    when (parentId) {
                        "root" -> {
                            children.add(
                                MediaItem.Builder()
                                    .setMediaId("surahs_root")
                                    .setMediaMetadata(
                                        MediaMetadata.Builder()
                                            .setTitle(getString(Res.string.strTitleReaderChapters))
                                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                                            .setIsPlayable(false)
                                            .setIsBrowsable(true)
                                            .build()
                                    )
                                    .build()
                            )
                            children.add(
                                MediaItem.Builder()
                                    .setMediaId("reciters_root")
                                    .setMediaMetadata(
                                        MediaMetadata.Builder()
                                            .setTitle(getString(Res.string.strTitleSelectReciter))
                                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS)
                                            .setIsPlayable(false)
                                            .setIsBrowsable(true)
                                            .build()
                                    )
                                    .build()
                            )
                        }

                        "surahs_root" -> {
                            buildItems(children, true) {
                                "chapter_$it"
                            }
                        }

                        "reciters_root" -> {
                            val reciters = RecitationModelManager
                                .getAllQuranModel()?.reciters.orEmpty()

                            reciters.forEach { reciter ->
                                children.add(
                                    MediaItem.Builder()
                                        .setMediaId("auto_reciter_${reciter.id}")
                                        .setMediaMetadata(
                                            MediaMetadata.Builder()
                                                .setTitle(reciter.getReciterName())
                                                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                                                .setIsPlayable(false)
                                                .setIsBrowsable(true)
                                                .build()
                                        )
                                        .build()
                                )
                            }
                        }

                        else -> {
                            if (parentId.startsWith("auto_reciter_")) {
                                val reciterId = parentId.removePrefix("auto_reciter_")

                                buildItems(children, false) {
                                    "chapter_${it}_reciter_${reciterId}"
                                }
                            }
                        }
                    }

                    future.set(LibraryResult.ofItemList(children, null))
                } catch (e: Exception) {
                    future.setException(e)
                }
            }
            return future
        }

        suspend fun buildItems(
            children: MutableList<MediaItem>,
            withArtist: Boolean,
            idBuilder: (Int) -> String
        ) =
            withContext(Dispatchers.IO) {
                val appLocale = appLocale()
                val artist = if (withArtist) buildArtist() else null

                for (i in QuranMeta.chapterRange) {
                    val name = repository().getChapterName(i)

                    children.add(
                        MediaItem.Builder()
                            .setMediaId(idBuilder(i))
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle("$i. $name")
                                    .setTitle(
                                        appLocale.format(
                                            $$"%1$d. %2$s",
                                            i,
                                            getString(Res.string.strLabelSurah, name)
                                        )
                                    )
                                    .apply {
                                        if (artist != null) {
                                            setArtist(artist)
                                        }
                                    }
                                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                    .setIsPlayable(true)
                                    .setIsBrowsable(false)
                                    .setArtworkUri(
                                        RecitationChapterArtwork.getChapterArtworkUri(
                                            this@RecitationService,
                                            i
                                        )
                                    )
                                    .build()
                            )
                            .build()
                    )
                }
            }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            return Futures.immediateFuture(LibraryResult.ofError(LibraryResult.RESULT_ERROR_NOT_SUPPORTED))
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<List<MediaItem>> {
            val autoItems = mediaItems.filter { it.mediaId.startsWith("auto_chapter_") }

            if (autoItems.isNotEmpty()) {
                val item = autoItems.first()
                val id = item.mediaId

                serviceScope.launch {
                    val chapterStr = if (id.contains("_reciter_")) {
                        val parts = id.removePrefix("auto_chapter_").split("_reciter_")
                        val chapterNo = parts[0].toIntOrNull()
                        val reciterId = parts.getOrNull(1)

                        if (reciterId != null) {
                            RecitationPreferences.setReciterId(reciterId)
                            RecitationPreferences.setAudioOption(AudioOption.ONLY_QURAN)

                            updateState {
                                copy(
                                    settings = settings.copy(
                                        reciter = reciterId,
                                        audioOption = AudioOption.ONLY_QURAN
                                    )
                                )
                            }
                        }

                        chapterNo
                    } else {
                        id.removePrefix("auto_chapter_").toIntOrNull()
                    }

                    if (chapterStr != null) {
                        clearMode()
                        playVerse(chapterStr, 1)
                    }
                }

                return Futures.immediateFuture(emptyList())
            }

            return super.onAddMediaItems(mediaSession, controller, mediaItems)
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()

            serviceScope.launch {
                try {
                    stateInitJob?.join()

                    val verse = state.value.currentVerse.takeIf { it.isValid }
                        ?: RecitationPreferences.getLastPlayedVerse()
                        ?: ChapterVersePair(1, 1)

                    if (!isForPlayback) {
                        val metadataItem = MediaItem.Builder()
                            .setMediaId("chapter_${verse.chapterNo}")
                            .setMediaMetadata(
                                buildMediaMetadata(
                                    verse.chapterNo,
                                    verse.verseNo
                                ).build()
                            )
                            .build()
                        future.set(
                            MediaSession.MediaItemsWithStartPosition(
                                listOf(metadataItem),
                                0,
                                0L
                            )
                        )
                        return@launch
                    }

                    clearMode()

                    when (val result = resolveChapterAudio(verse.chapterNo)) {
                        is ResolvedAudioResult.Resoved -> {
                            val queue = prepareChapterQueue(result, verse.chapterNo, verse.verseNo)
                            if (queue != null) {
                                future.set(queue)
                            } else {
                                future.setException(IllegalStateException("No audio for this chapter"))
                            }
                        }

                        is ResolvedAudioResult.Error -> future.setException(result.error)
                        is ResolvedAudioResult.Downloading -> {
                            future.setException(
                                IllegalStateException("Audio resolution ended without terminal result")
                            )
                        }
                    }
                } catch (e: Exception) {
                    future.setException(e)
                }
            }

            return future
        }
    }

    private fun dispatchCommand(action: String, args: Bundle) {
        when (action) {
            StartCommand.ACTION,
            SetAudioOptionCommand.ACTION,
            SetVerseGroupSizeCommand.ACTION,
            SetPlaybackSpeedCommand.ACTION,
            SetRepeatCommand.ACTION,
            SetAudioEndBehaviourCommand.ACTION,
            SetReciterCommand.ACTION,
            SeekToPositionCommand.ACTION -> {
                args.toPlayerCommand()?.let(::reduce)
            }

            StopCommand.ACTION -> reduce(StopCommand)
            PreviousVerseCommand.ACTION -> reduce(PreviousVerseCommand)
            NextVerseCommand.ACTION -> reduce(NextVerseCommand)
            ClearModeCommand.ACTION -> reduce(ClearModeCommand)
        }
    }

    private fun <T : BasePlayerCommand> reduce(cmd: T) = scoped {
        when (cmd) {
            is StartCommand -> {
                startWithMode(cmd.verse, cmd.mode)
            }

            is SetAudioOptionCommand -> {
                updateState { copy(settings = settings.copy(audioOption = cmd.audioOption)) }
                invalidateChapterPlayback()
                refreshLibrary()
            }

            is SetVerseGroupSizeCommand -> {
                invalidateChapterPlayback()
            }

            is SetPlaybackSpeedCommand -> {
                updateState { copy(settings = settings.copy(speed = cmd.speed)) }
                player.setPlaybackSpeed(cmd.speed)

                invalidateRepeatSchedule()
                rescheduleRepeatForCurrentPosition()
            }

            is SetRepeatCommand -> {
                updateState {
                    copy(settings = settings.copy(repeatCount = cmd.repeatCount))
                }

                player.repeatMode = Player.REPEAT_MODE_OFF
                invalidateRepeatSchedule()
                rescheduleRepeatForCurrentPosition()
            }

            is SetAudioEndBehaviourCommand -> {
                updateState { copy(settings = settings.copy(audioEndBehaviour = cmd.behaviour)) }
            }

            is SeekToPositionCommand -> seek(cmd.positionMs)
            is StopCommand -> stopMedia()
            is PreviousVerseCommand -> recitePreviousVerse()
            is NextVerseCommand -> reciteNextVerse()
            is ClearModeCommand -> clearMode()

            is SetReciterCommand -> {
                updateState {
                    copy(
                        settings = settings.copy(
                            reciter = if (cmd.kind == RecitationAudioKind.QURAN) cmd.reciter else settings.reciter,
                            translationReciter = if (cmd.kind == RecitationAudioKind.TRANSLATION) cmd.reciter else settings.translationReciter,
                        )
                    )
                }

                invalidateChapterPlayback()
                refreshLibrary()
            }
        }
    }

    private fun scoped(action: suspend CoroutineScope.() -> Unit) {
        serviceScope.launch { action() }
    }
}
