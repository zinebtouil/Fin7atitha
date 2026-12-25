package com.fin7atitha.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    private boolean inscription = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_login);
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        View nom = findViewById(R.id.nomL);
        Button btn = findViewById(R.id.btn), toggle = findViewById(R.id.toggle);
        toggle.setOnClickListener(v -> {
            inscription = !inscription;
            nom.setVisibility(inscription ? View.VISIBLE : View.GONE);
            btn.setText(inscription ? "Créer mon compte" : "Se connecter");
            toggle.setText(inscription ? "J’ai déjà un compte" : "Créer un compte");
        });

        Db db = new Db(this);
        btn.setOnClickListener(v -> {
            String n = ((EditText) findViewById(R.id.nom)).getText().toString().trim();
            String email = ((EditText) findViewById(R.id.email)).getText().toString().trim().toLowerCase();
            String mdp = ((EditText) findViewById(R.id.mdp)).getText().toString();

            if (email.isEmpty() || mdp.isEmpty() || (inscription && n.isEmpty())) {
                Toast.makeText(this, "Remplis tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }
            int uid = inscription ? db.inscrire(n, email, mdp) : db.connecter(email, mdp);
            if (uid == -1) {
                Toast.makeText(this, inscription ? "Cet email existe déjà" : "Email ou mot de passe incorrect",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            getSharedPreferences("session", MODE_PRIVATE).edit().putInt("uid", uid).apply();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}