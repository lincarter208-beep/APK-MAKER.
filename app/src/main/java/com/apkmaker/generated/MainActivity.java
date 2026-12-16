
package com.apkmaker.generated;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.JavascriptInterface;
import android.view.KeyEvent;
import android.view.View;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

public class MainActivity extends Activity {

    private WebView webView;

    private boolean launcher;
    private boolean tvMode;

    private static final int PICK_WALLPAPER = 301;

    private BroadcastReceiver packageReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        launcher = BuildConfig.APP_TYPE.equals("mobile")
                || BuildConfig.APP_TYPE.equals("tv");

        tvMode = BuildConfig.APP_TYPE.equals("tv");

        webView = new WebView(this);

        webView.setBackgroundColor(0xFF101114);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());

        if (launcher) {
            webView.addJavascriptInterface(
                    new LauncherBridge(),
                    "Android"
            );
        }

        setContentView(webView);

        if (launcher) {
            webView.loadUrl(
                    "file:///android_asset/launcher/index.html"
            );
        } else {
            webView.loadUrl(BuildConfig.START_URL);
        }

        activarPantallaCompleta();
        registrarCambiosDeAplicaciones();
    }

    private void activarPantallaCompleta() {

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        activarPantallaCompleta();

        if (webView != null && launcher) {
            webView.postDelayed(() -> {
                webView.evaluateJavascript(
                        "window.refreshApps && window.refreshApps()",
                        null
                );
            }, 300);
        }
    }

    private void registrarCambiosDeAplicaciones() {

        packageReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                if (webView != null) {
                    webView.post(() -> {
                        webView.evaluateJavascript(
                                "window.refreshApps && window.refreshApps()",
                                null
                        );
                    });
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                    packageReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED
            );
        } else {
            registerReceiver(packageReceiver, filter);
        }
    }

    public class LauncherBridge {

        // Devuelve solamente nombres y paquetes.
        // Los iconos se consultan por separado.

        @JavascriptInterface
        public String getApps() {

            JSONArray array = new JSONArray();

            PackageManager pm = getPackageManager();

            Set<String> added = new HashSet<>();

            Intent normal = new Intent(Intent.ACTION_MAIN);
            normal.addCategory(Intent.CATEGORY_LAUNCHER);

            Intent tv = new Intent(Intent.ACTION_MAIN);
            tv.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);

            addApps(array, added, pm, normal);
            addApps(array, added, pm, tv);

            return array.toString();
        }

        private void addApps(
                JSONArray array,
                Set<String> added,
                PackageManager pm,
                Intent intent
        ) {

            List<ResolveInfo> results =
                    pm.queryIntentActivities(intent, 0);

            for (ResolveInfo info : results) {

                String packageName =
                        info.activityInfo.packageName;

                if (packageName.equals(getPackageName())) {
                    continue;
                }

                if (added.contains(packageName)) {
                    continue;
                }

                added.add(packageName);

                try {

                    JSONObject app = new JSONObject();

                    app.put(
                            "name",
                            info.loadLabel(pm).toString()
                    );

                    app.put("package", packageName);

                    array.put(app);

                } catch (Exception ignored) {}
            }
        }

        // Carga un icono solamente cuando el HTML lo necesita.

        @JavascriptInterface
        public String getAppIcon(String packageName) {

            try {

                Drawable drawable =
                        getPackageManager().getApplicationIcon(
                                packageName
                        );

                int width = 96;
                int height = 96;

                Bitmap bitmap = Bitmap.createBitmap(
                        width,
                        height,
                        Bitmap.Config.ARGB_8888
                );

                Canvas canvas = new Canvas(bitmap);

                drawable.setBounds(0, 0, width, height);
                drawable.draw(canvas);

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream();

                bitmap.compress(
                        Bitmap.CompressFormat.PNG,
                        85,
                        output
                );

                bitmap.recycle();

                String encoded = Base64.encodeToString(
                        output.toByteArray(),
                        Base64.NO_WRAP
                );

                return "data:image/png;base64," + encoded;

            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {

            try {

                Intent intent =
                        getPackageManager()
                        .getLaunchIntentForPackage(packageName);

                if (intent == null) {

                    intent = new Intent(Intent.ACTION_MAIN);

                    intent.addCategory(
                            Intent.CATEGORY_LEANBACK_LAUNCHER
                    );

                    intent.setPackage(packageName);
                }

                if (intent != null) {

                    intent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                    );

                    startActivity(intent);

                    return true;
                }

            } catch (Exception ignored) {}

            return false;
        }

        @JavascriptInterface
        public void appInfo(String packageName) {

            runOnUiThread(() -> {

                try {

                    Intent intent = new Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + packageName)
                    );

                    startActivity(intent);

                } catch (Exception ignored) {}
            });
        }

        @JavascriptInterface
        public void uninstallApp(String packageName) {

            runOnUiThread(() -> {

                try {

                    Intent intent = new Intent(
                            Intent.ACTION_DELETE
                    );

                    intent.setData(
                            Uri.parse("package:" + packageName)
                    );

                    startActivity(intent);

                } catch (Exception ignored) {}
            });
        }

        @JavascriptInterface
        public void chooseWallpaper() {

            runOnUiThread(() -> {

                try {

                    Intent intent = new Intent(
                            Intent.ACTION_OPEN_DOCUMENT
                    );

                    intent.setType("image/*");

                    intent.addCategory(
                            Intent.CATEGORY_OPENABLE
                    );

                    startActivityForResult(
                            intent,
                            PICK_WALLPAPER
                    );

                } catch (Exception ignored) {}
            });
        }

        @JavascriptInterface
        public String getWallpaper() {

            File file = new File(
                    getFilesDir(),
                    "wallpaper"
            );

            if (file.exists()) {
                return "file://" + file.getAbsolutePath();
            }

            return "";
        }

        @JavascriptInterface
        public void resetWallpaper() {

            runOnUiThread(() -> {

                File file = new File(
                        getFilesDir(),
                        "wallpaper"
                );

                if (file.exists()) {
                    file.delete();
                }

                webView.evaluateJavascript(
                        "window.resetWallpaper && window.resetWallpaper()",
                        null
                );
            });
        }

        @JavascriptInterface
        public boolean isTV() {
            return tvMode;
        }

        @JavascriptInterface
        public String getAppName() {
            return BuildConfig.APP_TYPE;
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == PICK_WALLPAPER
                && resultCode == RESULT_OK
                && data != null) {

            try {

                Uri uri = data.getData();

                InputStream input =
                        getContentResolver().openInputStream(uri);

                File file = new File(
                        getFilesDir(),
                        "wallpaper"
                );

                FileOutputStream output =
                        new FileOutputStream(file);

                byte[] buffer = new byte[8192];

                int count;

                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }

                input.close();
                output.close();

                String path =
                        "file://" + file.getAbsolutePath();

                webView.evaluateJavascript(
                        "window.applyWallpaper && window.applyWallpaper("
                        + JSONObject.quote(path) + ")",
                        null
                );

            } catch (Exception ignored) {}
        }
    }

    private void sendKeyToWeb(String key) {

        if (webView == null) return;

        webView.evaluateJavascript(
                "window.dispatchEvent(new KeyboardEvent('keydown',{key:"
                + JSONObject.quote(key)
                + ",bubbles:true}));",
                null
        );
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {

        if (launcher) {

            switch (keyCode) {

                case KeyEvent.KEYCODE_DPAD_UP:
                    sendKeyToWeb("ArrowUp");
                    return true;

                case KeyEvent.KEYCODE_DPAD_DOWN:
                    sendKeyToWeb("ArrowDown");
                    return true;

                case KeyEvent.KEYCODE_DPAD_LEFT:
                    sendKeyToWeb("ArrowLeft");
                    return true;

                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    sendKeyToWeb("ArrowRight");
                    return true;

                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                    sendKeyToWeb("Enter");
                    return true;

                case KeyEvent.KEYCODE_BACK:
                    sendKeyToWeb("Escape");
                    return true;
            }
        }

        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {

        if (launcher) {
            sendKeyToWeb("Escape");

        } else if (webView != null && webView.canGoBack()) {
            webView.goBack();

        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {

        if (packageReceiver != null) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (Exception ignored) {}
        }

        if (webView != null) {
            webView.removeJavascriptInterface("Android");
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
