package com.fin7atitha.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends AppCompatActivity {
    private Db db;
    private boolean ar;

    private final ActivityResultLauncher<String> creerCsv = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("text/csv"), uri -> ecrire(uri, db.exporterCsv()));
    private final ActivityResultLauncher<String> creerJson = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), uri -> ecrire(uri, db.exporterJson()));
    private final ActivityResultLauncher<String[]> ouvrir = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::restaurer);

    /** Texte français ou arabe selon la langue choisie. */
    private String t(String fr, String arabe) { return ar ? arabe : fr; }

    private void texte(int id, String valeur) { ((TextView) findViewById(id)).setText(valeur); }

    private void clic(int id, Runnable action) { findViewById(id).setOnClickListener(v -> action.run()); }

    private void message(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_settings);
        db = new Db(this);
        ar = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("arabic", false);
        getWindow().getDecorView().setLayoutDirection(ar ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        texte(R.id.titre, t("Paramètres", "الإعدادات"));
        texte(R.id.tCompte, t("👤  Compte", "👤  الحساب"));
        texte(R.id.tPref, t("⚙️  Préférences", "⚙️  التفضيلات"));
        texte(R.id.tData, t("💾  Mes données", "💾  بياناتي"));
        texte(R.id.tAbout, t("ℹ️  À propos", "ℹ️  حول التطبيق"));

        String[] p = db.profil();
        texte(R.id.profil, p == null ? "—" : p[0] + "\n" + p[1]);
        texte(R.id.mdp, t("Changer le mot de passe", "تغيير كلمة المرور"));
        texte(R.id.logout, t("Se déconnecter", "تسجيل الخروج"));
        texte(R.id.langue, t("Langue : Français", "اللغة : العربية"));
        texte(R.id.save, t("Créer une sauvegarde (JSON)", "إنشاء نسخة احتياطية"));
        texte(R.id.restore, t("Restaurer une sauvegarde", "استعادة نسخة احتياطية"));
        texte(R.id.csv, t("Exporter mes objets (CSV)", "تصدير الأغراض (CSV)"));
        texte(R.id.about, t("Fin 7atitha ? · version 1.0\nRetrouve où tu as rangé tes affaires.",
                "فين حطيتها ؟ · الإصدار 1.0\nاعرف أين وضعت أغراضك."));

        clic(R.id.back, this::finish);
        clic(R.id.mdp, this::changerMotDePasse);
        clic(R.id.logout, this::deconnecter);
        clic(R.id.langue, this::changerLangue);
        clic(R.id.save, () -> creerJson.launch("fin7atitha-sauvegarde.json"));
        clic(R.id.restore, () -> ouvrir.launch(new String[]{"application/json", "text/*"}));
        clic(R.id.csv, () -> creerCsv.launch("fin7atitha-objets.csv"));
        rappels();
    }

    // ---------- Rappels ----------
    private void rappels() {
        MaterialSwitch actif = findViewById(R.id.rappel);
        ChipGroup groupe = findViewById(R.id.delai);
        View titre = findViewById(R.id.delaiTitre);
        actif.setText(t("Rappels des objets prêtés", "التذكير بالأغراض المعارة"));
        texte(R.id.delaiTitre, t("Me prévenir après", "ذكرني بعد"));

        int[] jours = {0, 1, 3, 7};
        String[] noms = ar ? new String[]{"فورا", "يوم", "3 أيام", "7 أيام"}
                : new String[]{"Aussitôt", "1 jour", "3 jours", "7 jours"};
        int choisi = getSharedPreferences("prefs", MODE_PRIVATE).getInt("rappel_jours", 3);
        groupe.setSingleSelection(true);
        groupe.setSelectionRequired(true);
        for (int i = 0; i < jours.length; i++) {
            Chip c = (Chip) getLayoutInflater().inflate(R.layout.chip, groupe, false);
            c.setId(View.generateViewId());
            c.setText(noms[i]);
            groupe.addView(c);
            if (jours[i] == choisi) c.setChecked(true);
            final int j = jours[i];
            c.setOnClickListener(v -> {
                getSharedPreferences("prefs", MODE_PRIVATE).edit().putInt("rappel_jours", j).apply();
                Rappel.verifier(this);
            });
        }

        boolean on = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("rappel_actif", true);
        actif.setChecked(on);
        titre.setVisibility(on ? View.VISIBLE : View.GONE);
        groupe.setVisibility(on ? View.VISIBLE : View.GONE);
        actif.setOnCheckedChangeListener((bouton, coche) -> {
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("rappel_actif", coche).apply();
            titre.setVisibility(coche ? View.VISIBLE : View.GONE);
            groupe.setVisibility(coche ? View.VISIBLE : View.GONE);
            if (coche) Rappel.demarrer(this);
            else Rappel.verifier(this); // efface les notifications affichées
        });
    }

    // ---------- Compte ----------
    private EditText champ(LinearLayout boite, String indication) {
        EditText e = new EditText(this);
        e.setHint(indication);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        boite.addView(e);
        return e;
    }

    private void changerMotDePasse() {
        LinearLayout boite = new LinearLayout(this);
        boite.setOrientation(LinearLayout.VERTICAL);
        int marge = (int) (24 * getResources().getDisplayMetrics().density);
        boite.setPadding(marge, 0, marge, 0);
        EditText ancien = champ(boite, t("Mot de passe actuel", "كلمة المرور الحالية"));
        EditText nouveau = champ(boite, t("Nouveau (6 caractères minimum)", "الجديدة (6 أحرف على الأقل)"));
        EditText confirmation = champ(boite, t("Confirmer le nouveau", "تأكيد الجديدة"));
        new MaterialAlertDialogBuilder(this)
                .setTitle(t("Changer le mot de passe", "تغيير كلمة المرور"))
                .setView(boite)
                .setNegativeButton(t("Annuler", "إلغاء"), null)
                .setPositiveButton(t("Enregistrer", "حفظ"), (d, w) -> {
                    String n = nouveau.getText().toString();
                    if (n.length() < 6) message(t("Mot de passe trop court", "كلمة المرور قصيرة"));
                    else if (!n.equals(confirmation.getText().toString()))
                        message(t("Les deux mots de passe sont différents", "كلمتا المرور غير متطابقتين"));
                    else if (!db.changerMdp(ancien.getText().toString(), n))
                        message(t("Mot de passe actuel incorrect", "كلمة المرور الحالية خاطئة"));
                    else message(t("Mot de passe modifié", "تم تغيير كلمة المرور"));
                })
                .show();
    }

    private void deconnecter() {
        getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply();
        Rappel.verifier(this); // efface les notifications de ce compte
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private void changerLangue() {
        getSharedPreferences("prefs", MODE_PRIVATE).edit().putBoolean("arabic", !ar).apply();
        recreate();
    }

    // ---------- Données ----------
    private void ecrire(Uri uri, String contenu) {
        if (uri == null) return;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            out.write(contenu.getBytes(StandardCharsets.UTF_8));
            message(t("Fichier enregistré", "تم حفظ الملف"));
        } catch (Exception e) {
            message(t("Erreur pendant l’export", "خطأ أثناء التصدير"));
        }
    }

    private void restaurer(Uri uri) {
        if (uri == null) return;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            ByteArrayOutputStream tampon = new ByteArrayOutputStream();
            byte[] bloc = new byte[4096];
            int n;
            while ((n = in.read(bloc)) != -1) tampon.write(bloc, 0, n);
            int nb = db.importerJson(tampon.toString("UTF-8"));
            message(nb < 0 ? t("Fichier de sauvegarde invalide", "ملف غير صالح")
                    : nb + t(" objet(s) restauré(s)", " غرض مستعاد"));
        } catch (Exception e) {
            message(t("Impossible de lire la sauvegarde", "تعذرت قراءة النسخة"));
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 1) Rappel.verifier(this);
    }
}
