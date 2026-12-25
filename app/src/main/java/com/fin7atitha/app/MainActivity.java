package com.fin7atitha.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;



public class MainActivity extends AppCompatActivity {

    private final int[] ids = {
            R.id.tab_home,
            R.id.tab_search,
            R.id.tab_rooms,
            R.id.tab_cats
    };

    private final String[] modes = {
            "home", "search", "rooms", "cats"
    };

    private boolean arabe;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        setContentView(R.layout.activity_main);

        boolean arabic = getSharedPreferences("prefs", MODE_PRIVATE)
                .getBoolean("arabic", false);

        getWindow().getDecorView().setLayoutDirection(
                arabic
                        ? android.view.View.LAYOUT_DIRECTION_RTL
                        : android.view.View.LAYOUT_DIRECTION_LTR
        );

        arabe = arabic;

        if (arabic) {
            ViewGroup home = findViewById(R.id.tab_home);
            ViewGroup search = findViewById(R.id.tab_search);
            ViewGroup rooms = findViewById(R.id.tab_rooms);
            ViewGroup cats = findViewById(R.id.tab_cats);

            ((TextView) home.getChildAt(1)).setText("الرئيسية");
            ((TextView) search.getChildAt(1)).setText("بحث");
            ((TextView) rooms.getChildAt(1)).setText("المنزل");
            ((TextView) cats.getChildAt(1)).setText("الفئات");
        }

        for (int i = 0; i < ids.length; i++) {
            final int k = i;
            findViewById(ids[i]).setOnClickListener(v -> show(k));
        }

        findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(new Intent(this, FormActivity.class))
        );

        if (b == null) {
            show(0);
        }

        Rappel.demarrer(this);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 1) {
            Rappel.verifier(this);
        }
    }

    private void show(int k) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.container,
                        k == 0 ? new HomeFragment()
                                : k == 2 ? new HouseFragment()
                                : k == 3 ? new CatsFragment()
                                : ListFragment.of(modes[k])
                )
                .commit();

        for (int i = 0; i < ids.length; i++) {

            ViewGroup t = findViewById(ids[i]);
            boolean on = i == k;

            TextView lab = (TextView) t.getChildAt(1);

            lab.setTextColor(ContextCompat.getColor(
                    this,
                    on ? R.color.blue : R.color.mut
            ));

            lab.setTypeface(
                    null,
                    on
                            ? android.graphics.Typeface.BOLD
                            : android.graphics.Typeface.NORMAL
            );

            t.getChildAt(0).setAlpha(on ? 1f : 0.65f);
        }
    }

    public void openSearch() {
        show(1);
    }

    public void openRooms(String room) {
        HouseFragment.pendingRoom = room;
        show(2);
    }

    public void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // La langue a pu être changée dans les paramètres.
        if (arabe != getSharedPreferences("prefs", MODE_PRIVATE).getBoolean("arabic", false)) {
            recreate();
        }
    }
}