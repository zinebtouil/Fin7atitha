package com.fin7atitha.app;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.io.File;
import java.io.FileOutputStream;

public class FormActivity extends AppCompatActivity {
    private Db db;
    private Obj o = new Obj();
    private boolean edit;
    private EditText nom;
    private ChipGroup gp, ge, gc;
    private ImageView img;
    private TextView err;

    private final ActivityResultLauncher<Void> cam = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(), bmp -> {
                if (bmp == null) return;
                try {
                    File f = new File(getFilesDir(), "img_" + System.currentTimeMillis() + ".png");
                    FileOutputStream os = new FileOutputStream(f);
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    os.close();
                    o.photo = f.getAbsolutePath();
                    ObjAdapter.show(img, o.photo);
                } catch (Exception e) {
                    err.setText("Impossible d’enregistrer la photo.");
                }
            });

    private void fill(ChipGroup g, String[] items) {
        g.removeAllViews();
        for (String s : items) {
            Chip c = (Chip) getLayoutInflater().inflate(R.layout.chip, g, false);
            c.setText(s);
            g.addView(c);
        }
    }

    private void pick(ChipGroup g, String s) {
        for (int i = 0; i < g.getChildCount(); i++) {
            Chip c = (Chip) g.getChildAt(i);
            if (c.getText().toString().equals(s)) c.setChecked(true);
        }
    }

    private String val(ChipGroup g) {
        int id = g.getCheckedChipId();
        return id == View.NO_ID ? null : ((Chip) g.findViewById(id)).getText().toString();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_form);
        db = new Db(this);
        nom = findViewById(R.id.nom); img = findViewById(R.id.img); err = findViewById(R.id.err);
        gp = findViewById(R.id.gp); ge = findViewById(R.id.ge); gc = findViewById(R.id.gc);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        ObjAdapter.show(img, null);
        fill(gp, Db.PIECES);
        fill(gc, Db.CATS);
        gp.setOnCheckedStateChangeListener((g, ids) -> {
            String p = val(gp);
            fill(ge, p == null ? new String[0] : Db.emplacements(p));
        });
        int id = getIntent().getIntExtra("id", 0);
        if (id != 0) {
            edit = true;
            o = db.get(id);
            ((TextView) findViewById(R.id.titre)).setText("Modifier l’objet");
            nom.setText(o.nom);
            ObjAdapter.show(img, o.photo);
            pick(gp, o.piece);
            pick(ge, o.emplacement);
            pick(gc, o.categorie);
        }
        findViewById(R.id.photo).setOnClickListener(v -> cam.launch(null));
        findViewById(R.id.save).setOnClickListener(v -> save());
    }

    private void save() {
        String p = val(gp), e = val(ge), c = val(gc);
        if (nom.getText().toString().trim().isEmpty() || p == null || e == null || c == null) {
            err.setText("Ajoute un nom et choisis la pièce, l’emplacement et la catégorie.");
            return;
        }
        o.nom = nom.getText().toString().trim();
        o.piece = p; o.emplacement = e; o.categorie = c;
        if (edit) db.modifier(o);
        else { o.date = System.currentTimeMillis(); db.ajouter(o); }
        Toast.makeText(this, edit ? "Objet modifié" : "Objet ajouté avec succès", Toast.LENGTH_SHORT).show();
        finish();
    }
}