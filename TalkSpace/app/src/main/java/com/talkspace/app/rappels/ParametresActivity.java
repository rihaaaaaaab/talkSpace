package com.talkspace.app.rappels;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.CompoundButton;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.util.Session;
import com.talkspace.app.core.util.Taches;
import com.talkspace.app.profil.SecuriteDialogues;
import com.google.android.material.button.MaterialButtonToggleGroup;

public class ParametresActivity extends BaseActivity {

    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), accordee -> tester(false));

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_parametres);

        MaterialButtonToggleGroup theme = findViewById(R.id.theme);
        int mode = session.theme();
        theme.check(mode == Session.THEME_CLAIR ? R.id.theme_clair
                : mode == Session.THEME_SOMBRE ? R.id.theme_sombre : R.id.theme_systeme);
        theme.addOnButtonCheckedListener((groupe, id, coche) -> {
            if (!coche) return;
            session.definirTheme(id == R.id.theme_clair ? Session.THEME_CLAIR
                    : id == R.id.theme_sombre ? Session.THEME_SOMBRE : Session.THEME_SYSTEME);
        });

        CompoundButton notifications = findViewById(R.id.notifications);
        notifications.setChecked(session.notificationsActives());
        notifications.setOnCheckedChangeListener((b, oui) -> session.definirNotifications(oui));
        CompoundButton demo = findViewById(R.id.reponses_demo);
        demo.setChecked(session.reponsesDemo());
        demo.setOnCheckedChangeListener((b, oui) -> session.definirReponsesDemo(oui));

        UtilisateurDao dao = new UtilisateurDao(this);
        long moi = moi();
        CompoundButton activite = findViewById(R.id.activite);
        activite.setEnabled(false);
        charger(() -> dao.parId(moi), u -> {
            activite.setChecked(u.activiteVisible);
            activite.setEnabled(true);
            activite.setOnCheckedChangeListener((b, oui) ->
                    Taches.base(() -> dao.definirActiviteVisible(moi, oui)));
        });

        findViewById(R.id.tester).setOnClickListener(v -> tester(true));
        findViewById(R.id.mot_de_passe).setOnClickListener(v -> SecuriteDialogues.motDePasse(this));
        findViewById(R.id.question).setOnClickListener(v -> SecuriteDialogues.question(this));
        findViewById(R.id.support).setOnClickListener(v -> contacter());
    }

    private void tester(boolean demander) {
        if (Notifications.autorisees(this)) {
            Notifications.message(this, 0, getString(R.string.app_name), getString(R.string.notification_test));
        } else if (demander && Build.VERSION.SDK_INT >= 33 && session.notificationsActives()) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            message(R.string.notifications_bloquees);
        }
    }

    private void contacter() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:S.Oussahi@emsi.ma"))
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.objet_support));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            message(R.string.aucune_application);
        }
    }
}
