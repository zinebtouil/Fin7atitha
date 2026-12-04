package com.fin7atitha.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.List;

public class ListFragment extends Fragment {
    public static String pendingRoom;
    private String mode, filter;
    private RecyclerView rv;
    private TextView empty;
    private EditText q;
    private Db db;

    public static ListFragment of(String m) {
        ListFragment f = new ListFragment();
        Bundle b = new Bundle();
        b.putString("m", m);
        f.setArguments(b);
        return f;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        View v = i.inflate(R.layout.fragment_list, c, false);
        mode = getArguments().getString("m");
        db = new Db(requireContext());
        TextView title = v.findViewById(R.id.title);
        q = v.findViewById(R.id.q);
        empty = v.findViewById(R.id.empty);
        rv = v.findViewById(R.id.rv);
        boolean home = mode.equals("home");

        if (home) {
            rv.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
            rv.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            rv.setPadding(rv.getPaddingLeft(), rv.getPaddingTop(), rv.getPaddingRight(), 0);
            v.findViewById(R.id.greet).setVisibility(View.VISIBLE);
            v.findViewById(R.id.section).setVisibility(View.VISIBLE);
            v.findViewById(R.id.section2).setVisibility(View.VISIBLE);
            v.findViewById(R.id.scroll2).setVisibility(View.VISIBLE);
            View fake = v.findViewById(R.id.fake);
            fake.setVisibility(View.VISIBLE);
            fake.setOnClickListener(x -> ((MainActivity) requireActivity()).openSearch());
            ChipGroup h = v.findViewById(R.id.chipsHome);
            String[] em = {"🛏️", "🍳", "🛋️", "💻", "🛁"};
            for (int k = 0; k < Db.PIECES.length; k++) {
                final String p = Db.PIECES[k];
                Chip ch = (Chip) i.inflate(R.layout.chip, h, false);
                ch.setText(em[k] + " " + p);
                ch.setCheckable(false);
                ch.setOnClickListener(x -> ((MainActivity) requireActivity()).openRooms(p));
                h.addView(ch);
            }
        } else {
            rv.setLayoutManager(new LinearLayoutManager(getContext()));
        }

        title.setText(home ? "Fin 7atitha ?" : mode.equals("search") ? "Chercher" : mode.equals("rooms") ? "Ma maison" : "Catégories");

        if (mode.equals("search")) {
            q.setVisibility(View.VISIBLE);
            q.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence a, int b, int c, int d) { }
                public void onTextChanged(CharSequence a, int b, int c, int d) { }
                public void afterTextChanged(Editable e) { refresh(); }
            });
        }

        if (mode.equals("rooms") || mode.equals("cats")) {
            v.findViewById(R.id.scroll).setVisibility(View.VISIBLE);
            ChipGroup g = v.findViewById(R.id.chips);
            g.setSingleSelection(true);
            for (String s2 : mode.equals("rooms") ? Db.PIECES : Db.CATS) {
                Chip ch = (Chip) i.inflate(R.layout.chip, g, false);
                ch.setText(s2);
                g.addView(ch);
                if (mode.equals("rooms") && s2.equals(pendingRoom)) { ch.setChecked(true); filter = s2; }
            }
            pendingRoom = null;
            g.setOnCheckedStateChangeListener((grp, ids) -> {
                filter = ids.isEmpty() ? null : ((Chip) grp.findViewById(ids.get(0))).getText().toString();
                refresh();
            });
        }
        return v;
    }

    @Override public void onResume() { super.onResume(); refresh(); }

    private void refresh() {
        List<Obj> l;
        String k = q.getText().toString().trim();
        boolean home = mode.equals("home");
        if (home) l = db.derniers(5);
        else if (mode.equals("search")) l = k.isEmpty() ? db.tous() : db.rechercher(k);
        else if (mode.equals("rooms")) l = filter == null ? db.tous() : db.parPiece(filter);
        else l = filter == null ? db.tous() : db.parCategorie(filter);
        rv.setAdapter(new ObjAdapter(l, home));
        empty.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(mode.equals("search") && !k.isEmpty() ? "Aucun objet trouvé pour « " + k + " »"
                : "Rien ici pour l’instant. Appuie sur + pour ajouter un objet.");
    }
}