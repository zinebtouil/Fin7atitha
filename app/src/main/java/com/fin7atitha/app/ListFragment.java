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
    private String searchFilter = "tous", sort = "recent";
    private TextView sortView;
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
        if (requireContext().getSharedPreferences("prefs", android.content.Context.MODE_PRIVATE).getBoolean("arabic", false)) {
            v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            title.setText(mode.equals("search") ? "بحث" : mode.equals("rooms") ? "منزلي" : "الفئات");
            q.setHint("🔍 اكتب اسم الغرض");
        }
        empty = v.findViewById(R.id.empty);
        sortView = v.findViewById(R.id.sort);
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

        boolean arabicUi = requireContext().getSharedPreferences("prefs", android.content.Context.MODE_PRIVATE).getBoolean("arabic", false);
        title.setText(arabicUi ? (home ? "فين حطيتها ؟" : mode.equals("search") ? "بحث" : mode.equals("rooms") ? "منزلي" : "الفئات")
                : home ? "Fin 7atitha ?" : mode.equals("search") ? "Chercher" : mode.equals("rooms") ? "Ma maison" : "Catégories");

        if (mode.equals("search")) {
            q.setVisibility(View.VISIBLE);
            v.findViewById(R.id.searchFilters).setVisibility(View.VISIBLE);
            sortView.setVisibility(View.VISIBLE);
            ChipGroup searchChips = v.findViewById(R.id.searchChips);
            String[] labels = {"Tous", "⭐ Favoris", "🤝 Prêtés"};
            String[] keys = {"tous", "fav", "pret"};
            for (int j=0;j<labels.length;j++) {
                Chip ch = (Chip) i.inflate(R.layout.chip, searchChips, false);
                ch.setText(labels[j]); ch.setCheckable(true); searchChips.addView(ch);
                if (j==0) ch.setChecked(true);
                final String key=keys[j];
                ch.setOnClickListener(x -> { searchFilter=key; refresh(); });
            }
            sortView.setOnClickListener(x -> {
                sort = sort.equals("recent") ? "az" : sort.equals("az") ? "piece" : "recent";
                sortView.setText("Trier : " + (sort.equals("recent") ? "Récents" : sort.equals("az") ? "A–Z" : "Pièce"));
                refresh();
            });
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
        else if (mode.equals("search")) l = db.rechercher(k, searchFilter, sort);
        else if (mode.equals("rooms")) l = filter == null ? db.tous() : db.parPiece(filter);
        else l = filter == null ? db.tous() : db.parCategorie(filter);
        rv.setAdapter(new ObjAdapter(l, home));
        empty.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(mode.equals("search") && !k.isEmpty() ? "Aucun objet trouvé pour « " + k + " »"
                : "Rien ici pour l’instant. Appuie sur + pour ajouter un objet.");
    }
}