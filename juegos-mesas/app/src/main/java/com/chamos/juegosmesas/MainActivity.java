package com.chamos.juegosmesas;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.app.AlertDialog;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        buscarActualizacion();
        if (b != null) web.restoreState(b); else web.loadUrl("file:///android_asset/index.html");
    }

    // Busca una versión nueva en los lanzamientos públicos de Chamos y avisa para descargarla
    private void buscarActualizacion() {
        new Thread(() -> {
            try {
                int mia = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/siervobenshalyahu-ship-it/Chamos/releases/tags/juegos-mesas-ultimo").openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(8000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                java.io.InputStream in = c.getInputStream();
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096]; int n;
                while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
                JSONObject j = new JSONObject(o.toString("UTF-8"));
                Matcher m = Pattern.compile("build (\\d+)").matcher(j.optString("body"));
                if (!m.find()) return;
                int nueva = Integer.parseInt(m.group(1));
                final String url = j.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
                if (nueva > mia) runOnUiThread(() -> new AlertDialog.Builder(this)
                    .setTitle("Hay una versión nueva")
                    .setMessage("Descárgala y ábrela para actualizar los Juegos de mesas venezolanos. Tus partidas no se pierden.")
                    .setPositiveButton("Descargar", (d, w) -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { } })
                    .setNegativeButton("Después", null).show());
            } catch (Exception e) { /* sin internet: se juega igual */ }
        }).start();
    }

    @Override
    protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
