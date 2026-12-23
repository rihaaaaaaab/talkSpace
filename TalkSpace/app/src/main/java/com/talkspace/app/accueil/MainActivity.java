package com.talkspace.app.accueil;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.talkspace.app.R;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.profil.ProfilFragment;
import com.talkspace.app.rappels.RappelsFragment;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Accueil : quatre onglets reliés par la barre de navigation du bas. */
public class MainActivity extends BaseActivity {

    private BottomNavigationView navigation;

    private final ActivityResultLauncher<String> permission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), accordee -> { });

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_main);
        navigation = findViewById(R.id.navigation);
        navigation.setOnItemSelectedListener(item -> {
            afficher(onglet(item.getItemId()));
            return true;
        });
        navigation.setOnItemReselectedListener(item -> { });

        if (etat == null) {
            afficher(new DiscussionsFragment());
            demanderPermission();
            ouvrirDiscussionDemandee(getIntent());
        }

        UtilisateurDao dao = new UtilisateurDao(this);
        charger(() -> {
            boolean existe = dao.parId(moi()) != null;
            if (existe) dao.noterActivite(moi());
            return existe;
        }, existe -> {
            if (!existe) {
                session.fermer();
                ouvrirConnexion();
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        ouvrirDiscussionDemandee(intent);
    }

    /** Notification touchée : on ouvre la discussion, l'accueil restant derrière. */
    private void ouvrirDiscussionDemandee(Intent intent) {
        long id = intent.getLongExtra(ChatActivity.DISCUSSION, -1);
        if (id != -1) startActivity(ChatActivity.intent(this, id));
    }

    private static Fragment onglet(int id) {
        if (id == R.id.nav_contacts) return new ContactsFragment();
        if (id == R.id.nav_rappels) return new RappelsFragment();
        if (id == R.id.nav_profil) return new ProfilFragment();
        return new DiscussionsFragment();
    }

    private void afficher(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.contenu, fragment)
                .commit();
    }

    @Override
    protected void rafraichir() {
        if (navigation == null || !session.connectee()) return;
        ConversationDao dao = new ConversationDao(this);
        charger(() -> dao.nombreNonLues(moi()), n -> {
            BadgeDrawable badge = navigation.getOrCreateBadge(R.id.nav_discussions);
            badge.setVisible(n > 0);
            badge.setNumber(n);
        });
    }

    private void demanderPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
