const SUPABASE_ORIGIN = "https://jmumudxjghkmwemihlox.supabase.co";

function corsHeaders(request) {
  const origin = request.headers.get("Origin") || "*";
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Methods": "GET, POST, PUT, PATCH, DELETE, OPTIONS",
    "Access-Control-Allow-Headers":
      request.headers.get("Access-Control-Request-Headers") ||
      "apikey, authorization, content-type, prefer, x-client-info",
    "Access-Control-Max-Age": "86400",
    "Cache-Control": "private, no-store",
  };
}

export async function onRequest(context) {
  const { request } = context;

  if (request.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders(request) });
  }

  const incoming = new URL(request.url);
  const upstreamUrl = new URL(incoming.pathname + incoming.search, SUPABASE_ORIGIN);

  const forwardHeaders = new Headers(request.headers);
  forwardHeaders.delete("host");
  forwardHeaders.delete("cf-connecting-ip");
  forwardHeaders.delete("cf-ipcountry");
  forwardHeaders.delete("cf-ray");
  forwardHeaders.delete("cf-visitor");

  const init = {
    method: request.method,
    headers: forwardHeaders,
    redirect: "manual",
  };
  if (request.method !== "GET" && request.method !== "HEAD") {
    init.body = request.body;
  }

  let upstreamRes;
  try {
    upstreamRes = await fetch(upstreamUrl.toString(), init);
  } catch (err) {
    return new Response(JSON.stringify({ error: "Upstream unavailable" }), {
      status: 502,
      headers: { "Content-Type": "application/json", ...corsHeaders(request) },
    });
  }

  const outHeaders = new Headers(upstreamRes.headers);
  for (const [k, v] of Object.entries(corsHeaders(request))) {
    outHeaders.set(k, v);
  }

  return new Response(upstreamRes.body, {
    status: upstreamRes.status,
    statusText: upstreamRes.statusText,
    headers: outHeaders,
  });
}
