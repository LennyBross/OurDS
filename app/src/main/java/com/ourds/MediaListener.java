package com.ourds;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Notification access: lets OurDS see the media sessions of Spotify, YT Music, Bluetooth music… */
public class MediaListener extends NotificationListenerService {
    @Override public void onListenerConnected() { Media.start(this); }
    @Override public void onNotificationPosted(StatusBarNotification sbn) { }
}
