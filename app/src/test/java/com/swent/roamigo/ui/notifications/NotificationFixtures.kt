// AI assistance was used for implementation support.
package com.swent.roamigo.ui.notifications

import com.swent.roamigo.model.notification.Notification
import com.swent.roamigo.model.notification.NotificationEvent
import com.swent.roamigo.model.time.EPOCH
import kotlin.time.Instant

internal fun notificationFixture(
    uid: String,
    event: NotificationEvent,
    recipientUserId: String = "recipient",
    createdAt: Instant = Instant.EPOCH,
    isRead: Boolean = false,
): Notification =
    Notification(
        uid = uid,
        recipientUserId = recipientUserId,
        event = event,
        createdAt = createdAt,
        isRead = isRead,
    )
