package com.talkspace.app.core.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Session et préférences (SharedPreferences). Mêmes clés que la version 1.0. */
public class Session {

    public static final int THEME_SYSTEME = 0;
    public static final int THEME_CLAIR = 1;
    public static final int THEME_SOMBRE = 2;

    private final SharedPreferences prefs;

    public Session(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences("emsichat_prefs", Context.MODE_PRIVATE);
    }

    public void ouvrir(long id, String email, boolean seSouvenir) {
        prefs.edit().putLong("user_id", id).putString("user_email", email)
                .putBoolean("remember_me", seSouvenir).apply();
    }

    public void fermer() {
        prefs.edit().remove("user_id").putBoolean("remember_me", false).apply();
    }

    public long utilisateurId() {
        return prefs.getLong("user_id", -1L);
    }

    public boolean connectee() {
        return utilisateurId() != -1L;
    }

    public boolean seSouvenir() {
        return prefs.getBoolean("remember_me", false);
    }

    public String dernierEmail() {
        return prefs.getString("user_email", "");
    }

    public int theme() {
        return prefs.getInt("theme_mode", THEME_SYSTEME);
    }

    public void definirTheme(int mode) {
        prefs.edit().putInt("theme_mode", mode).apply();
        appliquerTheme();
    }

    public void appliquerTheme() {
        int mode = theme();
        AppCompatDelegate.setDefaultNightMode(
                mode == THEME_CLAIR ? AppCompatDelegate.MODE_NIGHT_NO
                        : mode == THEME_SOMBRE ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public boolean notificationsActives() {
        return prefs.getBoolean("notif_enabled", true);
    }

    public void definirNotifications(boolean actives) {
        prefs.edit().putBoolean("notif_enabled", actives).apply();
    }

    public boolean reponsesDemo() {
        return prefs.getBoolean("reponses_demo", false);
    }

    public void definirReponsesDemo(boolean actives) {
        prefs.edit().putBoolean("reponses_demo", actives).apply();
    }

    // ---- Protection contre les essais répétés de mot de passe ----

    public long secondesDeBlocage() {
        long reste = prefs.getLong("bloque_jusqua", 0) - System.currentTimeMillis();
        // Au-delà de 30 s, l'horloge du téléphone a été modifiée : on ne bloque pas plus longtemps.
        return reste <= 0 || reste > 30_000 ? 0 : (reste + 999) / 1000;
    }

    public void noterEchec() {
        int echecs = prefs.getInt("echecs", 0) + 1;
        if (echecs >= 5) {
            prefs.edit().putInt("echecs", 0)
                    .putLong("bloque_jusqua", System.currentTimeMillis() + 30_000).apply();
        } else {
            prefs.edit().putInt("echecs", echecs).apply();
        }
    }

    public void effacerEchecs() {
        prefs.edit().remove("echecs").remove("bloque_jusqua").apply();
    }
}
