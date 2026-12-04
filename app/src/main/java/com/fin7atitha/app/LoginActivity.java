package com.fin7atitha.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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
        btn.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}
