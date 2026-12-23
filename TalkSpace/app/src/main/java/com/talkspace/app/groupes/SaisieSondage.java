package com.talkspace.app.groupes;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.ui.Dialogues;

import java.util.ArrayList;
import java.util.List;

/** Création d'un sondage de deux à quatre options. */
public final class SaisieSondage {

    private static final int[] CHAMPS = {R.id.option1, R.id.option2, R.id.option3, R.id.option4};

    private SaisieSondage() {
    }

    public static void ouvrir(BaseActivity ecran, long discussion) {
        SondageDao dao = new SondageDao(ecran);
        long moi = ecran.moi();
        Dialogues.formulaire(ecran, R.string.nouveau_sondage, R.layout.dialogue_sondage, R.string.envoyer, vue -> {
            String question = Dialogues.lire(vue, R.id.question);
            List<String> options = new ArrayList<>();
            for (int champ : CHAMPS) {
                String o = Dialogues.lire(vue, champ);
                if (!o.isEmpty() && !options.contains(o)) options.add(o);
            }
            Dialogues.erreur(vue, R.id.bloc_question, question.isEmpty() ? R.string.champ_obligatoire : 0);
            Dialogues.erreur(vue, R.id.bloc_option2, options.size() < 2 ? R.string.deux_options : 0);
            if (question.isEmpty() || options.size() < 2) return false;
            ecran.ecrire(() -> dao.creer(discussion, moi, question, options));
            ecran.message(R.string.sondage_envoye);
            return true;
        });
    }
}
