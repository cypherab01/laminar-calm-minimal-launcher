package com.cypherab01.launcher.system

import android.service.notification.NotificationListenerService

/**
 * Exists only so Laminar may read active media sessions (MediaSessionManager requires an
 * enabled notification listener). Notifications themselves are not read or stored.
 */
class MediaListenerService : NotificationListenerService()
