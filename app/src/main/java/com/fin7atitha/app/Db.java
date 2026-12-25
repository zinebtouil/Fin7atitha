package com.fin7atitha.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

public class Db extends SQLiteOpenHelper {
    public static final String[] PIECES = {"Chambre", "Cuisine", "Salon", "Bureau", "Salle de bain"};
    private static final String[] EMOJIS = {"🛏️", "🍳", "🛋️", "💻", "🛁"};
    public static final String[] CATS = {"Documents", "Électronique", "Vêtements", "Outils", "Souvenirs"};

    public static String[] emplacements(String p) {
        switch (p) {
            case "Chambre": return new String[]{"Tiroir du bureau", "Armoire", "Sous le lit"};
            case "Cuisine": return new String[]{"Placard haut", "Tiroir à couverts"};
            case "Salon": return new String[]{"Meuble TV", "Bibliothèque"};
            case "Bureau": return new String[]{"Tiroir principal", "Boîte à documents"};
            case "Salle de bain": return new String[]{"Meuble sous lavabo"};
            default: return new String[]{"Placard", "Tiroir", "Étagère"}; // pièces ajoutées par l'utilisateur
        }
    }

    private final int uid;

    public Db(Context c) {
        super(c, "fin7atitha.db", null, 6);
        uid = c.getSharedPreferences("session", Context.MODE_PRIVATE).getInt("uid", 0);
    }

    // ---------- Création et mise à jour de la base ----------
    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE objet(id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT, piece TEXT, "
                + "emplacement TEXT, categorie TEXT, photo TEXT, date INTEGER, "
                + "favori INTEGER DEFAULT 0, note TEXT, prete_a TEXT, prete_date INTEGER DEFAULT 0, user_id INTEGER DEFAULT 0, lat REAL, lon REAL)");
        piecesEtUtilisateurs(d);
        tablePiecesPerso(d);
        // Données de démonstration pour découvrir les nouvelles fonctionnalités.
        ContentValues passeport = new ContentValues();
        passeport.put("nom", "Passeport"); passeport.put("piece", "Chambre");
        passeport.put("emplacement", "Tiroir du bureau"); passeport.put("categorie", "Documents");
        passeport.put("date", System.currentTimeMillis()); passeport.put("note", "À vérifier avant un voyage.");
        d.insert("objet", null, passeport);
        ContentValues perceuse = new ContentValues();
        perceuse.put("nom", "Perceuse"); perceuse.put("piece", "Bureau");
        perceuse.put("emplacement", "Tiroir principal"); perceuse.put("categorie", "Outils");
        perceuse.put("date", System.currentTimeMillis() - 86400000L * 5);
        perceuse.put("prete_a", "Youssef"); perceuse.put("prete_date", System.currentTimeMillis() - 86400000L * 3);
        d.insert("objet", null, perceuse);
    }

    @Override public void onUpgrade(SQLiteDatabase d, int ancienne, int nouvelle) {
        if (ancienne < 2) piecesEtUtilisateurs(d);
        if (ancienne < 3) {
            d.execSQL("ALTER TABLE objet ADD COLUMN favori INTEGER DEFAULT 0");
            d.execSQL("ALTER TABLE objet ADD COLUMN note TEXT");
            d.execSQL("ALTER TABLE objet ADD COLUMN prete_a TEXT");
            d.execSQL("ALTER TABLE objet ADD COLUMN prete_date INTEGER DEFAULT 0");
        }
        if (ancienne < 4) d.execSQL("ALTER TABLE objet ADD COLUMN user_id INTEGER DEFAULT 0");
        if (ancienne < 5) {
            d.execSQL("ALTER TABLE objet ADD COLUMN lat REAL");
            d.execSQL("ALTER TABLE objet ADD COLUMN lon REAL");
        }
        if (ancienne < 6) tablePiecesPerso(d);
    }

    /** Pièces ajoutées par les utilisateurs : chacun a les siennes. */
    private void tablePiecesPerso(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE IF NOT EXISTS piece_perso(user_id INTEGER, nom TEXT, emoji TEXT, UNIQUE(user_id, nom))");
    }

    private void piecesEtUtilisateurs(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE IF NOT EXISTS piece(id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT UNIQUE, emoji TEXT)");
        d.execSQL("CREATE TABLE IF NOT EXISTS utilisateur(id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT, "
                + "email TEXT UNIQUE, mdp TEXT)");
        for (int i = 0; i < PIECES.length; i++) {
            ContentValues v = new ContentValues();
            v.put("nom", PIECES[i]); v.put("emoji", EMOJIS[i]);
            d.insertWithOnConflict("piece", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    // ---------- Utilisateurs ----------
    private static String hash(String sel, String mdp) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest((sel + mdp).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : h) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    /** Retourne l'id du nouveau compte, ou -1 si l'email existe déjà. */
    public int inscrire(String nom, String email, String mdp) {
        String sel = UUID.randomUUID().toString();
        ContentValues v = new ContentValues();
        v.put("nom", nom); v.put("email", email); v.put("mdp", sel + ":" + hash(sel, mdp));
        int id = (int) getWritableDatabase().insert("utilisateur", null, v);
        // le premier compte récupère les objets qui n'ont pas encore de propriétaire
        if (id != -1) getWritableDatabase().execSQL("UPDATE objet SET user_id=? WHERE user_id=0", new Object[]{id});
        return id;
    }

    /** Retourne l'id de l'utilisateur, ou -1 si email ou mot de passe faux. */
    public int connecter(String email, String mdp) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, mdp FROM utilisateur WHERE email=?", new String[]{email})) {
            if (!c.moveToFirst()) return -1;
            String[] p = c.getString(1).split(":");
            return p.length == 2 && hash(p[0], mdp).equals(p[1]) ? c.getInt(0) : -1;
        }
    }

    /** {nom, email} de l'utilisateur connecté, ou null. */
    public String[] profil() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT nom, email FROM utilisateur WHERE id=" + uid, null)) {
            return c.moveToFirst() ? new String[]{c.getString(0), c.getString(1)} : null;
        }
    }

    /** Change le mot de passe. Retourne false si l'ancien est faux. */
    public boolean changerMdp(String ancien, String nouveau) {
        String[] p = profil();
        if (p == null || connecter(p[1], ancien) != uid) return false;
        String sel = UUID.randomUUID().toString();
        ContentValues v = new ContentValues();
        v.put("mdp", sel + ":" + hash(sel, nouveau));
        return getWritableDatabase().update("utilisateur", v, "id=" + uid, null) == 1;
    }

    // ---------- Pièces ----------
    /** Pièces de base puis pièces de l'utilisateur : chaque élément est {nom, emoji}. */
    public List<String[]> pieces() {
        List<String[]> l = new ArrayList<>();
        for (int i = 0; i < PIECES.length; i++) l.add(new String[]{PIECES[i], EMOJIS[i]});
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT nom, emoji FROM piece_perso WHERE user_id=" + uid + " ORDER BY rowid", null)) {
            while (c.moveToNext()) l.add(new String[]{c.getString(0), c.getString(1)});
        }
        return l;
    }

    public String[] nomsPieces() {
        List<String[]> p = pieces();
        String[] r = new String[p.size()];
        for (int i = 0; i < r.length; i++) r[i] = p.get(i)[0];
        return r;
    }

    public void ajouterPiece(String nom, String emoji) {
        for (String p : PIECES) if (p.equalsIgnoreCase(nom)) return;
        ContentValues v = new ContentValues();
        v.put("user_id", uid); v.put("nom", nom); v.put("emoji", emoji);
        getWritableDatabase().insertWithOnConflict("piece_perso", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void supprimerPiece(String nom) {
        getWritableDatabase().delete("piece_perso", "user_id=" + uid + " AND nom=?", new String[]{nom});
    }

    // ---------- Objets : écriture ----------
    private ContentValues cv(Obj o) {
        ContentValues v = new ContentValues();
        v.put("nom", o.nom); v.put("piece", o.piece); v.put("emplacement", o.emplacement);
        v.put("categorie", o.categorie); v.put("photo", o.photo); v.put("date", o.date);
        v.put("favori", o.favori ? 1 : 0); v.put("note", o.note);
        v.put("prete_a", o.pretePar); v.put("prete_date", o.preteDate);
        v.put("user_id", uid);
        v.put("lat", o.lat); v.put("lon", o.lon);
        return v;
    }

    public void ajouter(Obj o) { getWritableDatabase().insert("objet", null, cv(o)); }
    public void modifier(Obj o) { getWritableDatabase().update("objet", cv(o), "id=?", new String[]{String.valueOf(o.id)}); }
    public void supprimer(int id) { getWritableDatabase().delete("objet", "id=?", new String[]{String.valueOf(id)}); }

    /** Met ou retire l'étoile. */
    public void basculerFavori(int id) {
        getWritableDatabase().execSQL("UPDATE objet SET favori = 1 - favori WHERE id=?", new Object[]{id});
    }

    /** L'objet a été rendu : on efface le prêt. */
    public void rendre(int id) {
        getWritableDatabase().execSQL("UPDATE objet SET prete_a=NULL, prete_date=0 WHERE id=?", new Object[]{id});
    }

    // ---------- Objets : lecture ----------
    private static String txt(Cursor c, String col) { return c.getString(c.getColumnIndexOrThrow(col)); }
    private static long num(Cursor c, String col) { return c.getLong(c.getColumnIndexOrThrow(col)); }

    private List<Obj> query(String sel, String[] args, String ordre, String limite) {
        sel = "user_id=" + uid + (sel == null ? "" : " AND (" + sel + ")");
        List<Obj> l = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("objet", null, sel, args, null, null, ordre, limite)) {
            while (c.moveToNext()) {
                Obj o = new Obj();
                o.id = (int) num(c, "id");
                o.nom = txt(c, "nom"); o.piece = txt(c, "piece"); o.emplacement = txt(c, "emplacement");
                o.categorie = txt(c, "categorie"); o.photo = txt(c, "photo"); o.note = txt(c, "note");
                o.pretePar = txt(c, "prete_a");
                o.favori = num(c, "favori") == 1;
                o.date = num(c, "date"); o.preteDate = num(c, "prete_date");
                int iLat = c.getColumnIndexOrThrow("lat"), iLon = c.getColumnIndexOrThrow("lon");
                if (!c.isNull(iLat) && !c.isNull(iLon)) { o.lat = c.getDouble(iLat); o.lon = c.getDouble(iLon); }
                l.add(o);
            }
        }
        return l;
    }

    public Obj get(int id) {
        List<Obj> l = query("id=?", new String[]{String.valueOf(id)}, null, "1");
        return l.isEmpty() ? null : l.get(0);
    }
    public List<Obj> tous() { return query(null, null, "date DESC", null); }
    public List<Obj> derniers(int n) { return query(null, null, "date DESC", String.valueOf(n)); }
    public List<Obj> favoris() { return query("favori=1", null, "date DESC", null); }
    public List<Obj> parPiece(String p) { return query("piece=?", new String[]{p}, "date DESC", null); }
    public List<Obj> parCategorie(String c) { return query("categorie=?", new String[]{c}, "date DESC", null); }
    public List<Obj> rechercher(String m) { return rechercher(m, "tous", "recent"); }

    /**
     * Recherche avec filtre et tri.
     * filtre : "tous", "fav" (favoris) ou "pret" (objets prêtés)
     * tri    : "recent", "az" (A-Z) ou "piece"
     */
    public List<Obj> rechercher(String mot, String filtre, String tri) {
        List<String> args = new ArrayList<>();
        String w = "1=1";
        if (mot != null && !mot.trim().isEmpty()) {
            String k = "%" + mot.trim() + "%";
            w += " AND (nom LIKE ? OR piece LIKE ? OR emplacement LIKE ? OR note LIKE ?)";
            for (int i = 0; i < 4; i++) args.add(k);
        }
        if ("fav".equals(filtre)) w += " AND favori=1";
        if ("pret".equals(filtre)) w += " AND prete_a IS NOT NULL";
        String ordre = "az".equals(tri) ? "nom COLLATE NOCASE" : "piece".equals(tri) ? "piece, nom COLLATE NOCASE" : "date DESC";
        return query(w, args.toArray(new String[0]), ordre, null);
    }

    // ---------- Export et sauvegarde ----------
    private static String q(String s) { return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\""; }

    /** Texte CSV de tous les objets (s'ouvre dans Excel). */
    public String exporterCsv() {
        StringBuilder sb = new StringBuilder("nom;piece;emplacement;categorie;note;favori;prete_a;date\n");
        for (Obj o : tous()) {
            sb.append(q(o.nom)).append(';').append(q(o.piece)).append(';').append(q(o.emplacement)).append(';')
                    .append(q(o.categorie)).append(';').append(q(o.note)).append(';').append(o.favori ? 1 : 0).append(';')
                    .append(q(o.pretePar)).append(';').append(o.date).append('\n');
        }
        return sb.toString();
    }

    /** Sauvegarde complète en JSON (les photos ne sont pas incluses). */
    public String exporterJson() {
        try {
            JSONArray ps = new JSONArray(), os = new JSONArray();
            for (String[] p : pieces()) ps.put(new JSONObject().put("nom", p[0]).put("emoji", p[1]));
            for (Obj o : tous()) {
                os.put(new JSONObject().put("nom", o.nom).put("piece", o.piece).put("emplacement", o.emplacement)
                        .put("categorie", o.categorie).put("note", o.note == null ? "" : o.note)
                        .put("favori", o.favori).put("prete_a", o.pretePar == null ? JSONObject.NULL : o.pretePar)
                        .put("prete_date", o.preteDate).put("date", o.date)
                        .put("lat", o.lat).put("lon", o.lon)); // absents si aucun lieu
            }
            return new JSONObject().put("pieces", ps).put("objets", os).toString(2);
        } catch (Exception e) { return "{}"; }
    }

    /** Restaure une sauvegarde JSON. Retourne le nombre d'objets ajoutés, ou -1 si le fichier est invalide. */
    public int importerJson(String json) {
        try {
            JSONObject r = new JSONObject(json);
            JSONArray ps = r.getJSONArray("pieces"), os = r.getJSONArray("objets");
            for (int i = 0; i < ps.length(); i++) ajouterPiece(ps.getJSONObject(i).getString("nom"), ps.getJSONObject(i).getString("emoji"));
            int n = 0;
            for (int i = 0; i < os.length(); i++) {
                JSONObject j = os.getJSONObject(i);
                Obj o = new Obj();
                o.nom = j.getString("nom"); o.piece = j.getString("piece"); o.emplacement = j.getString("emplacement");
                o.categorie = j.getString("categorie"); o.note = j.optString("note", "");
                o.favori = j.optBoolean("favori", false);
                o.pretePar = j.isNull("prete_a") ? null : j.getString("prete_a");
                o.preteDate = j.optLong("prete_date", 0); o.date = j.optLong("date", System.currentTimeMillis());
                if (j.has("lat") && j.has("lon")) { o.lat = j.getDouble("lat"); o.lon = j.getDouble("lon"); }
                // on n'ajoute pas deux fois le même objet
                boolean existe = false;
                for (Obj x : query("nom=? AND date=?", new String[]{o.nom, String.valueOf(o.date)}, null, "1")) existe = true;
                if (!existe) { ajouter(o); n++; }
            }
            return n;
        } catch (Exception e) { return -1; }
    }
}