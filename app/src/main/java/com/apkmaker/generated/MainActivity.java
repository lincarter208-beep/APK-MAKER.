package com.apkmaker.generated;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import android.util.Rational;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {

    private WebView webView;
    private PackageManager pm;

    private static final int REQUEST_WALLPAPER = 1201;

    private File wallpaperFile;
    private boolean receiverRegistered = false;
    private boolean isTV = false;

    private BroadcastReceiver packageReceiver;

    // PANTALLA COMPLETA
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private FrameLayout fullscreenContainer;
    private int originalSystemUiVisibility;

    // INICIO

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pm = getPackageManager();
        wallpaperFile = new File(getFilesDir(), "wallpaper");

        isTV = detectTV();

        getWindow().getDecorView().setSystemUiVisibility(
    View.SYSTEM_UI_FLAG_FULLSCREEN |
    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
    View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
);

        createWebView();
        registerPackageReceiver();
    }

    // DETECTAR DISPOSITIVO

    private boolean detectTV() {
        if ("tv".equals(BuildConfig.APP_TYPE)) {
            return true;
        }

        return getPackageManager().hasSystemFeature(
            "android.software.leanback"
        );
    }

    // CREAR WEBVIEW

    private void createWebView() {

        webView = new WebView(this);

        webView.setBackgroundColor(0xFF000000);

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        settings.setDatabaseEnabled(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);

        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);

        settings.setMediaPlaybackRequiresUserGesture(false);

        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            );
        }

        
webView.setWebViewClient(new WebViewClient() {

    @Override
    public boolean shouldOverrideUrlLoading(
        WebView view,
        android.webkit.WebResourceRequest request
    ) {
        String url = request.getUrl().toString();

        if (url.startsWith("wvc-x-callback://")) {
            try {
                Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
                );

                startActivity(intent);
            } catch (Exception e) {
                android.widget.Toast.makeText(
                    MainActivity.this,
                    "No se pudo abrir Web Video Caster. Comprueba que esté instalado.",
                    android.widget.Toast.LENGTH_LONG
                ).show();
            }

            return true;
        }

        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean shouldOverrideUrlLoading(
        WebView view,
        String url
    ) {
        if (url != null && url.startsWith("wvc-x-callback://")) {
            try {
                Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
                );

                startActivity(intent);
            } catch (Exception e) {
                android.widget.Toast.makeText(
                    MainActivity.this,
                    "No se pudo abrir Web Video Caster. Comprueba que esté instalado.",
                    android.widget.Toast.LENGTH_LONG
                ).show();
            }

            return true;
        }

        return false;
    }
});

        // MANEJAR VIDEO Y PANTALLA COMPLETA

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onShowCustomView(
                View view,
                CustomViewCallback callback
            ) {

                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }

                customView = view;
                customViewCallback = callback;

                originalSystemUiVisibility =
                    getWindow().getDecorView().getSystemUiVisibility();

                fullscreenContainer = new FrameLayout(MainActivity.this);

                fullscreenContainer.setBackgroundColor(0xFF000000);

                fullscreenContainer.addView(
                    view,
                    new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                );

                webView.setVisibility(View.GONE);

                setContentView(fullscreenContainer);

                getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN |
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                );
            }

            @Override
            public void onHideCustomView() {
                hideCustomView();
            }
        });

        // PUENTE NATIVO

        webView.addJavascriptInterface(
            new NativeBridge(),
            "Android"
        );

        setContentView(webView);

        loadApplication();
    }

    // SALIR DE PANTALLA COMPLETA

    private void hideCustomView() {

        if (customView == null) return;

        if (fullscreenContainer != null) {
            fullscreenContainer.removeAllViews();
        }

        customView = null;

        setContentView(webView);

        webView.setVisibility(View.VISIBLE);

        getWindow().getDecorView().setSystemUiVisibility(
            originalSystemUiVisibility
        );

        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }

        fullscreenContainer = null;
    }

    // CARGAR APLICACION

    private void loadApplication() {

        String type = BuildConfig.APP_TYPE;

        if ("mobile".equals(type) || "tv".equals(type)) {

            webView.loadUrl(
                "file:///android_asset/launcher/index.html"
            );

        } else {

            webView.loadUrl(BuildConfig.START_URL);

        }
    }

    // PUENTE JAVASCRIPT

    public class NativeBridge {

        @JavascriptInterface
        public String getAppName() {
            return getApplicationInfo()
                .loadLabel(pm).toString();
        }

        @JavascriptInterface
        public boolean isTV() {
            return isTV;
        }

        @JavascriptInterface
        public String getCapabilities() {

            JSONObject result = new JSONObject();

            try {
                result.put("version", "4.0");
                result.put("launcher", isLauncher());
                result.put("tv", isTV);
                result.put("pip", supportsPiP());
                result.put("apps", true);
                result.put("wallpaper", true);
                result.put("appInfo", true);
            } catch (Exception ignored) {}

            return result.toString();
        }

        @JavascriptInterface
        public String getApps() {

            JSONArray array = new JSONArray();

            try {

                List<ApplicationInfo> apps =
                    pm.getInstalledApplications(
                        PackageManager.GET_META_DATA
                    );

                List<ApplicationInfo> launchable =
                    new ArrayList<>();

                for (ApplicationInfo app : apps) {

                    if (app.packageName.equals(getPackageName())) {
                        continue;
                    }

                    Intent intent =
                        pm.getLaunchIntentForPackage(app.packageName);

                    if (intent == null && isTV) {

                        intent = new Intent(
                            Intent.ACTION_MAIN
                        );

                        intent.addCategory(
                            "android.intent.category.LEANBACK_LAUNCHER"
                        );

                        intent.setPackage(app.packageName);
                    }

                    if (intent != null) {
                        launchable.add(app);
                    }
                }

                Collections.sort(
                    launchable,
                    new Comparator<ApplicationInfo>() {
                        @Override
                        public int compare(
                            ApplicationInfo a,
                            ApplicationInfo b
                        ) {
                            return a.loadLabel(pm).toString()
                                .compareToIgnoreCase(
                                    b.loadLabel(pm).toString()
                                );
                        }
                    }
                );

                for (ApplicationInfo app : launchable) {

                    JSONObject item = new JSONObject();

                    item.put(
                        "name",
                        app.loadLabel(pm).toString()
                    );

                    item.put("package", app.packageName);

                    array.put(item);
                }

            } catch (Exception ignored) {}

            return array.toString();
        }

        @JavascriptInterface
        public String getAppIcon(String packageName) {

            try {

                Drawable drawable =
                    pm.getApplicationIcon(packageName);

                int size = 96;

                Bitmap bitmap = Bitmap.createBitmap(
                    size,
                    size,
                    Bitmap.Config.ARGB_8888
                );

                Canvas canvas = new Canvas(bitmap);

                drawable.setBounds(0, 0, size, size);
                drawable.draw(canvas);

                java.io.ByteArrayOutputStream output =
                    new java.io.ByteArrayOutputStream();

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
        public void openApp(String packageName) {

            runOnUiThread(() -> {

                try {

                    Intent intent =
                        pm.getLaunchIntentForPackage(packageName);

                    if (intent == null && isTV) {

                        intent = new Intent(Intent.ACTION_MAIN);

                        intent.addCategory(
                            "android.intent.category.LEANBACK_LAUNCHER"
                        );

                        intent.setPackage(packageName);
                    }

                    if (intent != null) {
                        intent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                        );

                        startActivity(intent);
                    }

                } catch (Exception ignored) {}
            });
        }

        @JavascriptInterface
        public void appInfo(String packageName) {

            runOnUiThread(() -> {

                try {

                    Intent intent = new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    );

                    intent.setData(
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

        // FONDO DE PANTALLA

        @JavascriptInterface
        public void chooseWallpaper() {

            runOnUiThread(() -> {

                Intent intent = new Intent(
                    Intent.ACTION_OPEN_DOCUMENT
                );

                intent.setType("image/*");
                intent.addCategory(
                    Intent.CATEGORY_OPENABLE
                );

                startActivityForResult(
                    intent,
                    REQUEST_WALLPAPER
                );
            });
        }

        @JavascriptInterface
        public String getWallpaper() {

            if (!wallpaperFile.exists()) {
                return "";
            }

            return Uri.fromFile(wallpaperFile).toString();
        }

        @JavascriptInterface
        public void resetWallpaper() {

            runOnUiThread(() -> {

                if (wallpaperFile.exists()) {
                    wallpaperFile.delete();
                }

                runJS("window.resetWallpaper && window.resetWallpaper()");
            });
        }

        // PICTURE IN PICTURE NATIVO

        @JavascriptInterface
        public boolean supportsPiP() {

            return Build.VERSION.SDK_INT >= 26
                && getPackageManager().hasSystemFeature(
                    PackageManager.FEATURE_PICTURE_IN_PICTURE
                );
        }

        @JavascriptInterface
        public void enterPiP() {

            runOnUiThread(() -> {

                if (!supportsPiP()) {
                    runJS(
                        "window.onNativePiPError && window.onNativePiPError()"
                    );
                    return;
                }

                try {

                    PictureInPictureParams params =
                        new PictureInPictureParams.Builder()
                            .setAspectRatio(
                                new Rational(16, 9)
                            )
                            .build();

                    enterPictureInPictureMode(params);

                } catch (Exception e) {

                    runJS(
                        "window.onNativePiPError && window.onNativePiPError()"
                    );
                }
            });
        }

        @JavascriptInterface
        public void refreshApps() {
            runOnUiThread(
                () -> refreshApplicationList()
            );
        }
    }

    // TIPO DE APLICACION

    private boolean isLauncher() {

        return "mobile".equals(BuildConfig.APP_TYPE)
            || "tv".equals(BuildConfig.APP_TYPE);
    }

    // CAMBIO DE FONDO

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

        if (requestCode != REQUEST_WALLPAPER
            || resultCode != RESULT_OK
            || data == null) {
            return;
        }

        Uri uri = data.getData();

        if (uri == null) return;

        try (InputStream input =
                 getContentResolver().openInputStream(uri);
             FileOutputStream output =
                 new FileOutputStream(wallpaperFile)) {

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            runJS(
                "window.applyWallpaper && window.applyWallpaper("
                + JSONObject.quote(
                    Uri.fromFile(wallpaperFile).toString()
                )
                + ")"
            );

        } catch (Exception ignored) {}
    }

    // ACTUALIZAR APLICACIONES

    private void registerPackageReceiver() {

        packageReceiver = new BroadcastReceiver() {

            @Override
            public void onReceive(
                Context context,
                Intent intent
            ) {
                refreshApplicationList();
            }
        };

        IntentFilter filter = new IntentFilter();

        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");

        try {

            if (Build.VERSION.SDK_INT >= 33) {

                registerReceiver(
                    packageReceiver,
                    filter,
                    Context.RECEIVER_EXPORTED
                );

            } else {

                registerReceiver(
                    packageReceiver,
                    filter
                );
            }

            receiverRegistered = true;

        } catch (Exception ignored) {}
    }

    private void refreshApplicationList() {

        if (webView == null) return;

        runJS(
            "window.refreshApps && window.refreshApps()"
        );
    }

    // EJECUTAR JAVASCRIPT

    private void runJS(String script) {

        if (webView == null) return;

        runOnUiThread(() ->
            webView.evaluateJavascript(script, null)
        );
    }

    // PICTURE IN PICTURE

    @Override
    public void onPictureInPictureModeChanged(
        boolean isInPictureInPictureMode,
        android.content.res.Configuration configuration
    ) {

        super.onPictureInPictureModeChanged(
            isInPictureInPictureMode,
            configuration
        );

        runJS(
            "window.onNativePiPChanged && window.onNativePiPChanged("
            + isInPictureInPictureMode
            + ")"
        );
    }

    // TECLADO Y CONTROL REMOTO

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {

        if (event.getAction() == KeyEvent.ACTION_DOWN) {

            String key = null;

            switch (event.getKeyCode()) {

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
                    key = "Escape";
                    break;
            }

            if (key != null) {

                runJS(
                    "window.dispatchEvent(new KeyboardEvent('keydown',{key:"
                    + JSONObject.quote(key)
                    + ",bubbles:true}))"
                );

                if (event.getKeyCode() != KeyEvent.KEYCODE_BACK) {
                    return true;
                }
            }
        }

        return super.dispatchKeyEvent(event);
    }

    // VOLVER

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {

        if (customView != null) {
            hideCustomView();
            return;
        }

        if (webView != null) {

            runJS(
                "window.onNativeBack && window.onNativeBack()"
            );
        }

        super.onBackPressed();
    }

    // REGRESAR DE OTRAS APLICACIONES

    @Override
    protected void onResume() {

        super.onResume();

        refreshApplicationList();
    }

    // LIBERAR RECURSOS

    @Override
    protected void onDestroy() {

        if (receiverRegistered && packageReceiver != null) {

            try {
                unregisterReceiver(packageReceiver);
            } catch (Exception ignored) {}
        }

        if (webView != null) {

            webView.removeJavascriptInterface("Android");

            webView.stopLoading();
            webView.loadUrl("about:blank");

            webView.clearHistory();
            webView.clearCache(false);

            webView.removeAllViews();
            webView.destroy();

            webView = null;
        }

        super.onDestroy();
    }
}
