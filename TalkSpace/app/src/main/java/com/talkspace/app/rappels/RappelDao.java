package com.talkspace.app.rappels;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.modele.Rappel;

import java.util.ArrayList;
import java.util.List;

public class RappelDao {

    private final TalkSpaceDatabase base;

    public RappelDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public RappelDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    public Rappel ajouter(long moi, String titre, long echeance, long conversation) {
        ContentValues v = new ContentValues();
        v.put("utilisateur_id", moi);
        v.put("titre", titre.trim());
        v.put("echeance", echeance);
        if (conversation > 0) v.put("conversation_id", conversation);
        long id = base.getWritableDatabase().insertOrThrow("rappel", null, v);
        return parId(id);
    }

    public Rappel parId(long id) {
        List<Rappel> r = lire("WHERE id = ?", String.valueOf(id));
        return r.isEmpty() ? null : r.get(0);
    }

    /** À faire d'abord (par échéance), puis terminés. */
    public List<Rappel> lister(long moi) {
        return lire("WHERE utilisateur_id = ? ORDER BY termine, echeance", String.valueOf(moi));
    }

    /** Rappels de tous les comptes à reprogrammer après un redémarrage du téléphone. */
    public List<Rappel> aVenir(long maintenant) {
        return lire("WHERE termine = 0 AND echeance > CAST(? AS INTEGER)", String.valueOf(maintenant));
    }

    public void terminer(long id, boolean termine) {
        ContentValues v = new ContentValues();
        v.put("termine", termine ? 1 : 0);
        base.getWritableDatabase().update("rappel", v, "id = ?", new String[]{String.valueOf(id)});
    }

    public void supprimer(long id) {
        base.getWritableDatabase().delete("rappel", "id = ?", new String[]{String.valueOf(id)});
    }

    private List<Rappel> lire(String condition, String arg) {
        List<Rappel> liste = new ArrayList<>();
        try (Cursor c = base.getReadableDatabase().rawQuery(
                "SELECT id, utilisateur_id, titre, echeance, COALESCE(conversation_id, -1), termine FROM rappel "
                        + condition, new String[]{arg})) {
            while (c.moveToNext()) {
                liste.add(new Rappel(c.getLong(0), c.getLong(1), c.getString(2), c.getLong(3),
                        c.getLong(4), c.getInt(5) == 1));
            }
        }
        return liste;
    }
}
