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
        version: "4.2",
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
      const appType = String(data.type || "url").toLowerCase();

      let siteUrl = String(data.url || "").trim();
      let iconBase64 = String(data.icon_base64 || "").trim();
      let launcherHtml = String(data.launcher_html || "");
      let backgroundBase64 = String(data.background_base64 || "").trim();

      if (!["url", "mobile", "tv", "html"].includes(appType)) {
        return json({
          success: false,
          error: "Tipo de aplicación inválido."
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
          error: "Identificador Android inválido."
        }, 400);
      }

      if (appType === "url") {
        try {
          const parsed = new URL(siteUrl);

          if (parsed.protocol !== "https:") {
            throw new Error();
          }
        } catch {
          return json({
            success: false,
            error: "Ingresá una dirección HTTPS válida."
          }, 400);
        }
      } else {
        siteUrl = "https://example.com";

        if (!launcherHtml.trim()) {
          return json({
            success: false,
            error: "Falta el código HTML de la aplicación."
          }, 400);
        }
      }

      const limpiarImagen = value =>
        value
          .replace(/^data:image\/[a-zA-Z0-9.+-]+;base64,/i, "")
          .replace(/\s/g, "");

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
            error: `La imagen de ${name} supera el límite permitido.`
          }, 400);
        }
      }

      if (launcherHtml.length > 55000) {
        return json({
          success: false,
          error: "El HTML supera los 55000 caracteres."
        }, 400);
      }

      if (!env.GITHUB_TOKEN) {
        return json({
          success: false,
          error: "Falta configurar GITHUB_TOKEN en Cloudflare."
        }, 500);
      }

      const payload = {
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
      };

      // GitHub limita el payload de workflow_dispatch.
      const payloadSize = new TextEncoder().encode(
        JSON.stringify(payload)
      ).length;

      if (payloadSize > 60000) {
        return json({
          success: false,
          error: "El proyecto es demasiado grande para enviarlo a GitHub.",
          details: "Reducí el tamaño del HTML, el icono o el fondo. El límite de seguridad de este envío es 60000 bytes.",
          payload_size: payloadSize
        }, 413);
      }

      const githubResponse = await fetch(
        "https://api.github.com/repos/lincarter208-beep/APK-MAKER./actions/workflows/build-apk.yml/dispatches",
        {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${env.GITHUB_TOKEN}`,
            "Accept": "application/vnd.github+json",
            "Content-Type": "application/json",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "APK-MAKER"
          },
          body: JSON.stringify(payload)
        }
      );

      if (!githubResponse.ok) {
        const errorText = await githubResponse.text();

        let githubMessage = errorText;

        try {
          const parsed = JSON.parse(errorText);
          githubMessage = parsed.message || errorText;
        } catch {}

        let explanation = "GitHub rechazó la solicitud.";

        if (githubResponse.status === 401) {
          explanation = "El token de GitHub no es válido o ha caducado.";
        } else if (githubResponse.status === 403) {
          explanation = "El token no tiene permisos Actions: write o GitHub Actions está restringido.";
        } else if (githubResponse.status === 404) {
          explanation = "No se encontró el repositorio o el workflow. Comprobá el nombre y la ruta.";
        } else if (githubResponse.status === 422) {
          explanation = "GitHub rechazó los datos enviados. Revisá los inputs, la rama main y el tamaño del payload.";
        }

        return json({
          success: false,
          error: explanation,
          github_status: githubResponse.status,
          details: githubMessage
        }, 502);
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
        payload_size: payloadSize,
        actions: "https://github.com/lincarter208-beep/APK-MAKER./actions"
      }, 202);

    } catch (error) {
      return json({
        success: false,
        error: error.message || "Error interno del servidor."
      }, 500);
    }
  }
};
