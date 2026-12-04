package com.fin7atitha.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private final int[] ids = {R.id.tab_home, R.id.tab_search, R.id.tab_rooms, R.id.tab_cats};
    private final String[] modes = {"home", "search", "rooms", "cats"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        for (int i = 0; i < ids.length; i++) {
            final int k = i;
            findViewById(ids[i]).setOnClickListener(v -> show(k));
        }
        findViewById(R.id.fab).setOnClickListener(v -> startActivity(new Intent(this, FormActivity.class)));
        if (b == null) show(0);
    }

    private void show(int k) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, k == 0 ? new HomeFragment() : k == 2 ? new HouseFragment() : k == 3 ? new CatsFragment() : ListFragment.of(modes[k])).commit();
        for (int i = 0; i < ids.length; i++) {
            ViewGroup t = findViewById(ids[i]);
            boolean on = i == k;
            TextView lab = (TextView) t.getChildAt(1);
            lab.setTextColor(ContextCompat.getColor(this, on ? R.color.blue : R.color.mut));
            lab.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            t.getChildAt(0).setAlpha(on ? 1f : 0.65f);
        }
    }

    public void openSearch() { show(1); }

    public void openRooms(String room) {
        HouseFragment.pendingRoom = room;
        show(2);
    }
}