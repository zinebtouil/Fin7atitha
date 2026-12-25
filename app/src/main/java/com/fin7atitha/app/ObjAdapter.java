package com.fin7atitha.app;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.util.List;

public class ObjAdapter extends RecyclerView.Adapter<ObjAdapter.H> {
    private final List<Obj> l;
    private final boolean card;

    public ObjAdapter(List<Obj> l) { this(l, false); }
    public ObjAdapter(List<Obj> l, boolean card) { this.l = l; this.card = card; }

    public static int tint(String c) {
        if (c == null) return 0xFFDDE1FF;
        switch (c) {
            case "Électronique": return 0xFFFFE9B0;
            case "Vêtements": return 0xFFCDEFE2;
            case "Outils": return 0xFFFFD9D4;
            case "Souvenirs": return 0xFFE7DAF7;
            default: return 0xFFDDE1FF;
        }
    }

    public static String emoji(String c) {
        if (c == null) return "📦";
        switch (c) {
            case "Documents": return "📄";
            case "Électronique": return "🔌";
            case "Vêtements": return "👕";
            case "Outils": return "🔧";
            case "Souvenirs": return "🎁";
            default: return "📦";
        }
    }

    public static void show(ImageView iv, String path) {
        if (path != null && new File(path).exists()) {
            iv.setPadding(0, 0, 0, 0);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageURI(Uri.fromFile(new File(path)));
        } else {
            iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            iv.setImageResource(R.drawable.ic_box);
            iv.post(() -> { int d = Math.min(iv.getWidth(), iv.getHeight()) / 4; iv.setPadding(d, d, d, d); });
        }
    }

    static class H extends RecyclerView.ViewHolder {
        ImageView img; TextView nom, lieu, emo;
        H(View v) {
            super(v);
            img = v.findViewById(R.id.img); nom = v.findViewById(R.id.nom);
            lieu = v.findViewById(R.id.lieu); emo = v.findViewById(R.id.emo);
        }
    }

    @NonNull @Override public H onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new H(LayoutInflater.from(p.getContext()).inflate(card ? R.layout.item_card : R.layout.item_obj, p, false));
    }

    @Override public void onBindViewHolder(@NonNull H h, int i) {
        Obj o = l.get(i);
        h.nom.setText((o.favori ? "⭐ " : "") + o.nom + (o.pretePar != null ? "  🤝" : ""));
        h.lieu.setText(card ? o.piece : o.piece + " › " + o.emplacement);
        show(h.img, o.photo);
        h.img.setBackgroundColor(tint(o.categorie));
        if (h.emo != null) {
            boolean photo = o.photo != null && new File(o.photo).exists();
            h.emo.setVisibility(photo ? View.GONE : View.VISIBLE);
            h.emo.setText(emoji(o.categorie));
            if (!photo) h.img.setImageDrawable(null);
        }
        h.itemView.setOnClickListener(v -> {
            Intent in = new Intent(v.getContext(), DetailActivity.class);
            in.putExtra("id", o.id);
            v.getContext().startActivity(in);
        });
    }

    @Override public int getItemCount() { return l.size(); }
}