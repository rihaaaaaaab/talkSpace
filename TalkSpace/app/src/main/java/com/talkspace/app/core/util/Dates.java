package com.talkspace.app.core.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Tous les formats de date affichés dans l'application. */
public final class Dates {

    public static final long JOUR_MS = 24 * 3600_000L;
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH);
    private static final DateTimeFormatter JOUR_SEMAINE = DateTimeFormatter.ofPattern("EEEE", Locale.FRENCH);
    private static final DateTimeFormatter COURT = DateTimeFormatter.ofPattern("dd/MM/yy", Locale.FRENCH);
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    private Dates() {
    }

    private static LocalDateTime local(long ms) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault());
    }

    public static long debutDuJour(long ms) {
        return local(ms).toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static boolean memeJour(long a, long b) {
        return local(a).toLocalDate().equals(local(b).toLocalDate());
    }

    public static String heure(long ms) {
        return local(ms).format(HEURE);
    }

    /** « Aujourd'hui », « Hier », « Lundi » ou « 3 mars 2026 ». */
    public static String jour(long ms, long maintenant) {
        LocalDate date = local(ms).toLocalDate();
        LocalDate auj = local(maintenant).toLocalDate();
        if (date.equals(auj)) return "Aujourd'hui";
        if (date.equals(auj.minusDays(1))) return "Hier";
        if (date.equals(auj.plusDays(1))) return "Demain";
        if (date.isBefore(auj) && date.isAfter(auj.minusDays(7))) {
            String j = date.format(JOUR_SEMAINE);
            return j.substring(0, 1).toUpperCase(Locale.FRENCH) + j.substring(1);
        }
        return date.format(LONG);
    }

    /** Format compact pour la liste des discussions. */
    public static String liste(long ms, long maintenant) {
        if (ms <= 0) return "";
        if (memeJour(ms, maintenant)) return heure(ms);
        LocalDate date = local(ms).toLocalDate();
        if (date.equals(local(maintenant).toLocalDate().minusDays(1))) return "Hier";
        return date.format(COURT);
    }

    public static String complet(long ms, long maintenant) {
        return jour(ms, maintenant) + " à " + heure(ms);
    }
}
