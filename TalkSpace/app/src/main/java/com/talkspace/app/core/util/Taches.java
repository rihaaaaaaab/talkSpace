package com.talkspace.app.core.util;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Exécution hors du thread principal. Les accès SQLite passent tous par un seul thread,
 * ce qui garantit leur ordre ; les images et le réseau ont leur propre groupe de threads.
 */
public final class Taches {

    private static final ExecutorService BASE = Executors.newSingleThreadExecutor();
    private static final ExecutorService MEDIA = Executors.newFixedThreadPool(3);
    private static final Handler UI = new Handler(Looper.getMainLooper());

    private Taches() {
    }

    public static <T> void base(Callable<T> travail, Consumer<T> succes, Consumer<Exception> erreur) {
        lancer(BASE, travail, succes, erreur);
    }

    public static <T> void media(Callable<T> travail, Consumer<T> succes, Consumer<Exception> erreur) {
        lancer(MEDIA, travail, succes, erreur);
    }

    /** Écriture dont le résultat n'intéresse aucun écran. */
    public static void base(Runnable travail) {
        base(() -> {
            travail.run();
            return true;
        }, r -> { }, e -> { });
    }

    public static void plusTard(Runnable action, long delaiMs) {
        UI.postDelayed(action, delaiMs);
    }

    private static <T> void lancer(ExecutorService executeur, Callable<T> travail,
                                   Consumer<T> succes, Consumer<Exception> erreur) {
        executeur.execute(() -> {
            try {
                T resultat = travail.call();
                UI.post(() -> succes.accept(resultat));
            } catch (Exception e) {
                Log.e("TalkSpace", "Tâche en échec", e);
                UI.post(() -> erreur.accept(e));
            }
        });
    }
}
