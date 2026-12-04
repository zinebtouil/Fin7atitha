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
    private RecyclerView rv;
    private View empty;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        View v = i.inflate(R.layout.fragment_home, c, false);
        db = new Db(requireContext());
        rv = v.findViewById(R.id.rv);
        empty = v.findViewById(R.id.empty);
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
        empty.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
    }
}