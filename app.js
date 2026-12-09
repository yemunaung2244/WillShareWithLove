/**
 * Web-Based Blood Donor Registration Form (WillShareWithLove)
 * - Simplified donor fields (Name, Age, Blood Group, Phone, Township, Last Donation Date & Count)
 * - Smart 4-Way Multi-Gateway Failover (Vercel -> Netlify -> Cloudflare -> Direct Supabase)
 */

const WEB_CONFIG = {
  PAGES_GATEWAY_URL: "https://willsharewithlove.pages.dev",
  VERCEL_GATEWAY_URL: "https://vercel-gateway-seven-delta.vercel.app",
  NETLIFY_GATEWAY_URL: "https://whimsical-liger-be48bb.netlify.app",
  CLOUDFLARE_GATEWAY_URL: "https://willsharewithlove-supabase-gateway.astrok-pro-mobile.workers.dev",
  DIRECT_SUPABASE_URL: "https://jmumudxjghkmwemihlox.supabase.co",
  CLOUD_HEADER: "sb_publishable_Pi2lvpUgXmXRsQTfPc3gHA_owa19Fze",
};

function getOrderedEndpoints() {
  const list = [];

  // When hosted on Cloudflare Pages (*.pages.dev), use same-origin /rest/v1/* first (zero CORS, VPN-free)
  if (typeof window !== "undefined" && window.location && /\.pages\.dev$/i.test(window.location.hostname)) {
    list.push(window.location.origin);
  }

  list.push(
    WEB_CONFIG.PAGES_GATEWAY_URL,
    WEB_CONFIG.VERCEL_GATEWAY_URL,
    WEB_CONFIG.NETLIFY_GATEWAY_URL,
    WEB_CONFIG.CLOUDFLARE_GATEWAY_URL,
    WEB_CONFIG.DIRECT_SUPABASE_URL
  );

  const unique = [...new Set(list.map((u) => (u || "").trim().replace(/\/$/, "")).filter(Boolean))];
  try {
    const saved = localStorage.getItem("wswl_working_gateway");
    if (saved && unique.includes(saved)) {
      return [saved, ...unique.filter((u) => u !== saved)];
    }
  } catch (_) {
    // ignore storage errors
  }
  return unique;
}

let selectedBloodGroup = "O+";

function initOrgBrandingFromUrl() {
  if (typeof window === "undefined") return;
  const params = new URLSearchParams(window.location.search);
  const org = params.get("org");
  const titleEl = document.getElementById("orgNameTitle");
  if (org && titleEl) {
    titleEl.textContent = org;
    document.title = `${org} — သွေးလှူရှင် စာရင်းပေးသွင်းရန်`;
  }
}

function bindChoiceChips() {
  if (typeof document === "undefined") return;

  document.querySelectorAll("#bloodGroupGrid .blood-chip").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("#bloodGroupGrid .blood-chip").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      selectedBloodGroup = btn.dataset.bg;
    });
  });
}

function validateDonorPayload(data) {
  if (!data.full_name || data.full_name.trim().length < 2) {
    return "ကျေးဇူးပြု၍ အမည်အပြည့်အစုံ ဖြည့်သွင်းပါ။";
  }
  if (!Number.isInteger(data.age) || data.age < 18 || data.age > 65) {
    return "အသက်သည် ၁၈ နှစ်မှ ၆၅ နှစ်အတွင်း ဖြစ်ရပါမည်။";
  }
  const digits = (data.phone || "").replace(/\D/g, "");
  if (digits.length < 7) {
    return "မှန်ကန်သော ဖုန်းနံပါတ် ဖြည့်သွင်းပါ။";
  }
  if (!data.township || data.township.trim().length < 2) {
    return "မြို့နယ် / နေရပ်ဒေသ ဖြည့်သွင်းပါ။";
  }
  if (!data.consent_accepted) {
    return "ကိုယ်ရေးအချက်အလက် သိမ်းဆည်းအသုံးပြုခွင့် သဘောတူညီချက်ကို အမှန်ခြစ်ပေးပါ။";
  }
  return null;
}

async function postToEndpoint(baseUrl, payload, timeoutMs = 10000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  try {
    // Google Apps Script VPN-free gateway (CORS simple request via text/plain, no preflight)
    if (baseUrl.includes("script.google.com")) {
      const res = await fetch(baseUrl, {
        method: "POST",
        headers: { "Content-Type": "text/plain;charset=utf-8" },
        body: JSON.stringify({
          method: "POST",
          path: "/rest/v1/donors",
          prefer: "return=minimal",
          payload,
        }),
        signal: controller.signal,
      });

      const text = await res.text();
      let parsed = null;
      try {
        parsed = JSON.parse(text);
      } catch (_) {}

      if (res.ok && parsed && parsed.ok) {
        try {
          localStorage.setItem("wswl_working_gateway", baseUrl);
        } catch (_) {}
        return { ok: true, gateway: baseUrl };
      }

      const status = (parsed && parsed.status) || res.status;
      const innerBody = (parsed && parsed.body) || text;
      let isPostgrestJsonError = false;
      let detail = innerBody;
      try {
        const inner = JSON.parse(innerBody);
        if (inner && (inner.code || inner.message || inner.hint)) {
          isPostgrestJsonError = true;
          detail = inner.message || inner.error_description || innerBody;
        }
      } catch (_) {}

      const err = new Error(`Server Error (${status})${detail ? `: ${detail}` : ""}`);
      err.httpStatus = status;
      err.isDatabaseValidationError =
        isPostgrestJsonError && (status === 400 || status === 409 || status === 422);
      throw err;
    }

    const endpoint = `${baseUrl}/rest/v1/donors`;
    const headers = {
      apikey: WEB_CONFIG.CLOUD_HEADER,
      "Content-Type": "application/json",
      Prefer: "return=minimal",
    };
    if (WEB_CONFIG.CLOUD_HEADER.startsWith("eyJ")) {
      headers.Authorization = `Bearer ${WEB_CONFIG.CLOUD_HEADER}`;
    }

    const res = await fetch(endpoint, {
      method: "POST",
      headers,
      body: JSON.stringify(payload),
      signal: controller.signal,
    });

    if (res.ok) {
      try {
        localStorage.setItem("wswl_working_gateway", baseUrl);
      } catch (_) {}
      return { ok: true, gateway: baseUrl };
    }

    let detail = "";
    let isPostgrestJsonError = false;
    try {
      const text = await res.text();
      const parsed = JSON.parse(text);
      if (parsed && (parsed.code || parsed.message || parsed.hint)) {
        isPostgrestJsonError = true;
      }
      detail = parsed.message || parsed.error_description || text;
    } catch (_) {}

    const err = new Error(`Server Error (${res.status})${detail ? `: ${detail}` : ""}`);
    err.httpStatus = res.status;
    err.isDatabaseValidationError =
      isPostgrestJsonError && (res.status === 400 || res.status === 409 || res.status === 422);
    throw err;
  } finally {
    clearTimeout(timer);
  }
}

async function submitDonorRecord(payload) {
  if (typeof navigator !== "undefined" && navigator.onLine === false) {
    throw new Error("အင်တာနက် ချိတ်ဆက်မှု မရှိပါ။ အင်တာနက်ဖွင့်ပြီး ထပ်မံကြိုးစားပါ။");
  }

  const endpoints = getOrderedEndpoints();
  let lastError = null;

  for (const baseUrl of endpoints) {
    try {
      return await postToEndpoint(baseUrl, payload, 8000);
    } catch (err) {
      lastError = err;
      // Stop immediately only on genuine Supabase/PostgREST data validation errors (400/409/422)
      // Fail over on 401/403/404/5xx/CORS/network/timeout so misconfigured or blocked gateways are bypassed!
      if (err.isDatabaseValidationError) {
        throw err;
      }
    }
  }

  if (lastError && lastError.name === "AbortError") {
    throw new Error("ဆာဗာ Gateway အားလုံး ချိတ်ဆက်မှု အချိန်ကြာလွန်းနေပါသည် — အင်တာနက်လိုင်း စစ်ဆေးပြီး ထပ်မံပေးပို့ပါ။");
  }
  throw lastError || new Error("ဆာဗာသို့ ချိတ်ဆက်၍မရပါ။");
}

function initFormHandler() {
  if (typeof document === "undefined") return;

  const form = document.getElementById("donorForm");
  const errorEl = document.getElementById("formError");
  const submitBtn = document.getElementById("submitBtn");
  const formSection = document.getElementById("formSection");
  const successSection = document.getElementById("successSection");
  const registerAnotherBtn = document.getElementById("registerAnotherBtn");

  if (!form) return;

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    errorEl.hidden = true;

    const township = document.getElementById("township").value.trim();
    const payload = {
      full_name: document.getElementById("fullName").value.trim(),
      age: parseInt(document.getElementById("age").value, 10),
      gender: "အခြား",
      blood_group: selectedBloodGroup,
      phone: document.getElementById("phone").value.trim(),
      township: township,
      address: township,
      weight_lbs: null,
      last_donation_date: document.getElementById("lastDonationDate").value || null,
      donation_count: parseInt(document.getElementById("donationCount").value, 10) || 0,
      health_notes: "",
      consent_accepted: document.getElementById("consentAccepted").checked,
      consent_accepted_at: new Date().toISOString(),
      status: "PENDING",
      registered_via: "WEB_LINK",
    };

    const err = validateDonorPayload(payload);
    if (err) {
      errorEl.textContent = err;
      errorEl.hidden = false;
      errorEl.scrollIntoView({ behavior: "smooth", block: "center" });
      return;
    }

    submitBtn.disabled = true;
    submitBtn.textContent = "ပေးပို့နေပါသည်...";

    try {
      await submitDonorRecord(payload);
      formSection.hidden = true;
      successSection.hidden = false;
      form.reset();
    } catch (ex) {
      errorEl.textContent = `ပေးပို့ရာတွင် အမှားဖြစ်ပွားပါသည် — ${ex.message}`;
      errorEl.hidden = false;
      errorEl.scrollIntoView({ behavior: "smooth", block: "center" });
    } finally {
      submitBtn.disabled = false;
      submitBtn.textContent = "စာရင်းပေးသွင်းမည်";
    }
  });

  if (registerAnotherBtn) {
    registerAnotherBtn.addEventListener("click", () => {
      successSection.hidden = true;
      formSection.hidden = false;
    });
  }
}

if (typeof document !== "undefined") {
  document.addEventListener("DOMContentLoaded", () => {
    initOrgBrandingFromUrl();
    bindChoiceChips();
    initFormHandler();
  });
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { validateDonorPayload, getOrderedEndpoints };
}
