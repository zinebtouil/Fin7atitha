package com.fin7atitha.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.CancellationSignal;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import java.io.InputStream;
import androidx.activity.result.PickVisualMediaRequest;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import com.google.android.material.textfield.TextInputEditText;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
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
                if (bmp != null) utiliserPhoto(bmp);
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> galerie = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) return;
                Bitmap bmp = lireImage(uri);
                if (bmp != null) utiliserPhoto(bmp);
                else err.setText("Impossible de lire cette image.");
            });

    // ---------- Lieu (GPS) ----------
    private final ActivityResultLauncher<String[]> permissionLieu = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), resultat -> {
                if (resultat.containsValue(true)) memoriserLieu();
                else err.setText("Autorise la localisation pour mémoriser le lieu.");
            });

    private boolean autorise(String permission) {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void memoriserLieu() {
        boolean precis = autorise(Manifest.permission.ACCESS_FINE_LOCATION);
        if (!precis && !autorise(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            permissionLieu.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        String source = precis && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        if (!lm.isProviderEnabled(source)) {
            err.setText("Active la localisation du téléphone.");
            return;
        }
        err.setText("");
        Toast.makeText(this, "Recherche de la position…", Toast.LENGTH_SHORT).show();
        try {
            LocationManagerCompat.getCurrentLocation(lm, source, new CancellationSignal(),
                    ContextCompat.getMainExecutor(this), lieu -> {
                        if (lieu == null) {
                            err.setText("Position introuvable, réessaie près d’une fenêtre.");
                            return;
                        }
                        o.lat = lieu.getLatitude();
                        o.lon = lieu.getLongitude();
                        ((TextView) findViewById(R.id.position)).setText("✅  Lieu mémorisé (toucher pour actualiser)");
                    });
        } catch (SecurityException e) {
            err.setText("Localisation refusée.");
        }
    }

    /** Enregistre la photo dans l'application, l'affiche et propose une catégorie. */
    private void utiliserPhoto(Bitmap bmp) {
        File f = new File(getFilesDir(), "img_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream os = new FileOutputStream(f)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
        } catch (Exception e) {
            err.setText("Impossible d’enregistrer la photo.");
            return;
        }
        o.photo = f.getAbsolutePath();
        ObjAdapter.show(img, o.photo);
        proposerCategorie(bmp);
    }

    /** Lit une image de la galerie, réduite et remise à l'endroit. */
    private Bitmap lireImage(Uri uri) {
        try {
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, opt);
            }
            opt.inSampleSize = 1;
            while (Math.max(opt.outWidth, opt.outHeight) / opt.inSampleSize > 1280) opt.inSampleSize *= 2;
            opt.inJustDecodeBounds = false;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, opt);
            }
            if (bmp == null) return null;
            int angle = 0;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                int sens = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                if (sens == ExifInterface.ORIENTATION_ROTATE_90) angle = 90;
                else if (sens == ExifInterface.ORIENTATION_ROTATE_180) angle = 180;
                else if (sens == ExifInterface.ORIENTATION_ROTATE_270) angle = 270;
            }
            if (angle == 0) return bmp;
            Matrix rotation = new Matrix();
            rotation.postRotate(angle);
            return Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), rotation, true);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- IA : proposer une catégorie à partir de la photo ----------
    private void proposerCategorie(Bitmap bmp) {
        ImageLabeler labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
        labeler.process(InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener(labels -> {
                    for (ImageLabel l : labels) {
                        android.util.Log.d("IA", l.getText() + " " + l.getConfidence());
                        String cat = categorie(l.getText());
                        if (cat != null) {
                            pick(gc, cat);
                            Toast.makeText(this, "IA : " + cat + " (" + l.getText() + ")", Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    Toast.makeText(this, "IA : catégorie non reconnue, choisis-la", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> err.setText("Analyse de la photo impossible."))
                .addOnCompleteListener(t -> labeler.close());
    }

    private String categorie(String label) {
        switch (label.toLowerCase(java.util.Locale.ROOT)) {
            case "paper": case "receipt": case "poster": return "Documents";
            case "mobile phone": case "computer": case "television": case "camera": return "Électronique";
            case "shoe": case "jeans": case "jacket": case "dress": return "Vêtements";
            case "tool": return "Outils";
            case "toy": case "statue": return "Souvenirs";
            default: return null;
        }
    }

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
        boolean arabic = getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("arabic", false);
        if (arabic) getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nom = findViewById(R.id.nom); img = findViewById(R.id.img); err = findViewById(R.id.err);
        gp = findViewById(R.id.gp); ge = findViewById(R.id.ge); gc = findViewById(R.id.gc);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        ObjAdapter.show(img, null);
        fill(gp, db.nomsPieces());
        fill(gc, Db.CATS);
        gp.setOnCheckedStateChangeListener((g, ids) -> {
            String p = val(gp);
            fill(ge, p == null ? new String[0] : Db.emplacements(p));
        });
        TextInputEditText note = findViewById(R.id.note);
        TextInputEditText loanTo = findViewById(R.id.loanTo);
        com.google.android.material.materialswitch.MaterialSwitch isLoaned = findViewById(R.id.isLoaned);
        View loanLayout = findViewById(R.id.loanLayout);
        isLoaned.setOnCheckedChangeListener((button, checked) -> loanLayout.setVisibility(checked ? View.VISIBLE : View.GONE));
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
            note.setText(o.note == null ? "" : o.note);
            if (o.pretePar != null && !o.pretePar.trim().isEmpty()) {
                isLoaned.setChecked(true);
                loanTo.setText(o.pretePar);
            }
        }
        findViewById(R.id.photo).setOnClickListener(v -> cam.launch(null));
        findViewById(R.id.galerie).setOnClickListener(v -> galerie.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        findViewById(R.id.save).setOnClickListener(v -> save());
        findViewById(R.id.position).setOnClickListener(v -> memoriserLieu());
        if (o.lat != null) ((TextView) findViewById(R.id.position)).setText("✅  Lieu mémorisé (toucher pour actualiser)");
        if (arabic) {
            ((TextView)findViewById(R.id.titre)).setText(edit ? "تعديل الغرض" : "إضافة غرض");
            ((TextView)findViewById(R.id.save)).setText("حفظ الغرض");
            ((TextInputEditText)findViewById(R.id.nom)).setHint("اسم الغرض");
            ((TextInputEditText)findViewById(R.id.note)).setHint("ملاحظات (اختياري)");
            ((com.google.android.material.materialswitch.MaterialSwitch)findViewById(R.id.isLoaned)).setText("هل تمت إعارته؟");
            ((TextInputEditText)findViewById(R.id.loanTo)).setHint("لمن أعرته؟");
        }
    }

    private void save() {
        String p = val(gp), e = val(ge), c = val(gc);
        if (nom.getText().toString().trim().isEmpty() || p == null || e == null || c == null) {
            err.setText("Ajoute un nom et choisis la pièce, l’emplacement et la catégorie.");
            return;
        }
        o.nom = nom.getText().toString().trim();
        o.piece = p; o.emplacement = e; o.categorie = c;
        o.note = ((TextInputEditText) findViewById(R.id.note)).getText().toString().trim();
        boolean loaned = ((com.google.android.material.materialswitch.MaterialSwitch) findViewById(R.id.isLoaned)).isChecked();
        String who = ((TextInputEditText) findViewById(R.id.loanTo)).getText().toString().trim();
        if (loaned && who.isEmpty()) { err.setText("Indique à qui l’objet est prêté."); return; }
        if (loaned) { if (o.pretePar == null || !o.pretePar.equals(who)) o.preteDate = System.currentTimeMillis(); o.pretePar = who; }
        else { o.pretePar = null; o.preteDate = 0; }
        if (edit) db.modifier(o);
        else { o.date = System.currentTimeMillis(); db.ajouter(o); }
        Toast.makeText(this, edit ? "Objet modifié" : "Objet ajouté avec succès", Toast.LENGTH_SHORT).show();
        finish();
    }
}