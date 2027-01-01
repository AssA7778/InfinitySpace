package io.virtualapp.settings;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.lody.virtual.diagnostics.Diagnostics;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import io.virtualapp.R;

public final class DiagnosticsActivity extends Activity {
    private static final int EXPORT = 10;
    private String report;

    private String currentReport() {
        return "Infinity Space " + io.virtualapp.BuildConfig.VERSION_NAME + "\n"
                + Diagnostics.report(getApplicationContext());
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_diagnostics);
        TextView details = findViewById(R.id.diagnostic_text);
        Button copy = findViewById(R.id.diagnostic_copy);
        Button export = findViewById(R.id.diagnostic_export);
        copy.setOnClickListener(v -> {
            ClipData clip = ClipData.newPlainText("Diagnostics", report);
            if (Build.VERSION.SDK_INT >= 24) {
                PersistableBundle extras = new PersistableBundle();
                extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
                clip.getDescription().setExtras(extras);
            }
            try {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(clip);
                notifyUser(R.string.diagnostic_copied);
            } catch (RuntimeException unavailable) {
                notifyUser(R.string.diagnostic_failed);
            }
        });
        export.setOnClickListener(v -> {
            Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                    .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                    .putExtra(Intent.EXTRA_TITLE, "InfinitySpace-diagnostics.txt");
            try {
                startActivityForResult(save, EXPORT);
            } catch (RuntimeException unavailable) {
                notifyUser(R.string.diagnostic_failed);
            }
        });
        new Thread(() -> {
            String snapshot = currentReport();
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                report = snapshot;
                details.setText(report);
                copy.setEnabled(true);
                export.setEnabled(true);
            });
        }).start();
    }

    private void notifyUser(int message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != EXPORT || result != RESULT_OK || data == null || data.getData() == null) return;
        new Thread(() -> {
            String snapshot = report == null ? currentReport() : report;
            try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                if (out == null) throw new java.io.IOException();
                out.write(snapshot.getBytes(StandardCharsets.UTF_8));
            } catch (Exception failure) {
                runOnUiThread(() -> notifyUser(R.string.diagnostic_failed));
                return;
            }
            runOnUiThread(() -> notifyUser(R.string.diagnostic_saved));
        }).start();
    }
}
