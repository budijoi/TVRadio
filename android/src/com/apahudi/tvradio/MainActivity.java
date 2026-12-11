package com.apahudi.tvradio;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Pembungkus WebView untuk situs RadioTV Indonesia.
 *
 * Halaman disajikan dari folder assets/www lewat origin palsu
 * https://appassets.local/ agar fetch(), localStorage, dan hls.js bekerja
 * seperti situs biasa tanpa memerlukan server lokal.
 */
public class MainActivity extends Activity {

    private static final String HOST = "appassets.local";
    private static final String START_URL = "https://" + HOST + "/index.html";
    private static final int BG = Color.parseColor("#f4f1ea");

    /** URL awal; varian Smart TV menimpanya agar langsung ke daftar kanal TV. */
    protected String getStartUrl() {
        return START_URL;
    }

    /** True khusus varian Smart TV (TvMainActivity): UI remote D-pad. */
    protected boolean isTvUi() {
        return false;
    }

    private FrameLayout root;
    private WebView web;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private long lastBackPress;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        applyWindowInsets();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            // Banyak stream radio/TV masih http; izinkan agar tidak diblokir.
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        web.setBackgroundColor(BG);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        web.requestFocus();
        if (isTvUi()) {
            // Teks sedikit dibesarkan agar terbaca dari sofa; detail layout
            // khas TV ada di CSS `.tv-mode` (script.js menambah kelas itu).
            s.setTextZoom(115);
        }

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && HOST.equals(uri.getHost())) {
                    return serveAsset(uri.getPath());
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!isTvUi()) return;
                // Pastikan WebView yang memegang fokus (tombol remote masuk
                // ke halaman) dan kelas tv-mode aktif di setiap halaman.
                view.requestFocus();
                view.evaluateJavascript(
                        "document.documentElement.classList.add('tv-mode');" +
                        "if(window.__tvFocusRow)window.__tvFocusRow();", null);
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                root.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                root.removeView(customView);
                customView = null;
                web.setVisibility(View.VISIBLE);
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
                if (customViewCallback != null) {
                    customViewCallback.onCustomViewHidden();
                    customViewCallback = null;
                }
            }
        });

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(getStartUrl());
        }
    }

    /**
     * Khusus Smart TV: sembunyikan system bar secara imersif (sticky) supaya
     * area tampil penuh dan tidak muncul lagi saat fokus remote berpindah.
     * Tanpa padding inset — halaman web sudah punya margin aman sendiri.
     */
    private void applyTvImmersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            // Platform API langsung (bukan AndroidX): project ini kompilasi
            // manual dengan android.jar saja, tanpa dependensi Gradle.
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    android.view.WindowInsetsController controller =
                            getWindow().getInsetsController();
                    if (controller != null) {
                        controller.setSystemBarsBehavior(
                                android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                        controller.hide(WindowInsets.Type.systemBars());
                    }
                    return insets;
                }
            });
            root.requestApplyInsets();
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
    }

    /** Layar penuh tanpa terhalang status bar / navigation bar. */
    private void applyWindowInsets() {
        if (isTvUi()) {
            applyTvImmersive();
            return;
        }
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top;
                int bottom;
                if (Build.VERSION.SDK_INT >= 30) {
                    int[] bars = systemBarsR(insets);
                    top = bars[0];
                    bottom = bars[1];
                } else {
                    top = insets.getSystemWindowInsetTop();
                    bottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(0, top, 0, bottom);
                return insets;
            }
        });
    }

    @TargetApi(30)
    private static int[] systemBarsR(WindowInsets insets) {
        Insets bars = insets.getInsets(
                WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        return new int[]{bars.top, bars.bottom};
    }

    /** Sajikan file dari assets/www untuk origin https://appassets.local/. */
    private WebResourceResponse serveAsset(String path) {
        String clean = path == null ? "" : path;
        if (clean.startsWith("/")) clean = clean.substring(1);
        if (clean.isEmpty()) clean = "index.html";
        if (clean.contains("..")) return notFound();

        try {
            InputStream in = getAssets().open("www/" + clean);
            Map<String, String> headers = new HashMap<>();
            headers.put("Cache-Control", "no-store");
            return new WebResourceResponse(mimeOf(clean), charsetOf(clean), 200, "OK", headers, in);
        } catch (IOException e) {
            return notFound();
        }
    }

    private WebResourceResponse notFound() {
        return new WebResourceResponse(
                "text/plain", "utf-8", 404, "Not Found",
                new HashMap<String, String>(),
                new ByteArrayInputStream("Not found".getBytes()));
    }

    private static String mimeOf(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".html") || n.endsWith(".htm")) return "text/html";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".js") || n.endsWith(".mjs")) return "application/javascript";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".woff2")) return "font/woff2";
        if (n.endsWith(".woff")) return "font/woff";
        if (n.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    private static String charsetOf(String name) {
        String mime = mimeOf(name);
        if (mime.startsWith("text/") || mime.equals("application/javascript")
                || mime.equals("application/json") || mime.equals("image/svg+xml")) {
            return "utf-8";
        }
        return null;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (customView != null) {
                WebChromeClient chrome = web.getWebChromeClient();
                if (chrome != null) chrome.onHideCustomView();
                return true;
            }
            closeOverlayThenBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** Tutup pemutar/modal dulu; kalau tidak ada, baru kembali atau keluar. */
    private void closeOverlayThenBack() {
        if (web == null) return;
        web.evaluateJavascript(
                "(function(){" +
                "var v=document.getElementById('video-modal');" +
                "if(v&&!v.hidden){document.getElementById('video-close').click();return '1';}" +
                "var p=document.getElementById('floating-player');" +
                "if(p&&!p.hidden){document.getElementById('fp-close').click();return '1';}" +
                "return '0';})()",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (value != null && value.contains("1")) return;
                        navigateBack();
                    }
                });
    }

    private void navigateBack() {
        if (web == null) return;
        if (web.canGoBack()) {
            web.goBack();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPress < 2000) {
            finish();
            return;
        }
        lastBackPress = now;
        Toast.makeText(this, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (web != null) web.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            root.removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
