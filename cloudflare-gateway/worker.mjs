const SUPABASE_ORIGIN = "https://jmumudxjghkmwemihlox.supabase.co";
const ALLOWED_PREFIXES = [
  "/auth/", "/rest/", "/functions/", "/storage/", "/realtime/", "/graphql/",
];

function applyCorsHeaders(headers, request) {
  const origin = request.headers.get("Origin") || "*";
  headers.set("Access-Control-Allow-Origin", origin);
  headers.set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
  headers.set(
    "Access-Control-Allow-Headers",
    request.headers.get("Access-Control-Request-Headers") || "apikey, authorization, content-type, prefer, x-client-info"
  );
  headers.set("Access-Control-Max-Age", "86400");
}

export function createGateway(fetchUpstream) {
  return async (request) => {
    const incoming = new URL(request.url);

    if (incoming.pathname === "/gateway-health") {
      return new Response("WillShareWithLove gateway ready", { status: 200 });
    }

    if (request.method === "OPTIONS") {
      const preflightHeaders = new Headers();
      applyCorsHeaders(preflightHeaders, request);
      return new Response(null, { status: 204, headers: preflightHeaders });
    }

    if (!ALLOWED_PREFIXES.some((prefix) => incoming.pathname.startsWith(prefix))) {
      return new Response("Not found", { status: 404 });
    }

    const upstreamUrl = new URL(incoming.pathname + incoming.search, SUPABASE_ORIGIN);
    const upstreamRequest = new Request(upstreamUrl, request);
    let upstreamResponse;
    try {
      upstreamResponse = await fetchUpstream(upstreamRequest, { redirect: "manual" });
    } catch {
      return new Response("Upstream unavailable", { status: 502 });
    }

    const headers = new Headers(upstreamResponse.headers);
    applyCorsHeaders(headers, request);

    const location = headers.get("location");
    if (location && upstreamResponse.status >= 300 && upstreamResponse.status < 400) {
      try {
        const redirect = new URL(location, upstreamUrl);
        if (
          redirect.origin === SUPABASE_ORIGIN &&
          ALLOWED_PREFIXES.some((prefix) => redirect.pathname.startsWith(prefix))
        ) {
          redirect.protocol = incoming.protocol;
          redirect.host = incoming.host;
          headers.set("location", redirect.toString());
        }
      } catch {
        // Keep upstream Location unchanged
      }
    }

    return new Response(upstreamResponse.body, {
      status: upstreamResponse.status,
      statusText: upstreamResponse.statusText,
      headers,
    });
  };
}

export default { fetch: createGateway(fetch) };
