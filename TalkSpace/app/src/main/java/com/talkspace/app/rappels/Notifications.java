package com.talkspace.app.rappels;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.talkspace.app.R;
import com.talkspace.app.accueil.MainActivity;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.util.Session;

/** Notifications locales : un canal pour les messages, un autre pour les rappels. */
public final class Notifications {

    private static final String MESSAGES = "emsichat_messages_channel";
    private static final String RAPPELS = "emsichat_rappels";

    /** Discussion affichée à l'écran : inutile de la notifier. */
    public static volatile long discussionVisible = -1;

    private Notifications() {
    }

    public static void creerCanaux(Context context) {
        NotificationManager gestionnaire = context.getSystemService(NotificationManager.class);
        gestionnaire.createNotificationChannel(new NotificationChannel(MESSAGES,
                context.getString(R.string.canal_messages), NotificationManager.IMPORTANCE_DEFAULT));
        gestionnaire.createNotificationChannel(new NotificationChannel(RAPPELS,
                context.getString(R.string.canal_rappels), NotificationManager.IMPORTANCE_HIGH));
    }

    public static void message(Context context, long discussion, String expediteur, String texte) {
        if (discussion == discussionVisible) return;
        afficher(context, MESSAGES, "message", (int) discussion, expediteur, texte, discussion);
    }

    public static void rappel(Context context, long id, String titre, long discussion) {
        afficher(context, RAPPELS, "rappel", (int) id, context.getString(R.string.rappel), titre, discussion);
    }

    public static void effacerMessage(Context context, long discussion) {
        NotificationManagerCompat.from(context).cancel("message", (int) discussion);
    }

    public static boolean autorisees(Context context) {
        return new Session(context).notificationsActives()
                && NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    private static void afficher(Context context, String canal, String categorie, int id,
                                 String titre, String texte, long discussion) {
        if (!new Session(context).notificationsActives()) return;
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;

        Intent intent = new Intent(context, MainActivity.class)
                // Une action propre à chaque notification évite qu'Android ne les confonde.
                .setAction(categorie + id)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(ChatActivity.DISCUSSION, discussion);
        PendingIntent ouverture = PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationManagerCompat.from(context).notify(categorie, id,
                new NotificationCompat.Builder(context, canal)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.bleu_marque))
                        .setContentTitle(titre)
                        .setContentText(texte)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(texte))
                        .setAutoCancel(true)
                        .setContentIntent(ouverture)
                        .build());
    }
}
