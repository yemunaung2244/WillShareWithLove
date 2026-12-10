package com.blooddonor.app.config

object AppConfig {
    // Primary + automatic multi-gateway fallback endpoints (tried in order until one connects)
    const val GOOGLE_SCRIPT_GATEWAY_URL: String = "https://script.google.com/macros/s/AKfycby3Q1hENRl65Sbyowa23zIUmEKyd0V2I96s9b9huHIGQvKZ85mBSJtQe3tqvUl_ULQLuQ/exec"
    const val NETLIFY_GATEWAY_URL: String = "https://whimsical-liger-be48bb.netlify.app"
    const val DIRECT_SUPABASE_URL: String = "https://jmumudxjghkmwemihlox.supabase.co"

    // Backward-compatible primary endpoint reference
    const val CLOUD_ENDPOINT_URL: String = GOOGLE_SCRIPT_GATEWAY_URL
    const val CLOUD_PUBLIC_TOKEN: String = "sb_publishable_Pi2lvpUgXmXRsQTfPc3gHA_owa19Fze"

    val CLOUD_ENDPOINTS: List<String>
        get() = listOf(
            GOOGLE_SCRIPT_GATEWAY_URL,
            NETLIFY_GATEWAY_URL,
            DIRECT_SUPABASE_URL
        ).map { it.trim().trimEnd('/') }.filter { it.isNotBlank() }.distinct()

    const val APP_NAME: String = "WillShareWithLove"
    const val DEFAULT_ORG_NAME: String = "ချစ်ခြင်းများဖြင့် မျှဝေကြမယ် အစီအစဉ်"
    const val DEFAULT_ORG_SUBTITLE: String = "WillShareWithLove • သွေးလှူရှင်စီမံခန့်ခွဲမှု"
    const val DEFAULT_REGISTRATION_URL: String = "https://yemunaung2244.github.io/WillShareWithLove/"
    const val DEFAULT_HOTLINE: String = ""

    const val MEDICAL_DISCLAIMER_MM: String =
        "သွေးလှူဒါန်းရန် ဆေးဘက်ဆိုင်ရာ သင့်လျော်မှုကို သက်ဆိုင်ရာ ကျန်းမာရေးတာဝန်ရှိသူများ၏ စစ်ဆေးအတည်ပြုချက်ဖြင့်သာ သတ်မှတ်ရမည်ဖြစ်ပါသည်။"

    val isCloudConfigured: Boolean
        get() = CLOUD_ENDPOINTS.isNotEmpty() && CLOUD_PUBLIC_TOKEN.isNotBlank()
}
