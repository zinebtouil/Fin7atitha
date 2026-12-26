package com.fin7atitha.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;

public class HouseFragment extends Fragment {
    public static String pendingRoom;
    private final List<String[]> custom = new ArrayList<>();
    private static final String[][] DEF = {
            {"Salon", "🛋️"}, {"Cuisine", "🍳"}, {"Salle de bain", "🛁"}, {"Chambre", "🛏️"}, {"Bureau", "💻"}};
    private static final String[] EMOJIS = {"🚪", "🧺", "🌿", "🚗", "📦", "🧸", "👗", "📚", "🛠️", "🍽️"};

    private Db db;
    private String sel;
    private LinearLayout plan;
    private TextView info;
    private RecyclerView rv;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        View v = i.inflate(R.layout.fragment_house, c, false);
        db = new Db(requireContext());
        plan = v.findViewById(R.id.plan);
        info = v.findViewById(R.id.info);
        rv = v.findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        sel = pendingRoom;
        pendingRoom = null;
        v.findViewById(R.id.add).setOnClickListener(x -> dialogAjout());
        return v;
    }

    @Override public void onResume() { super.onResume(); draw(); }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    private int col(int id) { return ContextCompat.getColor(requireContext(), id); }

    private boolean isCustom(String nom) {
        for (String[] p : custom) if (p[0].equals(nom)) return true;
        return false;
    }

    private boolean existe(String nom) {
        for (String[] p : DEF) if (p[0].equalsIgnoreCase(nom)) return true;
        for (String[] p : custom) if (p[0].equalsIgnoreCase(nom)) return true;
        return false;
    }

    private LinearLayout row(int h) {
        LinearLayout r = new LinearLayout(requireContext());
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, h));
        return r;
    }

    private LinearLayout.LayoutParams lp(boolean vert) {
        LinearLayout.LayoutParams p = vert ? new LinearLayout.LayoutParams(-1, 0, 1f)
                : new LinearLayout.LayoutParams(0, -1, 1f);
        p.setMargins(dp(1), dp(1), dp(1), dp(1));
        return p;
    }

    private View tile(String[] p, boolean vert) {
        Context c = requireContext();
        boolean on = p[0].equals(sel);
        FrameLayout f = new FrameLayout(c);
        f.setBackgroundColor(on ? col(R.color.sun) : col(R.color.card));
        f.setLayoutParams(lp(vert));
        LinearLayout in = new LinearLayout(c);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setGravity(Gravity.CENTER);
        TextView e = new TextView(c); e.setText(p[1]); e.setTextSize(44); e.setGravity(Gravity.CENTER);
        TextView n = new TextView(c); n.setText(p[0]); n.setTextSize(17); n.setTypeface(null, Typeface.BOLD);
        n.setGravity(Gravity.CENTER);
        n.setTextColor(on ? 0xFF17183B : col(R.color.ink));
        in.addView(e); in.addView(n);
        f.addView(in, new FrameLayout.LayoutParams(-1, -1));
        TextView b = new TextView(c);
        b.setText(String.valueOf(db.parPiece(p[0]).size()));
        b.setTextSize(12); b.setTextColor(0xFFFFFFFF);
        b.setBackgroundResource(R.drawable.pill);
        b.setBackgroundTintList(ColorStateList.valueOf(col(R.color.blue)));
        b.setPadding(dp(8), 0, dp(8), 0);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        bp.setMargins(0, dp(8), dp(10), 0);
        f.addView(b, bp);
        f.setOnClickListener(x -> { sel = p[0]; draw(); });
        if (isCustom(p[0])) f.setOnLongClickListener(x -> { supprimer(p[0]); return true; });
        return f;
    }

    private void draw() {
        Context c = requireContext();
        plan.removeAllViews();
        // Les pièces ajoutées sont lues dans la base.
        custom.clear();
        List<String[]> toutes = db.pieces();
        custom.addAll(toutes.subList(Db.PIECES.length, toutes.size()));
        LinearLayout r1 = row(dp(230));
        r1.addView(tile(DEF[0], false));
        LinearLayout colonne = new LinearLayout(c);
        colonne.setOrientation(LinearLayout.VERTICAL);
        colonne.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
        colonne.addView(tile(DEF[1], true));
        colonne.addView(tile(DEF[2], true));
        r1.addView(colonne);
        plan.addView(r1);
        LinearLayout r2 = row(dp(112));
        r2.addView(tile(DEF[3], false));
        r2.addView(tile(DEF[4], false));
        plan.addView(r2);
        for (int i = 0; i < custom.size(); i += 2) {
            LinearLayout r = row(dp(112));
            r.addView(tile(custom.get(i), false));
            if (i + 1 < custom.size()) r.addView(tile(custom.get(i + 1), false));
            else {
                View sp = new View(c);
                sp.setBackgroundColor(col(R.color.card));
                sp.setLayoutParams(lp(false));
                r.addView(sp);
            }
            plan.addView(r);
        }
        if (sel == null) {
            info.setText("Touche une pièce pour voir ce qu’elle contient.");
            rv.setAdapter(null);
        } else {
            List<Obj> l = db.parPiece(sel);
            info.setText(l.isEmpty() ? "Rien dans « " + sel + " » pour l’instant." : "Dans « " + sel + " »");
            rv.setAdapter(new ObjAdapter(l));
        }
    }

    private void supprimer(String nom) {
        if (!db.parPiece(nom).isEmpty()) {
            Toast.makeText(getContext(), "Cette pièce contient des objets", Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Supprimer « " + nom + " » ?")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (d, w) -> {
                    db.supprimerPiece(nom);
                    if (nom.equals(sel)) sel = null;
                    draw();
                }).show();
    }

    private void dialogAjout() {
        Context c = requireContext();
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        EditText nom = new EditText(c);
        nom.setHint("Nom de la pièce (ex. Garage)");
        nom.setSingleLine(true);
        box.addView(nom);
        ChipGroup g = new ChipGroup(c);
        g.setSingleSelection(true);
        g.setSelectionRequired(true);
        for (String em : EMOJIS) {
            Chip ch = (Chip) LayoutInflater.from(c).inflate(R.layout.chip, g, false);
            ch.setText(em);
            g.addView(ch);
        }
        ((Chip) g.getChildAt(0)).setChecked(true);
        box.addView(g);
        new MaterialAlertDialogBuilder(c)
                .setTitle("Ajouter une pièce")
                .setView(box)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Ajouter", (d, w) -> {
                    String n = nom.getText().toString().trim();
                    if (n.isEmpty()) {
                        Toast.makeText(c, "Donne un nom à la pièce", Toast.LENGTH_SHORT).show();
                    } else if (existe(n)) {
                        Toast.makeText(c, "Cette pièce existe déjà", Toast.LENGTH_SHORT).show();
                    } else {
                        String em = ((Chip) g.findViewById(g.getCheckedChipId())).getText().toString();
                        db.ajouterPiece(n, em);
                        sel = n;
                        draw();
                    }
                }).show();
    }
}