package com.talkspace.app.rappels;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.modele.Rappel;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.util.Evenements;

import java.util.Calendar;

/** Création d'un rappel en trois étapes : titre, jour, heure. */
public final class SaisieRappel {

    private SaisieRappel() {
    }

    /** @param discussion discussion liée, ou -1 */
    public static void ouvrir(BaseActivity ecran, long discussion, String contexte) {
        String proposition = contexte.isEmpty() ? "" : ecran.getString(R.string.rappel_propose, contexte);
        Dialogues.texte(ecran, R.string.nouveau_rappel, R.string.titre_rappel, proposition,
                titre -> choisirJour(ecran, titre, discussion));
    }

    private static void choisirJour(BaseActivity ecran, String titre, long discussion) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.HOUR_OF_DAY, 1);
        DatePickerDialog jour = new DatePickerDialog(ecran, (v, an, mois, j) -> {
            c.set(an, mois, j);
            new TimePickerDialog(ecran, (t, h, m) -> {
                c.set(Calendar.HOUR_OF_DAY, h);
                c.set(Calendar.MINUTE, m);
                c.set(Calendar.SECOND, 0);
                c.set(Calendar.MILLISECOND, 0);
                enregistrer(ecran, titre, c.getTimeInMillis(), discussion);
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        jour.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        jour.show();
    }

    private static void enregistrer(BaseActivity ecran, String titre, long echeance, long discussion) {
        if (echeance <= System.currentTimeMillis()) {
            ecran.message(R.string.date_passee);
            return;
        }
        Context app = ecran.getApplicationContext();
        long moi = ecran.moi();
        ecran.charger(() -> {
            Rappel r = new RappelDao(app).ajouter(moi, titre, echeance, discussion);
            Alarmes.programmer(app, r);
            return true;
        }, ok -> {
            ecran.message(Notifications.autorisees(app)
                    ? R.string.rappel_enregistre : R.string.rappel_sans_notification);
            Evenements.donneesModifiees();
        });
    }
}
