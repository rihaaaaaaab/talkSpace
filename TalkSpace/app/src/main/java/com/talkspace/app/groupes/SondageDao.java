package com.talkspace.app.groupes;

import android.content.ContentValues;
import android.content.Context;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.chat.MessageDao;
import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.modele.Message;

import java.util.List;

/** Un sondage est un message de type SONDAGE accompagné de ses options. */
public class SondageDao {

    private final TalkSpaceDatabase base;

    public SondageDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public SondageDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    public long creer(long conversation, long moi, String question, List<String> options) {
        if (options.size() < 2) throw new IllegalArgumentException("Deux options minimum");
        SQLiteDatabase db = base.getWritableDatabase();
        db.beginTransaction();
        try {
            long id = new MessageDao(base).envoyer(conversation, moi, Message.SONDAGE, question, "", -1);
            if (id == -1) return -1;
            for (String libelle : options) {
                ContentValues v = new ContentValues();
                v.put("message_id", id);
                v.put("libelle", libelle);
                db.insertOrThrow("sondage_option", null, v);
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    /** Vote ou change de vote ; choisir de nouveau la même option retire la voix. */
    public boolean voter(long message, long moi, long option) {
        SQLiteDatabase db = base.getWritableDatabase();
        String[] ids = {String.valueOf(message), String.valueOf(moi), String.valueOf(option)};
        long autorise = DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM sondage_option o "
                + "JOIN message m ON m.id = o.message_id JOIN participant p ON p.conversation_id = m.conversation_id "
                + "WHERE m.id = ? AND p.utilisateur_id = ? AND o.id = ?", ids);
        if (autorise == 0) return false;
        if (db.delete("sondage_vote", "message_id = ? AND utilisateur_id = ? AND option_id = ?", ids) > 0) {
            return true;
        }
        ContentValues v = new ContentValues();
        v.put("message_id", message);
        v.put("utilisateur_id", moi);
        v.put("option_id", option);
        db.insertWithOnConflict("sondage_vote", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        return true;
    }
}
