package com.talkspace.app.core.util;

import java.util.concurrent.CopyOnWriteArrayList;

/** Prévient les écrans visibles qu'une donnée a changé. À utiliser depuis le thread principal. */
public final class Evenements {

    private static final CopyOnWriteArrayList<Runnable> ECOUTEURS = new CopyOnWriteArrayList<>();

    private Evenements() {
    }

    public static void ecouter(Runnable r) {
        ECOUTEURS.addIfAbsent(r);
    }

    public static void arreter(Runnable r) {
        ECOUTEURS.remove(r);
    }

    public static void donneesModifiees() {
        for (Runnable r : ECOUTEURS) r.run();
    }
}
