package com.talkspace.app.chat;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.ui.Feuille;
import com.talkspace.app.core.util.Fichiers;
import com.talkspace.app.core.util.Taches;
import com.talkspace.app.groupes.SaisieSondage;
import com.talkspace.app.rappels.SaisieRappel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Tout ce que propose le bouton « trombone » : photo, image, fichier, emoji, sondage, rappel. */
class PiecesJointes {

    interface Envoi {
        void envoyer(String type, String contenu, String adresse);
    }

    private static final String CLE_PHOTO = "photo_en_cours";
    private static final String[] EMOJIS = {
            "😀", "😂", "😊", "😍", "😎", "🤔", "😅", "😢", "😡", "😴",
            "👍", "👎", "👏", "🙏", "💪", "👋", "🤝", "✌️", "🎉", "🔥",
            "❤️", "💙", "⭐", "✅", "❌", "⏰", "📚", "💻", "📝", "☕"
    };

    private final BaseActivity ecran;
    private final Envoi envoi;
    private Uri photo;

    private final ActivityResultLauncher<Uri> camera;
    private final ActivityResultLauncher<PickVisualMediaRequest> galerie;
    private final ActivityResultLauncher<String[]> documents;

    PiecesJointes(BaseActivity ecran, Bundle etat, Envoi envoi) {
        this.ecran = ecran;
        this.envoi = envoi;
        String memorisee = etat == null ? null : etat.getString(CLE_PHOTO);
        if (memorisee != null) photo = Uri.parse(memorisee);
        camera = ecran.registerForActivityResult(new ActivityResultContracts.TakePicture(), prise -> {
            if (prise) importerImage(photo);
        });
        galerie = ecran.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::importerImage);
        documents = ecran.registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importerDocument);
    }

    /** Android peut fermer l'application pendant la prise de vue : on retient où sera la photo. */
    void sauvegarder(Bundle etat) {
        if (photo != null) etat.putString(CLE_PHOTO, photo.toString());
    }

    void proposer(Conversation c, TextView saisie) {
        Feuille f = new Feuille(ecran, ecran.getString(R.string.joindre))
                .option(R.drawable.ic_camera, R.string.prendre_photo, () -> {
                    photo = Fichiers.nouvellePhoto(ecran);
                    try {
                        camera.launch(photo);
                    } catch (ActivityNotFoundException e) {
                        ecran.message(R.string.aucune_application);
                    }
                })
                .option(R.drawable.ic_image, R.string.choisir_image, () -> galerie.launch(
                        new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()))
                .option(R.drawable.ic_fichier, R.string.choisir_fichier, () -> documents.launch(new String[]{"*/*"}))
                .option(R.drawable.ic_emoji, R.string.inserer_emoji, () -> choisirEmoji(saisie));
        if (c.estGroupe()) {
            f.option(R.drawable.ic_sondage, R.string.nouveau_sondage, () -> SaisieSondage.ouvrir(ecran, c.id));
        }
        f.option(R.drawable.ic_rappel, R.string.creer_rappel, () -> SaisieRappel.ouvrir(ecran, c.id, c.titre))
                .afficher();
    }

    private void importerImage(Uri uri) {
        if (uri == null) return;
        Context app = ecran.getApplicationContext();
        Taches.media(() -> Fichiers.importerImage(app, uri),
                adresse -> envoi.envoyer(Message.IMAGE, "", adresse),
                e -> ecran.message(R.string.image_illisible));
    }

    private void importerDocument(Uri uri) {
        if (uri == null) return;
        Context app = ecran.getApplicationContext();
        Taches.media(() -> {
            String nom = Fichiers.nom(app, uri);
            return new String[]{nom, Fichiers.importerDocument(app, uri, nom)};
        }, r -> envoi.envoyer(Message.FICHIER, r[0], r[1]),
                e -> ecran.message(e instanceof Fichiers.FichierTropGros
                        ? R.string.fichier_trop_gros : R.string.fichier_illisible));
    }

    private void choisirEmoji(TextView saisie) {
        GridView grille = new GridView(ecran);
        grille.setNumColumns(6);
        AlertDialog dialogue = new MaterialAlertDialogBuilder(ecran)
                .setTitle(R.string.inserer_emoji).setView(grille)
                .setNegativeButton(R.string.fermer, null).create();
        grille.setAdapter(new ArrayAdapter<>(ecran, R.layout.item_emoji, EMOJIS));
        grille.setOnItemClickListener((p, v, i, id) -> {
            int position = Math.max(0, saisie.getSelectionStart());
            saisie.getEditableText().insert(position, EMOJIS[i]);
            dialogue.dismiss();
        });
        dialogue.show();
    }

    static void ouvrir(BaseActivity ecran, Message m) {
        Uri uri = Fichiers.partage(ecran, m.mediaUri);
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, ecran.getContentResolver().getType(uri))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            ecran.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            ecran.message(R.string.aucune_application);
        }
    }

    static void joindre(Context context, Intent intent, String adresse) {
        Uri uri = Fichiers.partage(context, adresse);
        String type = context.getContentResolver().getType(uri);
        intent.setType(type == null ? "*/*" : type)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .setClipData(ClipData.newRawUri("", uri));
    }
}
