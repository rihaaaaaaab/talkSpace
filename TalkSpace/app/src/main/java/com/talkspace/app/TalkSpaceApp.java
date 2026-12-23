package com.talkspace.app;

import android.app.Application;

import com.talkspace.app.core.util.Session;
import com.talkspace.app.rappels.Notifications;

/** Point de départ du processus : thème enregistré et canaux de notification. */
public class TalkSpaceApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        new Session(this).appliquerTheme();
        Notifications.creerCanaux(this);
    }
}
