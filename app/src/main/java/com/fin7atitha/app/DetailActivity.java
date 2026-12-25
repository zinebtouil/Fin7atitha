package com.fin7atitha.app;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {
    private Db db;
    private int id;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_detail);
        db = new Db(this);
        boolean arabic = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("arabic", false);
        if (arabic) getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.favorite).setOnClickListener(v -> { db.basculerFavori(id); afficher(); });
        findViewById(R.id.returned).setOnClickListener(v -> { db.rendre(id); afficher(); Toast.makeText(this, "Objet marqué comme rendu", Toast.LENGTH_SHORT).show(); });
        id = getIntent().getIntExtra("id", 0);
        findViewById(R.id.edit).setOnClickListener(v ->
                startActivity(new Intent(this, FormActivity.class).putExtra("id", id)));
        if (arabic) {
            ((TextView)findViewById(R.id.favorite)).setText("☆ أضف إلى المفضلة");
            ((TextView)findViewById(R.id.returned)).setText("تم إرجاعه");
            ((TextView)findViewById(R.id.edit)).setText("تعديل");
            ((TextView)findViewById(R.id.del)).setText("حذف");
        }
        findViewById(R.id.del).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Supprimer cet objet ?")
                        .setMessage("Cette action est définitive.")
                        .setNegativeButton("Annuler", null)
                        .setPositiveButton("Supprimer", (d, w) -> {
                            db.supprimer(id);
                            Toast.makeText(this, "Objet supprimé", Toast.LENGTH_SHORT).show();
                            finish();
                        }).show());
    }

    /** Ouvre le lieu mémorisé dans une application de cartes. */
    private void ouvrirCarte(Obj o) {
        String point = o.lat + "," + o.lon;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + point + "?q=" + point)));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/maps/search/?api=1&query=" + point)));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, "Aucune application de cartes", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override protected void onResume() { super.onResume(); afficher(); }

    private void afficher() {
        Obj o = db.get(id);
        if (o == null) { finish(); return; }
        ((TextView) findViewById(R.id.nom)).setText(o.nom);
        View carte = findViewById(R.id.carte);
        carte.setVisibility(o.lat != null ? View.VISIBLE : View.GONE);
        carte.setOnClickListener(v -> ouvrirCarte(o));
        ((TextView) findViewById(R.id.piece)).setText(o.piece);
        ((TextView) findViewById(R.id.emp)).setText(o.emplacement);
        ((TextView) findViewById(R.id.cat)).setText("Catégorie : " + o.categorie);
        ((TextView) findViewById(R.id.date)).setText("Rangé le " + new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(o.date)));
        ObjAdapter.show((ImageView) findViewById(R.id.img), o.photo);
        findViewById(R.id.img).setBackgroundColor(ObjAdapter.tint(o.categorie));
        boolean ar = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("arabic", false);
        ((com.google.android.material.button.MaterialButton)findViewById(R.id.favorite)).setText(ar ? (o.favori ? "⭐ إزالة من المفضلة" : "☆ أضف إلى المفضلة") : (o.favori ? "⭐ Retirer des favoris" : "☆ Ajouter aux favoris"));
        TextView note = findViewById(R.id.note);
        note.setVisibility(o.note == null || o.note.trim().isEmpty() ? View.GONE : View.VISIBLE);
        note.setText((ar ? "📝 ملاحظات: " : "📝 Notes : ") + o.note);
        TextView loan = findViewById(R.id.loanInfo);
        boolean lent = o.pretePar != null && !o.pretePar.trim().isEmpty();
        loan.setVisibility(lent ? View.VISIBLE : View.GONE);
        findViewById(R.id.returned).setVisibility(lent ? View.VISIBLE : View.GONE);
        if (lent) {
            long days = Math.max(0, (System.currentTimeMillis() - o.preteDate) / 86400000L);
            loan.setText(ar ? ("🤝 أُعير إلى " + o.pretePar + " منذ " + days + " يوم") : ("🤝 Prêté à " + o.pretePar + " il y a " + days + (days > 1 ? " jours" : " jour")));
        }
    }
}