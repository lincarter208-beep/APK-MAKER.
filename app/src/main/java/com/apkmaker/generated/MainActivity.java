
package com.apkmaker.generated;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import android.util.Base64;

public class MainActivity extends Activity {

    private WebView webView;
    private boolean launcher;
    private boolean tvMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String type = BuildConfig.APP_TYPE;

        launcher = "mobile".equalsIgnoreCase(type)
                || "tv".equalsIgnoreCase(type);

        tvMode = "tv".equalsIgnoreCase(type);

        if (launcher) {
            abrirLauncher();
        } else {
            abrirWeb();
        }
    }

    private void prepararWebView() {
        webView = new WebView(this);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.setBackgroundColor(android.graphics.Color.BLACK);
        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    String url
            ) {
                if (launcher && url.startsWith("file:///android_asset/")) {
                    return false;
                }

                if (!launcher && (
                        url.startsWith("https://") ||
                        url.startsWith("http://")
                )) {
                    return false;
                }

                try {
                    Intent intent = new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(url)
                    );
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(
                            MainActivity.this,
                            "No se pudo abrir el enlace.",
                            Toast.LENGTH_SHORT
                    ).show();
                }

                return true;
            }
        });

        if (launcher) {
            webView.addJavascriptInterface(
                    new LauncherBridge(),
                    "Android"
            );
        }

        setContentView(webView);
    }

    private void abrirWeb() {
        prepararWebView();
        webView.loadUrl(BuildConfig.START_URL);
    }

    private void abrirLauncher() {
        prepararWebView();
        webView.loadUrl(
                "file:///android_asset/launcher/index.html"
        );
    }

    public class LauncherBridge {

        @JavascriptInterface
        public String getApps() {
            JSONArray apps = new JSONArray();

            PackageManager pm = getPackageManager();

            Set<String> agregadas = new HashSet<>();

            Intent normal = new Intent(Intent.ACTION_MAIN);
            normal.addCategory(Intent.CATEGORY_LAUNCHER);

            Intent tv = new Intent(Intent.ACTION_MAIN);
            tv.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);

            agregarApps(pm, normal, apps, agregadas);
            agregarApps(pm, tv, apps, agregadas);

            return apps.toString();
        }

        private void agregarApps(
                PackageManager pm,
                Intent intent,
                JSONArray apps,
                Set<String> agregadas
        ) {
            List<android.content.pm.ResolveInfo> lista =
                    pm.queryIntentActivities(intent, 0);

            for (android.content.pm.ResolveInfo info : lista) {
                try {
                    String paquete = info.activityInfo.packageName;

                    if (paquete.equals(getPackageName())) {
                        continue;
                    }

                    if (agregadas.contains(paquete)) {
                        continue;
                    }

                    agregadas.add(paquete);

                    String nombre = info.loadLabel(pm).toString();

                    Drawable drawable = info.loadIcon(pm);

                    Bitmap bitmap = Bitmap.createBitmap(
                            96,
                            96,
                            Bitmap.Config.ARGB_8888
                    );

                    Canvas canvas = new Canvas(bitmap);

                    drawable.setBounds(0, 0, 96, 96);
                    drawable.draw(canvas);

                    ByteArrayOutputStream output =
                            new ByteArrayOutputStream();

                    bitmap.compress(
                            Bitmap.CompressFormat.PNG,
                            90,
                            output
                    );

                    String icono = Base64.encodeToString(
                            output.toByteArray(),
                            Base64.NO_WRAP
                    );

                    JSONObject item = new JSONObject();

                    item.put("name", nombre);
                    item.put("package", paquete);
                    item.put(
                            "icon",
                            "data:image/png;base64," + icono
                    );

                    apps.put(item);

                    bitmap.recycle();

                } catch (Exception ignored) {
                }
            }
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {
            try {
                if (packageName == null ||
                        packageName.trim().isEmpty()) {
                    return false;
                }

                Intent intent = getPackageManager()
                        .getLaunchIntentForPackage(packageName);

                if (intent == null) {
                    intent = getPackageManager()
                            .getLeanbackLaunchIntentForPackage(packageName);
                }

                if (intent == null) {
                    return false;
                }

                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);

                return true;

            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public String getAppName() {
            return getApplicationInfo()
                    .loadLabel(getPackageManager())
                    .toString();
        }

        @JavascriptInterface
        public boolean isTV() {
            return tvMode;
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (launcher && webView != null) {

            String key = null;

            switch (keyCode) {
                case KeyEvent.KEYCODE_DPAD_UP:
                    key = "ArrowUp";
                    break;

                case KeyEvent.KEYCODE_DPAD_DOWN:
                    key = "ArrowDown";
                    break;

                case KeyEvent.KEYCODE_DPAD_LEFT:
                    key = "ArrowLeft";
                    break;

                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    key = "ArrowRight";
                    break;

                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                    key = "Enter";
                    break;

                case KeyEvent.KEYCODE_BACK:
                    return true;
            }

            if (key != null) {
                final String jsKey = key;

                webView.post(() -> webView.evaluateJavascript(
                        "document.dispatchEvent(new KeyboardEvent('keydown'," +
                        "{key:'" + jsKey + "',bubbles:true}));",
                        null
                ));

                return true;
            }
        }

        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        if (launcher) {
            return;
        }

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
