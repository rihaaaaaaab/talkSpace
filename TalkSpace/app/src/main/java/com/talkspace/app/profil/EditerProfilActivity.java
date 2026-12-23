package com.talkspace.app.profil;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.talkspace.app.R;
import com.talkspace.app.auth.Validation;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.ui.AvatarView;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.ui.Feuille;
import com.talkspace.app.core.util.Fichiers;
import com.talkspace.app.core.util.Taches;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.time.LocalDate;
import java.util.Locale;

public class EditerProfilActivity extends BaseActivity {

    private Utilisateur utilisateur;
    private String photo;
    private Uri photoEnCours;
    private View racine;

    private final ActivityResultLauncher<PickVisualMediaRequest> galerie =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::importer);
    private final ActivityResultLauncher<Uri> camera =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), prise -> {
                if (prise) importer(photoEnCours);
            });

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_editer_profil);
        racine = findViewById(android.R.id.content);
        if (etat != null) {
            photo = etat.getString("photo");
            String encours = etat.getString("en_cours");
            photoEnCours = encours == null ? null : Uri.parse(encours);
        }
        MaterialAutoCompleteTextView statut = findViewById(R.id.statut);
        statut.setSimpleItems(getResources().getStringArray(R.array.statuts));
        findViewById(R.id.naissance).setOnClickListener(v -> choisirDate());
        findViewById(R.id.changer_photo).setOnClickListener(v -> choisirPhoto());
        findViewById(R.id.valider).setOnClickListener(v -> enregistrer());

        UtilisateurDao dao = new UtilisateurDao(this);
        charger(() -> dao.parId(moi()), u -> {
            utilisateur = u;
            // Après une rotation, Android a déjà restauré la saisie en cours.
            if (etat == null) {
                texte(R.id.prenom, u.prenom);
                texte(R.id.nom, u.nom);
                texte(R.id.bio, u.bio);
                texte(R.id.naissance, u.dateNaissance);
                statut.setText(u.statut, false);
            }
            if (photo == null) photo = u.photoUri;
            afficherPhoto();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        super.onSaveInstanceState(etat);
        etat.putString("photo", photo);
        if (photoEnCours != null) etat.putString("en_cours", photoEnCours.toString());
    }

    private void choisirPhoto() {
        Feuille feuille = new Feuille(this, getString(R.string.changer_photo))
                .option(R.drawable.ic_camera, R.string.prendre_photo, () -> {
                    photoEnCours = Fichiers.nouvellePhoto(this);
                    try {
                        camera.launch(photoEnCours);
                    } catch (android.content.ActivityNotFoundException e) {
                        message(R.string.aucune_application);
                    }
                })
                .option(R.drawable.ic_image, R.string.choisir_image, () -> galerie.launch(
                        new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        if (photo != null && !photo.isEmpty()) {
            feuille.option(R.drawable.ic_supprimer, R.string.retirer_photo, () -> {
                photo = "";
                afficherPhoto();
            });
        }
        feuille.afficher();
    }

    private void importer(Uri uri) {
        if (uri == null) return;
        Taches.media(() -> Fichiers.importerImage(getApplicationContext(), uri), adresse -> {
            photo = adresse;
            if (!isDestroyed()) afficherPhoto();
        }, e -> message(R.string.image_illisible));
    }

    private void afficherPhoto() {
        String nom = utilisateur == null ? "" : utilisateur.nomComplet();
        ((AvatarView) findViewById(R.id.avatar)).afficher(nom, photo);
    }

    private void choisirDate() {
        LocalDate d;
        String[] p = Dialogues.lire(racine, R.id.naissance).split("/");
        try {
            d = LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
        } catch (RuntimeException e) {
            d = LocalDate.now().minusYears(20);
        }
        DatePickerDialog dialogue = new DatePickerDialog(this, (v, an, mois, jour) -> texte(R.id.naissance,
                String.format(Locale.FRENCH, "%02d/%02d/%d", jour, mois + 1, an)),
                d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth());
        dialogue.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialogue.show();
    }

    private void enregistrer() {
        if (utilisateur == null) return;
        String prenom = Dialogues.lire(racine, R.id.prenom);
        String nom = Dialogues.lire(racine, R.id.nom);
        Dialogues.erreur(racine, R.id.bloc_prenom, Validation.nom(prenom) ? 0 : R.string.erreur_nom);
        Dialogues.erreur(racine, R.id.bloc_nom, Validation.nom(nom) ? 0 : R.string.erreur_nom);
        if (!Validation.nom(prenom) || !Validation.nom(nom)) return;
        String bio = Dialogues.lire(racine, R.id.bio);
        String statut = Dialogues.lire(racine, R.id.statut);
        String naissance = Dialogues.lire(racine, R.id.naissance);
        String nouvellePhoto = photo;
        UtilisateurDao dao = new UtilisateurDao(this);
        charger(() -> {
            dao.modifierProfil(utilisateur.id, nom, prenom, bio, statut, naissance, nouvellePhoto);
            if (!utilisateur.photoUri.equals(nouvellePhoto)) {
                Fichiers.supprimer(getApplicationContext(), utilisateur.photoUri);
            }
            return true;
        }, ok -> {
            message(R.string.profil_enregistre);
            finish();
        });
    }

    private void texte(int id, String valeur) {
        ((TextView) findViewById(id)).setText(valeur);
    }
}
