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
        version: "4.1",
        message: "Backend funcionando correctamente.",
        supported_types: ["url", "mobile", "tv", "html"]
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
      const requestedType = String(data.type || "url").toLowerCase();

      if (!["url", "mobile", "tv", "html"].includes(requestedType)) {
        return json({
          success: false,
          error: "Tipo de aplicación inválido."
        }, 400);
      }

      const appType = requestedType;

      let siteUrl = String(data.url || "").trim();
      let iconBase64 = String(data.icon_base64 || "").trim();
      let launcherHtml = String(data.launcher_html || "");
      let backgroundBase64 = String(data.background_base64 || "").trim();

      if (appType === "url") {
        if (!siteUrl.startsWith("https://")) {
          return json({
            success: false,
            error: "La URL debe comenzar con https://"
          }, 400);
        }
      } else {
        siteUrl = "https://example.com";

        if (!launcherHtml.trim()) {
          return json({
            success: false,
            error: appType === "html"
              ? "Falta el código HTML de la aplicación."
              : "Falta el código HTML del launcher."
          }, 400);
        }

        if (launcherHtml.length > 55000) {
          return json({
            success: false,
            error: "El código HTML es demasiado largo. Máximo 55000 caracteres."
          }, 400);
        }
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

      const limpiarImagen = (value) => {
        return value
          .replace(/^data:image\/[a-zA-Z0-9.+-]+;base64,/i, "")
          .replace(/\s/g, "");
      };

      iconBase64 = limpiarImagen(iconBase64);
      backgroundBase64 = limpiarImagen(backgroundBase64);

      for (const [name, value] of [
        ["icono", iconBase64],
        ["fondo", backgroundBase64]
      ]) {
        if (value && !/^[A-Za-z0-9+/]+={0,2}$/.test(value)) {
          return json({
            success: false,
            error: `La imagen de ${name} no tiene un formato válido.`
          }, 400);
        }

        if (value.length > 45000) {
          return json({
            success: false,
            error: `La imagen de ${name} es demasiado grande.`
          }, 400);
        }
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
              icon_base64: iconBase64,
              launcher_html: launcherHtml,
              background_base64: backgroundBase64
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

      const messages = {
        url: "Compilación de la aplicación desde URL iniciada.",
        mobile: "Compilación del launcher móvil iniciada.",
        tv: "Compilación del launcher Android TV iniciada.",
        html: "Compilación de la aplicación HTML iniciada."
      };

      return json({
        success: true,
        message: messages[appType],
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
