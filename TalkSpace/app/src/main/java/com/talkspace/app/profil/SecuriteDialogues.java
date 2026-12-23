package com.talkspace.app.profil;

import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.talkspace.app.R;
import com.talkspace.app.auth.CompteDao;
import com.talkspace.app.auth.Validation;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.ui.Dialogues;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

/** Changement du mot de passe et de la question secrète, tous deux protégés par le mot de passe actuel. */
public final class SecuriteDialogues {

    private SecuriteDialogues() {
    }

    public static void motDePasse(BaseActivity ecran) {
        AlertDialog[] d = new AlertDialog[1];
        d[0] = Dialogues.formulaire(ecran, R.string.changer_mot_de_passe, R.layout.dialogue_mot_de_passe,
                R.string.enregistrer, vue -> {
                    String ancien = brut(vue.findViewById(R.id.ancien));
                    String nouveau = brut(vue.findViewById(R.id.nouveau));
                    boolean valide = Validation.nouveauMotDePasse(nouveau);
                    boolean pareil = nouveau.equals(brut(vue.findViewById(R.id.confirmation)));
                    Dialogues.erreur(vue, R.id.bloc_nouveau, valide ? 0 : R.string.regle_mot_de_passe);
                    Dialogues.erreur(vue, R.id.bloc_confirmation, pareil ? 0 : R.string.erreur_confirmation);
                    if (!valide || !pareil) return false;
                    CompteDao dao = new CompteDao(ecran);
                    ecran.charger(() -> dao.changerMotDePasse(ecran.moi(), ancien, nouveau), ok -> {
                        if (ok) {
                            d[0].dismiss();
                            ecran.message(R.string.mot_de_passe_change);
                        } else {
                            Dialogues.erreur(vue, R.id.bloc_ancien, R.string.mot_de_passe_incorrect);
                        }
                    });
                    return false;
                });
    }

    public static void question(BaseActivity ecran) {
        AlertDialog[] d = new AlertDialog[1];
        d[0] = Dialogues.formulaire(ecran, R.string.modifier_question, R.layout.dialogue_question,
                R.string.enregistrer, vue -> {
                    String mdp = brut(vue.findViewById(R.id.ancien));
                    String question = Dialogues.lire(vue, R.id.question);
                    String reponse = Dialogues.lire(vue, R.id.reponse);
                    Dialogues.erreur(vue, R.id.bloc_reponse, reponse.isEmpty() ? R.string.champ_obligatoire : 0);
                    if (reponse.isEmpty()) return false;
                    CompteDao dao = new CompteDao(ecran);
                    ecran.charger(() -> dao.definirQuestion(ecran.moi(), mdp, question, reponse), ok -> {
                        if (ok) {
                            d[0].dismiss();
                            ecran.message(R.string.question_enregistree);
                        } else {
                            Dialogues.erreur(vue, R.id.bloc_ancien, R.string.mot_de_passe_incorrect);
                        }
                    });
                    return false;
                });
        MaterialAutoCompleteTextView liste = d[0].findViewById(R.id.question);
        String[] questions = ecran.getResources().getStringArray(R.array.questions_secretes);
        liste.setSimpleItems(questions);
        liste.setText(questions[0], false);
    }

    private static String brut(TextView champ) {
        return champ.getText().toString();
    }
}
