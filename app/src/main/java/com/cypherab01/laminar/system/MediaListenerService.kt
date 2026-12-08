package com.cypherab01.laminar.system

import android.service.notification.NotificationListenerService

/**
 * Exists only so Laminar may read active media sessions (MediaSessionManager requires an
 * enabled notification listener). Notifications themselves are not read or stored.
 */
class MediaListenerService : NotificationListenerService()
