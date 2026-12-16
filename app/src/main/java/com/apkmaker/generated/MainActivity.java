
package com.apkmaker.generated;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.GridLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {

    private WebView webView;
    private LinearLayout launcherRoot;
    private GridLayout appGrid;

    private final int BG = Color.rgb(8, 10, 16);
    private final int PANEL = Color.rgb(17, 23, 34);
    private final int RED = Color.rgb(237, 38, 56);
    private final int WHITE = Color.WHITE;
    private final int GRAY = Color.rgb(170, 180, 195);

    private boolean esLauncher() {
        return "launcher".equalsIgnoreCase(BuildConfig.APP_TYPE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (esLauncher()) {
            mostrarLauncher();
        } else {
            mostrarWebView();
        }
    }

    // =====================================
    // APLICACIÓN NORMAL DESDE UNA URL
    // =====================================

    private void mostrarWebView() {
        activarPantallaCompleta();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request) {
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient());
        webView.loadUrl(BuildConfig.START_URL);
    }

    private void activarPantallaCompleta() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
    }

    // =====================================
    // LAUNCHER PARA TELÉFONOS
    // =====================================

    private int dp(float valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable fondo(int color, int radio) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radio));
        return drawable;
    }

    private TextView texto(String contenido, int tamano, int color) {
        TextView t = new TextView(this);
        t.setText(contenido);
        t.setTextSize(tamano);
        t.setTextColor(color);
        return t;
    }

    private void mostrarLauncher() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        launcherRoot = new LinearLayout(this);
        launcherRoot.setOrientation(LinearLayout.VERTICAL);
        launcherRoot.setBackgroundColor(BG);
        launcherRoot.setPadding(dp(18), dp(30), dp(18), dp(12));

        setContentView(launcherRoot);

        // Encabezado
        TextView marca = texto("HOME", 14, RED);
        marca.setTypeface(null, Typeface.BOLD);
        marca.setLetterSpacing(0.18f);

        launcherRoot.addView(marca);

        // Reloj
        TextClock reloj = new TextClock(this);
        reloj.setFormat12Hour("hh:mm");
        reloj.setFormat24Hour("HH:mm");
        reloj.setTextSize(54);
        reloj.setTextColor(WHITE);
        reloj.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        reloj.setPadding(0, dp(12), 0, 0);

        launcherRoot.addView(reloj);

        // Fecha
        TextClock fecha = new TextClock(this);
        fecha.setFormat12Hour("EEEE, d 'de' MMMM");
        fecha.setFormat24Hour("EEEE, d 'de' MMMM");
        fecha.setTextSize(15);
        fecha.setTextColor(GRAY);

        launcherRoot.addView(fecha);

        // Separador
        View separador = new View(this);
        separador.setBackgroundColor(RED);
        LinearLayout.LayoutParams sepParams =
            new LinearLayout.LayoutParams(dp(48), dp(3));
        sepParams.setMargins(0, dp(20), 0, dp(20));
        launcherRoot.addView(separador, sepParams);

        // Título de aplicaciones
        TextView titulo = texto("MIS APLICACIONES", 15, WHITE);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setPadding(0, 0, 0, dp(14));

        launcherRoot.addView(titulo);

        // Área desplazable
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);

        launcherRoot.addView(scroll,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        appGrid = new GridLayout(this);
        appGrid.setColumnCount(4);
        appGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);

        scroll.addView(appGrid);

        cargarAplicaciones();
    }

    // =====================================
    // LISTAR APLICACIONES INSTALADAS
    // =====================================

    private void cargarAplicaciones() {
        if (appGrid == null) return;

        appGrid.removeAllViews();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        PackageManager pm = getPackageManager();

        List<ResolveInfo> aplicaciones =
            new ArrayList<>(pm.queryIntentActivities(intent, 0));

        Collections.sort(aplicaciones, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                return a.loadLabel(pm).toString()
                    .compareToIgnoreCase(b.loadLabel(pm).toString());
            }
        });

        int contador = 0;

        for (ResolveInfo info : aplicaciones) {
            String paquete = info.activityInfo.packageName;

            // No mostrar el propio launcher
            if (paquete.equals(getPackageName())) {
                continue;
            }

            agregarAplicacion(info);
            contador++;
        }

        if (contador == 0) {
            TextView vacio = texto(
                "No se encontraron aplicaciones.",
                14,
                GRAY
            );
            appGrid.addView(vacio);
        }
    }

    private void agregarAplicacion(ResolveInfo info) {

        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setGravity(Gravity.CENTER);
        tarjeta.setPadding(dp(4), dp(12), dp(4), dp(12));
        tarjeta.setBackground(fondo(PANEL, 16));

        ImageView icono = new ImageView(this);
        icono.setImageDrawable(info.loadIcon(getPackageManager()));
        icono.setScaleType(ImageView.ScaleType.FIT_CENTER);

        tarjeta.addView(icono,
            new LinearLayout.LayoutParams(dp(52), dp(52))
        );

        TextView nombre = texto(
            info.loadLabel(getPackageManager()).toString(),
            11,
            WHITE
        );

        nombre.setGravity(Gravity.CENTER);
        nombre.setMaxLines(2);
        nombre.setPadding(0, dp(8), 0, 0);

        tarjeta.addView(nombre,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(34)
            )
        );

        tarjeta.setOnClickListener(v -> {
            try {
                Intent abrir = new Intent();
                abrir.setClassName(
                    info.activityInfo.packageName,
                    info.activityInfo.name
                );
                abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(abrir);
            } catch (Exception e) {
                // La aplicación ya no está disponible
            }
        });

        tarjeta.setOnLongClickListener(v -> {
            Intent detalles = new Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            );
            detalles.setData(
                android.net.Uri.parse(
                    "package:" + info.activityInfo.packageName
                )
            );
            startActivity(detalles);
            return true;
        });

        GridLayout.LayoutParams params =
            new GridLayout.LayoutParams();

        params.width = 0;
        params.height = GridLayout.LayoutParams.WRAP_CONTENT;
        params.columnSpec = GridLayout.spec(
            GridLayout.UNDEFINED,
            1f
        );

        params.setMargins(dp(4), dp(4), dp(4), dp(4));

        appGrid.addView(tarjeta, params);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (esLauncher() && appGrid != null) {
            cargarAplicaciones();
        } else if (!esLauncher()) {
            activarPantallaCompleta();
        }
    }

    @Override
    public void onBackPressed() {
        if (esLauncher()) {
            // No cerrar el launcher al pulsar atrás.
            return;
        }

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
