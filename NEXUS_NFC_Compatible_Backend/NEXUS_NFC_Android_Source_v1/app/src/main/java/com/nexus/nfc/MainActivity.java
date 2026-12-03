package com.nexus.nfc;

import android.app.Activity;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.provider.Settings;
import android.content.Intent;
import android.widget.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public class MainActivity extends Activity implements NfcAdapter.ReaderCallback {
    private NfcAdapter adapter;
    private EditText backendField, tokenField;
    private TextView status;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile boolean active = false;
    private long lastTagAt = 0L;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        adapter = NfcAdapter.getDefaultAdapter(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 28, 28, 28);

        TextView title = new TextView(this);
        title.setText("NEXUS NFC");
        title.setTextSize(27);
        page.addView(title);

        TextView note = new TextView(this);
        note.setText("Privacy mode: sends fixed status labels only. Tag IDs, NDEF records and card contents are not read or transmitted.");
        note.setPadding(0, 16, 0, 18);
        page.addView(note);

        backendField = new EditText(this);
        backendField.setSingleLine(true);
        backendField.setHint("Backend HTTPS URL");
        backendField.setText("https://banckend-bs7t.onrender.com");
        page.addView(backendField);

        tokenField = new EditText(this);
        tokenField.setSingleLine(true);
        tokenField.setHint("PHONE_TOKEN (keep private)");
        tokenField.setInputType(129);
        page.addView(tokenField);

        Button start = new Button(this);
        start.setText("START NFC TEST");
        page.addView(start);

        Button stop = new Button(this);
        stop.setText("STOP");
        page.addView(stop);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, 22, 0, 0);
        status.setText(adapter == null ? "NFC is not available on this phone." :
                (adapter.isEnabled() ? "Ready. Enter token and start." : "NFC is switched off."));
        page.addView(status);
        setContentView(page);

        start.setOnClickListener(v -> startReader());
        stop.setOnClickListener(v -> stopReader());
    }

    private void startReader() {
        if (adapter == null) {
            status.setText("This phone does not support NFC.");
            return;
        }
        if (!adapter.isEnabled()) {
            status.setText("Turn on NFC in Settings, then return here.");
            startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
            return;
        }
        if (!validSettings()) {
            status.setText("Enter the HTTPS backend URL and your private PHONE_TOKEN.");
            return;
        }
        active = true;
        int flags = NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B
                | NfcAdapter.FLAG_READER_NFC_F | NfcAdapter.FLAG_READER_NFC_V
                | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
                | NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS;
        adapter.enableReaderMode(this, this, flags, null);
        status.setText("Reader active. Hold a blank/test NFC tag near the phone.");
        sendEvent("NFC_READY");
    }

    private boolean validSettings() {
        String url = backendField.getText().toString().trim();
        String token = tokenField.getText().toString().trim();
        return url.startsWith("https://") && !token.isEmpty();
    }

    private void stopReader() {
        active = false;
        if (adapter != null) adapter.disableReaderMode(this);
        status.setText("NFC test stopped.");
        sendEvent("PHONE_DISCONNECTED");
    }

    @Override public void onTagDiscovered(Tag tag) {
        // Deliberately do not inspect Tag, tag ID, technologies, or NDEF data.
        long now = System.currentTimeMillis();
        if (!active || now - lastTagAt < 1800L) return;
        lastTagAt = now;
        runOnUiThread(() -> status.setText("NFC tag detected. Sending status only…"));
        sendEvent("CARD_DETECTED");
    }

    private void sendEvent(String event) {
        if (!validSettings()) return;
        final String base = backendField.getText().toString().trim().replaceAll("/+$", "");
        final String token = tokenField.getText().toString().trim();
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(base + "/api/event").openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Authorization", "Bearer " + token);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] body = new JSONObject().put("event", event).toString()
                        .getBytes(StandardCharsets.UTF_8);
                try (java.io.OutputStream out = connection.getOutputStream()) {
                    out.write(body);
                }
                final int result = connection.getResponseCode();
                runOnUiThread(() -> status.setText(
                        result >= 200 && result < 300
                        ? "Backend connected. Last event: " + event
                        : "Backend returned HTTP " + result + ". Check token and server settings."));
            } catch (Exception ex) {
                runOnUiThread(() -> status.setText("Could not reach backend. Check internet, URL and token."));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    @Override protected void onPause() {
        if (adapter != null) adapter.disableReaderMode(this);
        super.onPause();
    }

    @Override protected void onDestroy() {
        active = false;
        executor.shutdown();
        super.onDestroy();
    }
}
