
export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    const headers = {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { headers });
    }

    // Estado del sistema
    if (url.pathname === "/api/health") {
      return Response.json({
        success: true,
        project: "APK-MAKER",
        version: "1.0",
        status: "online",
        services: {
          webToApk: "preparing",
          mobileLauncher: "preparing",
          tvLauncher: "preparing",
          buildSystem: "pending"
        }
      }, { headers });
    }

    // Preparar una solicitud de compilación
    if (url.pathname === "/api/build" && request.method === "POST") {
      let data;

      try {
        data = await request.json();
      } catch {
        return Response.json({
          success: false,
          message: "El contenido enviado no es JSON válido."
        }, { status: 400, headers });
      }

      const allowedTypes = ["url", "mobile", "tv"];

      if (!allowedTypes.includes(data.type)) {
        return Response.json({
          success: false,
          message: "Tipo de aplicación no válido."
        }, { status: 400, headers });
      }

      return Response.json({
        success: false,
        project: "APK-MAKER",
        message: "La configuración fue recibida, pero el sistema de compilación todavía no está conectado.",
        received: {
          type: data.type,
          name: data.name || null,
          package: data.package || null
        }
      }, { status: 501, headers });
    }

    // Información principal
    return Response.json({
      success: true,
      project: "APK-MAKER",
      message: "Backend funcionando correctamente.",
      version: "1.0",
      endpoints: [
        "/api/health",
        "/api/build"
      ]
    }, { headers });
  }
};
