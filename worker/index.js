
export default {
  async fetch(request) {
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

    if (url.pathname === "/api/build" && request.method === "POST") {
      return Response.json({
        success: false,
        message: "El sistema de compilación todavía no está conectado."
      }, { status: 501, headers });
    }

    return Response.json({
      success: true,
      project: "APK-MAKER",
      message: "Backend funcionando",
      endpoints: ["/api/health", "/api/build"]
    }, { headers });
  }
};
