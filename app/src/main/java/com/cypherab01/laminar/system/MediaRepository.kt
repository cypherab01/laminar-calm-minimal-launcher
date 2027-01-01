package com.cypherab01.laminar.system

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaInfo(
    val title: String,
    val artist: String?,
    val art: ImageBitmap?,
    val isPlaying: Boolean,
    val packageName: String,
)

/** Tracks the most relevant active media session. Call [start]/[stop] with the UI lifecycle. */
class MediaRepository(private val context: Context) {
    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(context, MediaListenerService::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private val _media = MutableStateFlow<MediaInfo?>(null)
    val media: StateFlow<MediaInfo?> = _media.asStateFlow()

    private var controller: MediaController? = null
    private var started = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = pickController()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = pickController()
    }

    /** Session that isn't playing, and since when (elapsedRealtime). */
    private var idle: Pair<MediaSession.Token, Long>? = null
    private val republish = Runnable { publish() }

    /**
     * Whether the card should show for [c]. Apps often keep their session alive long after the music ended (until
     * they're swiped out of recents), so: playing → yes; paused → only for [PAUSED_SHOWN_MS], to resume it; else no.
     */
    private fun worthShowing(c: MediaController): Boolean {
        handler.removeCallbacks(republish)
        val state = c.playbackState
        when (state?.state) {
            PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING,
            PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING, PlaybackState.STATE_SKIPPING_TO_NEXT,
            PlaybackState.STATE_SKIPPING_TO_PREVIOUS, PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> {
                idle = null
                return true
            }
            PlaybackState.STATE_PAUSED -> Unit
            else -> return false
        }
        val now = SystemClock.elapsedRealtime()
        // First seen paused: the state says when it changed, so a pause from an hour ago is already old.
        val since = idle?.takeIf { it.first == c.sessionToken }?.second
            ?: state.lastPositionUpdateTime.takeIf { it in 1..now } ?: now
        idle = c.sessionToken to since
        val left = PAUSED_SHOWN_MS - (now - since)
        if (left <= 0) return false
        handler.postDelayed(republish, left)
        return true
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { pickController() }

    fun hasAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun start() {
        if (started || !hasAccess()) return
        runCatching {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
            started = true
        }
        pickController()
    }

    fun stop() {
        if (!started) return
        runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
        controller?.unregisterCallback(controllerCallback)
        controller = null
        handler.removeCallbacks(republish)
        idle = null // it may play and pause again unseen; the state's own time tells
        started = false
    }

    private fun pickController() {
        val sessions = runCatching { sessionManager.getActiveSessions(listenerComponent) }.getOrDefault(emptyList())
        val best = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull { it.metadata != null }
        if (best?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(controllerCallback)
            controller = best
            best?.registerCallback(controllerCallback, handler)
        }
        publish()
    }

    private fun publish() {
        val c = controller
        val meta = c?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
        if (c == null || title.isNullOrBlank() || !worthShowing(c)) {
            _media.value = null
            return
        }
        val art: Bitmap? = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        _media.value = MediaInfo(
            title = title,
            artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            art = art?.asImageBitmap(),
            isPlaying = c.playbackState?.state == PlaybackState.STATE_PLAYING,
            packageName = c.packageName,
        )
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun next() = controller?.transportControls?.skipToNext()
    fun previous() = controller?.transportControls?.skipToPrevious()

    /**
     * Opens the playing app at its now-playing screen: the session's own activity (what the media
     * notification opens), else the app's launcher activity.
     *
     * Since Android 14 a PendingIntent created by another app may only start an activity when the
     * sender (Laminar, in the foreground) explicitly allows it; without the option the launch is
     * silently blocked, which is why tapping the card did nothing.
     */
    fun openPlayer() {
        val c = controller ?: return
        val session = c.sessionActivity
        val sent = session != null && runCatching {
            session.send(context, 0, null, null, null, null, pendingIntentOptions())
        }.isSuccess
        if (!sent) {
            context.packageManager.getLaunchIntentForPackage(c.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?.let { runCatching { context.startActivity(it) } }
        }
    }

    private companion object {
        /** A paused player stays on home this long. */
        const val PAUSED_SHOWN_MS = 2 * 60_000L
    }

    private fun pendingIntentOptions(): Bundle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        val options = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= 36) {
            options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE)
        } else {
            @Suppress("DEPRECATION")
            options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
        }
        return options.toBundle()
    }
}
