package com.ourds;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Notification access: media sessions (Spotify, YT Music, Bluetooth…) and the map's arrival time. */
public class MediaListener extends NotificationListenerService {
    @Override public void onListenerConnected() {
        Media.start(this);
        try { for (StatusBarNotification s : getActiveNotifications()) Nav.posted(s); } catch (Throwable ignored) { }
    }
    @Override public void onNotificationPosted(StatusBarNotification sbn) { try { Nav.posted(sbn); } catch (Throwable ignored) { } }
    @Override public void onNotificationRemoved(StatusBarNotification sbn) { try { Nav.removed(sbn); } catch (Throwable ignored) { } }
}
