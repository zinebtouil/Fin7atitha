package com.fin7atitha.app;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CatsFragment extends Fragment {
    private static final String[] EM = {"📄", "🔌", "👕", "🔧", "🎁"};
    private Db db;
    private String sel;
    private LinearLayout grid;
    private TextView info;
    private RecyclerView rv;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        View v = i.inflate(R.layout.fragment_cats, c, false);
        db = new Db(requireContext());
        grid = v.findViewById(R.id.grid);
        info = v.findViewById(R.id.info);
        rv = v.findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        return v;
    }

    @Override public void onResume() { super.onResume(); draw(); }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(132), 1f);
        p.setMargins(dp(6), dp(6), dp(6), dp(6));
        return p;
    }

    private View tile(int k) {
        Context c = requireContext();
        String cat = Db.CATS[k];
        boolean on = cat.equals(sel);
        int n = db.parCategorie(cat).size();

        LinearLayout t = new LinearLayout(c);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(dp(18), dp(14), dp(16), dp(16));
        t.setLayoutParams(lp());
        GradientDrawable g = new GradientDrawable();
        g.setColor(ObjAdapter.tint(cat));
        g.setCornerRadius(dp(22));
        if (on) g.setStroke(dp(3), ContextCompat.getColor(c, R.color.blue));
        t.setBackground(g);

        TextView e = new TextView(c);
        e.setText(EM[k]);
        e.setTextSize(36);
        View sp = new View(c);
        TextView nom = new TextView(c);
        nom.setText(cat);
        nom.setTextSize(17);
        nom.setTypeface(null, Typeface.BOLD);
        nom.setTextColor(0xFF17183B);
        TextView nb = new TextView(c);
        nb.setText(n + (n > 1 ? " objets" : " objet"));
        nb.setTextSize(15);
        nb.setTextColor(0xFF17183B);

        t.addView(e);
        t.addView(sp, new LinearLayout.LayoutParams(1, 0, 1f));
        t.addView(nom);
        t.addView(nb);
        t.setOnClickListener(x -> { sel = cat; draw(); });
        return t;
    }

    private void draw() {
        Context c = requireContext();
        grid.removeAllViews();
        for (int i = 0; i < Db.CATS.length; i += 2) {
            LinearLayout r = new LinearLayout(c);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.addView(tile(i));
            if (i + 1 < Db.CATS.length) {
                r.addView(tile(i + 1));
            } else {
                View vide = new View(c);
                vide.setLayoutParams(lp());
                vide.setVisibility(View.INVISIBLE);
                r.addView(vide);
            }
            grid.addView(r);
        }
        if (sel == null) {
            info.setText("Touche une catégorie pour voir ses objets.");
            rv.setAdapter(null);
        } else {
            List<Obj> l = db.parCategorie(sel);
            info.setText(l.isEmpty() ? "Rien dans « " + sel + " » pour l’instant." : "Dans « " + sel + " »");
            rv.setAdapter(new ObjAdapter(l));
        }
    }
}