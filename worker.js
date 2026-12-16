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
        headers: { ...cors, "Content-Type": "application/json" }
      });

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }

    const url = new URL(request.url);

    if (url.pathname === "/api/health" && request.method === "GET") {
      return json({
        success: true,
        project: "APK-MAKER",
        version: "5.0",
        message: "Backend funcionando correctamente.",
        supported_types: ["url", "mobile", "tv", "html"]
      });
    }

    if (url.pathname !== "/api/build" || request.method !== "POST") {
      return json({ success: false, error: "Ruta no encontrada." }, 404);
    }

    try {
      const data = await request.json();

      const name = String(data.name || "").trim();
      const packageName = String(data.package || "").trim();
      const type = String(data.type || "url").toLowerCase();

      let siteUrl = String(data.url || "").trim();
      const html = String(data.launcher_html || "");

      let icon = String(data.icon_base64 || "").trim();
      let background = String(data.background_base64 || "").trim();

      if (!["url", "mobile", "tv", "html"].includes(type)) {
        return json({ success: false, error: "Tipo inválido." }, 400);
      }

      if (!name || name.length > 40) {
        return json({ success: false, error: "Nombre inválido." }, 400);
      }

      if (!/^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$/.test(packageName)) {
        return json({ success: false, error: "Identificador Android inválido." }, 400);
      }

      if (type === "url") {
        try {
          if (new URL(siteUrl).protocol !== "https:") throw new Error();
        } catch {
          return json({ success: false, error: "Ingresá una URL HTTPS válida." }, 400);
        }
      } else {
        siteUrl = "https://example.com";

        if (!html.trim()) {
          return json({ success: false, error: "Falta el código HTML." }, 400);
        }

        if (html.length > 55000) {
          return json({ success: false, error: "El HTML supera los 55000 caracteres." }, 400);
        }
      }

      const clean = value => value
        .replace(/^data:image\/[a-zA-Z0-9.+-]+;base64,/i, "")
        .replace(/\s/g, "");

      icon = clean(icon);
      background = clean(background);

      for (const [label, value] of [["icono", icon], ["fondo", background]]) {
        if (value && !/^[A-Za-z0-9+/]+={0,2}$/.test(value)) {
          return json({ success: false, error: `El ${label} no tiene Base64 válido.` }, 400);
        }

        if (value.length > 1400000) {
          return json({ success: false, error: `El ${label} supera el tamaño permitido.` }, 413);
        }
      }

      if (!env.GITHUB_TOKEN) {
        return json({ success: false, error: "Falta GITHUB_TOKEN en Cloudflare." }, 500);
      }

      const owner = "lincarter208-beep";
      const repo = "APK-MAKER.";
      const branch = "main";

      const headers = {
        "Authorization": `Bearer ${env.GITHUB_TOKEN}`,
        "Accept": "application/vnd.github+json",
        "Content-Type": "application/json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "APK-MAKER"
      };

      // Convierte texto UTF-8 a Base64.
      function textoBase64(text) {
        const bytes = new TextEncoder().encode(text);
        let binary = "";

        for (let i = 0; i < bytes.length; i += 8192) {
          binary += String.fromCharCode(...bytes.subarray(i, i + 8192));
        }

        return btoa(binary);
      }

      async function subirArchivo(path, contentBase64) {
        const encodedPath = path.split("/").map(encodeURIComponent).join("/");
        const endpoint =
          `https://api.github.com/repos/${owner}/${repo}/contents/${encodedPath}`;

        const response = await fetch(endpoint, {
          method: "PUT",
          headers,
          body: JSON.stringify({
            message: "APK Maker: preparar archivos de compilación",
            branch,
            content: contentBase64
          })
        });

        if (!response.ok) {
          const detail = await response.text();
          throw new Error(
            `No se pudo subir ${path}. GitHub ${response.status}: ${detail}`
          );
        }

        return await response.json();
      }

      // Cada compilación tiene su propia carpeta.
      const buildId = crypto.randomUUID();
      const folder = `apk-maker-builds/${buildId}`;

      let htmlPath = "";
      let iconPath = "";
      let backgroundPath = "";

      // Subir los archivos uno por uno.
      // Así no se supera el límite de workflow_dispatch.

      if (type !== "url") {
        htmlPath = `${folder}/launcher.html`;
        await subirArchivo(htmlPath, textoBase64(html));
      }

      if (icon) {
        iconPath = `${folder}/icon.png`;
        await subirArchivo(iconPath, icon);
      }

      if (background && (type === "mobile" || type === "tv")) {
        backgroundPath = `${folder}/background.png`;
        await subirArchivo(backgroundPath, background);
      }

      // Iniciar GitHub Actions enviando únicamente las rutas.
      const dispatchUrl =
        `https://api.github.com/repos/${owner}/${repo}/actions/workflows/build-apk.yml/dispatches`;

      const payload = {
        ref: branch,
        inputs: {
          site_url: siteUrl,
          app_name: name,
          package_name: packageName,
          app_type: type,
          launcher_path: htmlPath,
          icon_path: iconPath,
          background_path: backgroundPath
        }
      };

      const response = await fetch(dispatchUrl, {
        method: "POST",
        headers,
        body: JSON.stringify(payload)
      });

      if (!response.ok) {
        const detail = await response.text();

        return json({
          success: false,
          error: "GitHub no pudo iniciar la compilación.",
          github_status: response.status,
          details: detail
        }, 502);
      }

      return json({
        success: true,
        message: "Archivos subidos e inicio de compilación solicitado.",
        type,
        build_id: buildId,
        actions: `https://github.com/${owner}/${repo}/actions`
      }, 202);

    } catch (error) {
      return json({
        success: false,
        error: error.message || "Error interno."
      }, 500);
    }
  }
};
