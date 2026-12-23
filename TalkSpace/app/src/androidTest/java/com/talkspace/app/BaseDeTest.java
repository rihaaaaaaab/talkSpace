package com.talkspace.app;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.talkspace.app.auth.CompteDao;
import com.talkspace.app.core.db.TalkSpaceDatabase;

import org.junit.After;
import org.junit.Before;

/** Base SQLite en mémoire, neuve pour chaque test, avec trois comptes. */
public abstract class BaseDeTest {

    protected TalkSpaceDatabase base;
    protected long ana;
    protected long lina;
    protected long sara;

    @Before
    public void ouvrirBase() {
        base = new TalkSpaceDatabase(contexte(), null);
        CompteDao comptes = new CompteDao(base);
        ana = comptes.inscrire("Un", "Ana", "ana@test.ma", "motdepasse1", "Ville ?", "Rabat");
        lina = comptes.inscrire("Deux", "Lina", "lina@test.ma", "motdepasse1", "Ville ?", "Fès");
        sara = comptes.inscrire("Trois", "Sara", "sara@test.ma", "motdepasse1", "Ville ?", "Safi");
    }

    @After
    public void fermerBase() {
        base.close();
    }

    static Context contexte() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }
}
