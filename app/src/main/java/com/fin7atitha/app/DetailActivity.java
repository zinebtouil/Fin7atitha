package com.fin7atitha.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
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
        findViewById(R.id.back).setOnClickListener(v -> finish());
        id = getIntent().getIntExtra("id", 0);
        findViewById(R.id.edit).setOnClickListener(v ->
                startActivity(new Intent(this, FormActivity.class).putExtra("id", id)));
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

    @Override protected void onResume() {
        super.onResume();
        Obj o = db.get(id);
        if (o == null) { finish(); return; }
        ((TextView) findViewById(R.id.nom)).setText(o.nom);
        ((TextView) findViewById(R.id.piece)).setText(o.piece);
        ((TextView) findViewById(R.id.emp)).setText(o.emplacement);
        ((TextView) findViewById(R.id.cat)).setText("Catégorie : " + o.categorie);
        ((TextView) findViewById(R.id.date)).setText("Rangé le " + new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(o.date)));
        ObjAdapter.show((ImageView) findViewById(R.id.img), o.photo);
        findViewById(R.id.img).setBackgroundColor(ObjAdapter.tint(o.categorie));
    }
}
