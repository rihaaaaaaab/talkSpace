package com.talkspace.app.rappels;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.talkspace.app.core.modele.Rappel;

/** Programmation des rappels avec AlarmManager : ils sonnent même si l'application est fermée. */
final class Alarmes {

    private Alarmes() {
    }

    static void programmer(Context context, Rappel r) {
        AlarmManager alarmes = context.getSystemService(AlarmManager.class);
        PendingIntent action = action(context, r.id);
        // Depuis Android 12, l'heure exacte demande une autorisation ; sans elle, le système
        // peut décaler la sonnerie de quelques minutes.
        if (Build.VERSION.SDK_INT < 31 || alarmes.canScheduleExactAlarms()) {
            alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.echeance, action);
        } else {
            alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.echeance, action);
        }
    }

    static void annuler(Context context, long id) {
        context.getSystemService(AlarmManager.class).cancel(action(context, id));
    }

    private static PendingIntent action(Context context, long id) {
        return PendingIntent.getBroadcast(context, (int) id,
                new Intent(context, RappelReceiver.class).setAction(RappelReceiver.SONNER)
                        .putExtra(RappelReceiver.ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
