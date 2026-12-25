package com.fin7atitha.app;

public class Obj {
    public int id;
    public String nom, piece, emplacement, categorie, photo;
    public String note;       // notes facultatives
    public String pretePar;   // null = pas prêté, sinon le nom de la personne ("" si inconnu)
    public boolean favori;
    public long date;         // date d'ajout
    public long preteDate;    // date du prêt
    public Double lat, lon;   // lieu mémorisé, null si aucun
}