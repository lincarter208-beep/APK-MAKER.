
export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    const headers = {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };

    const json = (data, status = 200) =>
      new Response(JSON.stringify(data), { status, headers });

    if (request.method === "OPTIONS") {
      return new Response(null, { headers });
    }

    if (url.pathname === "/api/health") {
      return json({
        success: true,
        project: "APK-MAKER",
        status: "online",
        buildSystem: "github-actions"
      });
    }

    if (url.pathname === "/api/build" && request.method === "POST") {
      let data;

      try {
        data = await request.json();
      } catch {
        return json({ success: false, message: "JSON no válido." }, 400);
      }

      const siteUrl = String(data.url || "").trim();
      const appName = String(data.name || "").trim();
      const packageName = String(data.package || "").trim();

      if (!/^https:\/\/[^ ]+/i.test(siteUrl)) {
        return json({ success: false, message: "Ingresá una URL HTTPS válida." }, 400);
      }

      if (!appName || appName.length > 40) {
        return json({ success: false, message: "Nombre no válido (máximo 40 caracteres)." }, 400);
      }

      if (!/^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$/.test(packageName)) {
        return json({ success: false, message: "Paquete no válido. Ejemplo: com.misitio.app" }, 400);
      }

      if (!env.GITHUB_TOKEN) {
        return json({ success: false, message: "Falta configurar GITHUB_TOKEN en Cloudflare." }, 500);
      }

      const response = await fetch(
        "https://api.github.com/repos/lincarter208-beep/APK-MAKER/actions/workflows/build-apk.yml/dispatches",
        {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${env.GITHUB_TOKEN}`,
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "Content-Type": "application/json"
          },
          body: JSON.stringify({
            ref: "main",
            inputs: {
              site_url: siteUrl,
              app_name: appName,
              package_name: packageName
            }
          })
        }
      );

      if (!response.ok) {
        const detail = await response.text();
        return json({
          success: false,
          message: "GitHub no pudo iniciar la compilación.",
          detail: detail.slice(0, 500)
        }, 502);
      }

      return json({
        success: true,
        message: "Compilación iniciada. Revisá GitHub Actions para descargar el APK.",
        actions: "https://github.com/lincarter208-beep/APK-MAKER/actions"
      }, 202);
    }

    return json({
      success: true,
      project: "APK-MAKER",
      message: "Backend funcionando correctamente.",
      endpoints: ["/api/health", "/api/build"]
    });
  }
};
