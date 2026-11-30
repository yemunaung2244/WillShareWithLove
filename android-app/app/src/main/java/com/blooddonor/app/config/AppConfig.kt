package com.blooddonor.app.config

object AppConfig {
    const val CLOUD_ENDPOINT_URL: String = "https://willsharewithlove-supabase-gateway.astrok-pro-mobile.workers.dev"
    const val CLOUD_PUBLIC_TOKEN: String = "sb_publishable_Pi2lvpUgXmXRsQTfPc3gHA_owa19Fze"

    const val APP_NAME: String = "WillShareWithLove"
    const val DEFAULT_ORG_NAME: String = "ချစ်ခြင်းများဖြင့် မျှဝေကြမယ် အစီအစဉ်"
    const val DEFAULT_ORG_SUBTITLE: String = "WillShareWithLove • သွေးလှူရှင်စီမံခန့်ခွဲမှု"
    const val DEFAULT_REGISTRATION_URL: String = ""
    const val DEFAULT_HOTLINE: String = ""

    const val MEDICAL_DISCLAIMER_MM: String =
        "သွေးလှူဒါန်းရန် ဆေးဘက်ဆိုင်ရာ သင့်လျော်မှုကို သက်ဆိုင်ရာ ကျန်းမာရေးတာဝန်ရှိသူများ၏ စစ်ဆေးအတည်ပြုချက်ဖြင့်သာ သတ်မှတ်ရမည်ဖြစ်ပါသည်။"

    val isCloudConfigured: Boolean
        get() = CLOUD_ENDPOINT_URL.isNotBlank() && CLOUD_PUBLIC_TOKEN.isNotBlank()
}
