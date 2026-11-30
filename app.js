/**
 * Web-Based Blood Donor Registration Form (WillShareWithLove)
 * - Automatic Multi-Gateway Failover (Vercel -> Netlify -> Cloudflare -> Direct Supabase)
 * - Designed for Myanmar ISPs to work without a VPN.
 */

const WEB_CONFIG = {
  VERCEL_GATEWAY_URL: "https://vercel-gateway-seven-delta.vercel.app",
  NETLIFY_GATEWAY_URL: "https://whimsical-liger-be48bb.netlify.app",
  CLOUDFLARE_GATEWAY_URL: "https://willsharewithlove-supabase-gateway.astrok-pro-mobile.workers.dev",
  DIRECT_SUPABASE_URL: "https://jmumudxjghkmwemihlox.supabase.co",
  CLOUD_HEADER: "sb_publishable_Pi2lvpUgXmXRsQTfPc3gHA_owa19Fze",
};

function getOrderedEndpoints() {
  const list = [
    WEB_CONFIG.VERCEL_GATEWAY_URL,
    WEB_CONFIG.NETLIFY_GATEWAY_URL,
    WEB_CONFIG.CLOUDFLARE_GATEWAY_URL,
    WEB_CONFIG.DIRECT_SUPABASE_URL,
  ]
    .map((u) => (u || "").trim().replace(/\/$/, ""))
    .filter(Boolean);

  const unique = [...new Set(list)];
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

let selectedGender = "ကျား";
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

  document.querySelectorAll("#genderGroup .choice-chip").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("#genderGroup .choice-chip").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      selectedGender = btn.dataset.gender;
    });
  });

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
  if (!data.township || !data.address) {
    return "မြို့နယ်နှင့် နေရပ်လိပ်စာ ဖြည့်သွင်းပါ။";
  }
  if (!data.consent_accepted) {
    return "ကိုယ်ရေးအချက်အလက် သိမ်းဆည်းအသုံးပြုခွင့် သဘောတူညီချက်ကို အမှန်ခြစ်ပေးပါ။";
  }
  return null;
}

async function postToEndpoint(baseUrl, payload, timeoutMs = 8000) {
  const endpoint = `${baseUrl}/rest/v1/donors`;
  const headers = {
    apikey: WEB_CONFIG.CLOUD_HEADER,
    "Content-Type": "application/json",
    Prefer: "return=minimal",
  };
  if (WEB_CONFIG.CLOUD_HEADER.startsWith("eyJ")) {
    headers.Authorization = `Bearer ${WEB_CONFIG.CLOUD_HEADER}`;
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  try {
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
    try {
      const text = await res.text();
      const parsed = JSON.parse(text);
      detail = parsed.message || parsed.error_description || text;
    } catch (_) {}

    const err = new Error(`Server Error (${res.status})${detail ? `: ${detail}` : ""}`);
    err.httpStatus = res.status;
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
      // If it's a real 4xx database/validation error (not network/5xx), stop immediately
      if (err.httpStatus && err.httpStatus >= 400 && err.httpStatus < 500) {
        throw err;
      }
      // Otherwise automatically fail over to the next gateway!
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

    const payload = {
      full_name: document.getElementById("fullName").value.trim(),
      age: parseInt(document.getElementById("age").value, 10),
      gender: selectedGender,
      blood_group: selectedBloodGroup,
      phone: document.getElementById("phone").value.trim(),
      township: document.getElementById("township").value.trim(),
      address: document.getElementById("address").value.trim(),
      weight_lbs: parseInt(document.getElementById("weightLbs").value, 10) || null,
      last_donation_date: document.getElementById("lastDonationDate").value || null,
      donation_count: parseInt(document.getElementById("donationCount").value, 10) || 0,
      health_notes: document.getElementById("healthNotes").value.trim(),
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
