package com.talkspace.app.rappels;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.talkspace.app.core.modele.Rappel;
import com.talkspace.app.core.util.Session;
import com.talkspace.app.core.util.Taches;

/** Affiche un rappel arrivé à échéance, et reprogramme les alarmes effacées par un redémarrage. */
public class RappelReceiver extends BroadcastReceiver {

    static final String SONNER = "com.talkspace.app.SONNER";
    static final String ID = "rappel_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        String action = intent.getAction();
        long id = intent.getLongExtra(ID, -1);
        PendingResult attente = goAsync();
        Taches.base(() -> {
            RappelDao dao = new RappelDao(app);
            if (SONNER.equals(action)) {
                Rappel r = dao.parId(id);
                // Un rappel personnel ne s'affiche que pour la personne connectée.
                if (r != null && !r.termine && r.utilisateurId == new Session(app).utilisateurId()) {
                    Notifications.rappel(app, r.id, r.titre, r.conversationId);
                }
            } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
                for (Rappel r : dao.aVenir(System.currentTimeMillis())) Alarmes.programmer(app, r);
            }
            return true;
        }, ok -> attente.finish(), e -> attente.finish());
    }
}
