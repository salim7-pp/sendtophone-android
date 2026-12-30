package com.example.sendtophone;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> picker;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        Button change = new Button(this);
        change.setText("عنوان الكمبيوتر");
        change.setOnClickListener(v -> askAddress());
        root.addView(change);
        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        web.getSettings().setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picker != null) picker.onReceiveValue(null);
                picker = cb;
                Intent i = p.createIntent().putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                startActivityForResult(i, 1);
                return true;
            }
        });
        web.setDownloadListener((url, agent, disposition, type, length) -> {
            String name = URLUtil.guessFileName(url, disposition, type);
            int at = disposition == null ? -1 : disposition.indexOf("UTF-8''");
            if (at >= 0) name = Uri.decode(disposition.substring(at + 7));
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            getSystemService(DownloadManager.class).enqueue(r);
            Toast.makeText(this, "بدأ التنزيل: " + name, Toast.LENGTH_SHORT).show();
        });

        String saved = getPreferences(MODE_PRIVATE).getString("url", null);
        if (saved == null) askAddress(); else web.loadUrl(saved);
    }

    private void askAddress() {
        EditText input = new EditText(this);
        input.setHint("http://192.168.1.5:8765/abcd1234");
        input.setText(getPreferences(MODE_PRIVATE).getString("url", ""));
        new AlertDialog.Builder(this)
            .setTitle("اكتب العنوان الظاهر على الكمبيوتر")
            .setView(input)
            .setPositiveButton("اتصال", (d, w) -> {
                String url = input.getText().toString().trim();
                if (!url.startsWith("http://")) url = "http://" + url;
                getPreferences(MODE_PRIVATE).edit().putString("url", url).apply();
                web.loadUrl(url);
            })
            .show();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != 1 || picker == null) return;
        Uri[] uris = null;
        if (result == RESULT_OK && data != null) {
            ClipData clip = data.getClipData();
            if (clip != null) {
                uris = new Uri[clip.getItemCount()];
                for (int i = 0; i < uris.length; i++) uris[i] = clip.getItemAt(i).getUri();
            } else if (data.getData() != null) {
                uris = new Uri[]{data.getData()};
            }
        }
        picker.onReceiveValue(uris);
        picker = null;
    }
}
