package com.fin7atitha.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class Db extends SQLiteOpenHelper {
    public static final String[] PIECES = {"Chambre", "Cuisine", "Salon", "Bureau", "Salle de bain"};
    public static final String[] CATS = {"Documents", "Électronique", "Vêtements", "Outils", "Souvenirs"};

    public static String[] emplacements(String p) {
        switch (p) {
            case "Chambre": return new String[]{"Tiroir du bureau", "Armoire", "Sous le lit"};
            case "Cuisine": return new String[]{"Placard haut", "Tiroir à couverts"};
            case "Salon": return new String[]{"Meuble TV", "Bibliothèque"};
            case "Bureau": return new String[]{"Tiroir principal", "Boîte à documents"};
            default: return new String[]{"Meuble sous lavabo"};
        }
    }

    public Db(Context c) { super(c, "fin7atitha.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE objet(id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT, piece TEXT, "
                + "emplacement TEXT, categorie TEXT, photo TEXT, date INTEGER)");
    }

    @Override public void onUpgrade(SQLiteDatabase d, int a, int b) { }

    private ContentValues cv(Obj o) {
        ContentValues v = new ContentValues();
        v.put("nom", o.nom); v.put("piece", o.piece); v.put("emplacement", o.emplacement);
        v.put("categorie", o.categorie); v.put("photo", o.photo); v.put("date", o.date);
        return v;
    }

    public void ajouter(Obj o) { getWritableDatabase().insert("objet", null, cv(o)); }
    public void modifier(Obj o) { getWritableDatabase().update("objet", cv(o), "id=?", new String[]{String.valueOf(o.id)}); }
    public void supprimer(int id) { getWritableDatabase().delete("objet", "id=?", new String[]{String.valueOf(id)}); }

    private List<Obj> query(String sel, String[] args, String limit) {
        List<Obj> l = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("objet", null, sel, args, null, null, "date DESC", limit)) {
            while (c.moveToNext()) {
                Obj o = new Obj();
                o.id = c.getInt(0); o.nom = c.getString(1); o.piece = c.getString(2);
                o.emplacement = c.getString(3); o.categorie = c.getString(4);
                o.photo = c.getString(5); o.date = c.getLong(6);
                l.add(o);
            }
        }
        return l;
    }

    public Obj get(int id) { List<Obj> l = query("id=?", new String[]{String.valueOf(id)}, "1"); return l.isEmpty() ? null : l.get(0); }
    public List<Obj> tous() { return query(null, null, null); }
    public List<Obj> derniers(int n) { return query(null, null, String.valueOf(n)); }
    public List<Obj> rechercher(String m) { String k = "%" + m + "%"; return query("nom LIKE ? OR piece LIKE ? OR emplacement LIKE ?", new String[]{k, k, k}, null); }
    public List<Obj> parPiece(String p) { return query("piece=?", new String[]{p}, null); }
    public List<Obj> parCategorie(String c) { return query("categorie=?", new String[]{c}, null); }
}
