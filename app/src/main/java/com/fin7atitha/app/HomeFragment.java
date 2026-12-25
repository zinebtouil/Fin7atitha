package com.fin7atitha.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.List;

public class HomeFragment extends Fragment {
    private static final String[] EM = {"🛏️", "🍳", "🛋️", "💻", "🛁"};
    private Db db;
    private RecyclerView rv, favRv;
    private View empty, favTitle;
    private android.widget.TextView nb1, nb2, nb3;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        View v = i.inflate(R.layout.fragment_home, c, false);
        db = new Db(requireContext());
        rv = v.findViewById(R.id.rv);
        favRv = v.findViewById(R.id.favRv);
        favRv.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        v.findViewById(R.id.settings).setOnClickListener(x -> ((MainActivity) requireActivity()).openSettings());
        if (requireContext().getSharedPreferences("prefs", android.content.Context.MODE_PRIVATE).getBoolean("arabic", false)) {
            v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            ((android.widget.TextView)v.findViewById(R.id.fake)).setText("🔍 ابحث عن غرض...");
            ((android.widget.TextView)v.findViewById(R.id.homeTitle)).setText("فين حطيتها ؟");
            ((android.widget.TextView)v.findViewById(R.id.settings)).setText("⚙️");
        }
        empty = v.findViewById(R.id.empty);
        favTitle = v.findViewById(R.id.favTitle);
        nb1 = v.findViewById(R.id.nb1); nb2 = v.findViewById(R.id.nb2); nb3 = v.findViewById(R.id.nb3);
        if (requireContext().getSharedPreferences("prefs", android.content.Context.MODE_PRIVATE).getBoolean("arabic", false)) {
            ((android.widget.TextView) v.findViewById(R.id.lb1)).setText("الأغراض");
            ((android.widget.TextView) v.findViewById(R.id.lb2)).setText("المفضلة");
            ((android.widget.TextView) v.findViewById(R.id.lb3)).setText("المُعارة");
        }
        rv.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        v.findViewById(R.id.fake).setOnClickListener(x -> ((MainActivity) requireActivity()).openSearch());
        ChipGroup g = v.findViewById(R.id.rooms);
        for (int k = 0; k < Db.PIECES.length; k++) {
            final String p = Db.PIECES[k];
            Chip ch = (Chip) i.inflate(R.layout.chip, g, false);
            ch.setText(EM[k] + " " + p);
            ch.setCheckable(false);
            ch.setOnClickListener(x -> ((MainActivity) requireActivity()).openRooms(p));
            g.addView(ch);
        }
        return v;
    }

    @Override public void onResume() {
        super.onResume();
        List<Obj> l = db.derniers(5);
        rv.setAdapter(new ObjAdapter(l, true));
        List<Obj> favoris = db.favoris();
        favRv.setAdapter(new ObjAdapter(favoris, true));
        favTitle.setVisibility(favoris.isEmpty() ? View.GONE : View.VISIBLE);
        favRv.setVisibility(favoris.isEmpty() ? View.GONE : View.VISIBLE);
        nb1.setText(String.valueOf(db.tous().size()));
        nb2.setText(String.valueOf(favoris.size()));
        nb3.setText(String.valueOf(db.rechercher("", "pret", "recent").size()));
        empty.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
    }
}