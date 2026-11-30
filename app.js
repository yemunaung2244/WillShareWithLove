/**
 * Web-Based Blood Donor Registration Form
 * - No app installation required for donors.
 * - Submits directly to Supabase `donors` table with status = 'PENDING' (Yellow).
 * - Falls back to local demo storage when CLOUD_URL is not configured yet.
 */

const WEB_CONFIG = {
  CLOUD_URL: "https://willsharewithlove-supabase-gateway.astrok-pro-mobile.workers.dev",
  CLOUD_HEADER: "sb_publishable_Pi2lvpUgXmXRsQTfPc3gHA_owa19Fze",
};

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

async function submitDonorRecord(payload) {
  if (WEB_CONFIG.CLOUD_URL && WEB_CONFIG.CLOUD_HEADER) {
    if (typeof navigator !== "undefined" && navigator.onLine === false) {
      throw new Error("အင်တာနက် ချိတ်ဆက်မှု မရှိပါ။ အင်တာနက်ဖွင့်ပြီး ထပ်မံကြိုးစားပါ။");
    }

    const endpoint = `${WEB_CONFIG.CLOUD_URL.replace(/\/$/, "")}/rest/v1/donors`;
    const headers = {
      apikey: WEB_CONFIG.CLOUD_HEADER,
      "Content-Type": "application/json",
      Prefer: "return=minimal",
    };
    if (WEB_CONFIG.CLOUD_HEADER.startsWith("eyJ")) {
      headers.Authorization = `Bearer ${WEB_CONFIG.CLOUD_HEADER}`;
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 15000);

    try {
      const res = await fetch(endpoint, {
        method: "POST",
        headers,
        body: JSON.stringify(payload),
        signal: controller.signal,
      });

      if (!res.ok) {
        let detail = "";
        try {
          const text = await res.text();
          const parsed = JSON.parse(text);
          detail = parsed.message || parsed.error_description || text;
        } catch (_) {
          // ignore parse error
        }
        throw new Error(`Server Error (${res.status})${detail ? `: ${detail}` : ""}`);
      }
      return { mode: "cloud" };
    } catch (err) {
      if (err && err.name === "AbortError") {
        throw new Error("ဆာဗာချိတ်ဆက်မှု အချိန်ကြာလွန်းနေပါသည် (15s Timeout) — အင်တာနက် သို့မဟုတ် VPN စစ်ဆေးပြီး ထပ်မံပေးပို့ပါ။");
      }
      if (err && /Failed to fetch|NetworkError|Load failed/i.test(err.message || "")) {
        throw new Error("Supabase ဆာဗာသို့ ချိတ်ဆက်၍မရပါ — Chrome/Safari Browser မှဖွင့်၍ အင်တာနက်ချိတ်ဆက်မှု စစ်ဆေးပါ။");
      }
      throw err;
    } finally {
      clearTimeout(timer);
    }
  }

  // Local Demo fallback (for testing before cloud keys are connected)
  const existing = JSON.parse(localStorage.getItem("pending_web_donors") || "[]");
  existing.unshift({ ...payload, submitted_at: new Date().toISOString() });
  localStorage.setItem("pending_web_donors", JSON.stringify(existing));
  return { mode: "demo" };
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
  module.exports = { validateDonorPayload };
}
