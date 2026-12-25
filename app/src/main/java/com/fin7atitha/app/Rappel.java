package com.fin7atitha.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.util.concurrent.TimeUnit;

/** Notification pour les objets prêtés depuis trop longtemps. */
public class Rappel {
    private static final String CANAL = "prets";

    /** À appeler à l'ouverture de l'application. */
    public static void demarrer(Activity a) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(a,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(a, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        WorkManager.getInstance(a).enqueueUniquePeriodicWork("rappel_prets", ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(Verification.class, 1, TimeUnit.DAYS).build());
        verifier(a);
    }

    public static void verifier(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        SharedPreferences prefs = c.getSharedPreferences("prefs", Context.MODE_PRIVATE);
        nm.cancelAll();
        if (!prefs.getBoolean("rappel_actif", true)) return;
        int delai = prefs.getInt("rappel_jours", 3);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CANAL, "Objets prêtés",
                    NotificationManager.IMPORTANCE_HIGH));
        }
        PendingIntent ouvrir = PendingIntent.getActivity(c, 0, new Intent(c, LoginActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        try (Db db = new Db(c)) {
            for (Obj o : db.rechercher("", "pret", "recent")) {
                long jours = (System.currentTimeMillis() - o.preteDate) / 86400000L;
                if (jours < delai) continue;
                nm.notify(o.id, new NotificationCompat.Builder(c, CANAL)
                        .setSmallIcon(R.drawable.ic_box)
                        .setContentTitle("🤝 " + o.nom + " n’est pas encore rendu")
                        .setContentText(o.pretePar + " l’a depuis " + jours + " jours")
                        .setContentIntent(ouvrir)
                        .setAutoCancel(true)
                        .build());
            }
        }
    }

    public static class Verification extends Worker {
        public Verification(@NonNull Context c, @NonNull WorkerParameters p) { super(c, p); }
        @NonNull @Override public Result doWork() {
            verifier(getApplicationContext());
            return Result.success();
        }
    }
}