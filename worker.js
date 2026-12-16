
export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };

    const json = (data, status = 200) =>
      new Response(JSON.stringify(data), {
        status,
        headers: {
          ...cors,
          "Content-Type": "application/json"
        }
      });

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }

    const url = new URL(request.url);

    if (url.pathname === "/api/health" && request.method === "GET") {
      return json({
        success: true,
        project: "APK-MAKER",
        message: "Backend funcionando correctamente.",
        version: "3.0"
      });
    }

    if (url.pathname !== "/api/build" || request.method !== "POST") {
      return json({
        success: false,
        error: "Ruta no encontrada."
      }, 404);
    }

    try {
      const data = await request.json();

      const appName = String(data.name || "").trim();
      const packageName = String(data.package || "").trim();

      // Reconocer el tipo solicitado por APK Maker
      const requestedType = String(data.type || "url").toLowerCase();

      const appType =
        requestedType === "mobile" ||
        requestedType === "launcher"
          ? "launcher"
          : "url";

      let siteUrl = String(data.url || "").trim();
      let iconBase64 = String(data.icon_base64 || "").trim();

      // El launcher no necesita una dirección web
      if (appType === "launcher") {
        siteUrl = "https://example.com";
      } else if (!siteUrl.startsWith("https://")) {
        return json({
          success: false,
          error: "La URL debe comenzar con https://"
        }, 400);
      }

      if (!appName || appName.length > 40) {
        return json({
          success: false,
          error: "Nombre inválido. Máximo 40 caracteres."
        }, 400);
      }

      if (!/^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$/.test(packageName)) {
        return json({
          success: false,
          error: "Identificador de paquete inválido."
        }, 400);
      }

      if (iconBase64.startsWith("data:")) {
        iconBase64 = iconBase64.replace(/^data:image\/png;base64,/, "");
      }

      iconBase64 = iconBase64.replace(/\s/g, "");

      if (iconBase64 && !/^[A-Za-z0-9+/]+={0,2}$/.test(iconBase64)) {
        return json({
          success: false,
          error: "La imagen no tiene un formato válido."
        }, 400);
      }

      if (iconBase64.length > 45000) {
        return json({
          success: false,
          error: "La imagen es demasiado grande."
        }, 400);
      }

      if (!env.GITHUB_TOKEN) {
        return json({
          success: false,
          error: "Falta configurar GITHUB_TOKEN en Cloudflare."
        }, 500);
      }

      const githubResponse = await fetch(
        "https://api.github.com/repos/lincarter208-beep/APK-MAKER./actions/workflows/build-apk.yml/dispatches",
        {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${env.GITHUB_TOKEN}`,
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "APK-MAKER"
          },
          body: JSON.stringify({
            ref: "main",
            inputs: {
              site_url: siteUrl,
              app_name: appName,
              package_name: packageName,
              app_type: appType,
              icon_base64: iconBase64
            }
          })
        }
      );

      if (!githubResponse.ok) {
        const errorText = await githubResponse.text();

        return json({
          success: false,
          error: "GitHub no pudo iniciar la compilación.",
          details: errorText
        }, githubResponse.status);
      }

      return json({
        success: true,
        message: appType === "launcher"
          ? "Compilación del launcher iniciada correctamente."
          : "Compilación de la aplicación iniciada correctamente.",
        type: appType,
        actions: "https://github.com/lincarter208-beep/APK-MAKER./actions"
      }, 202);

    } catch (error) {
      return json({
        success: false,
        error: error.message || "Error interno."
      }, 500);
    }
  }
};
