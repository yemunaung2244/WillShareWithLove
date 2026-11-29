# Blood Donor Management System (သွေးလှူရှင်စာရင်း စီမံခန့်ခွဲမှုစနစ်)

သွေးလှူရှင်များ စာရင်းပေးသွင်းခြင်းမှစ၍ အတည်ပြုခြင်း၊ ရှာဖွေရွေးချယ်ခြင်း၊ သွေးလှူဒါန်းမှုမှတ်တမ်းတင်ခြင်း၊ အရေးပေါ်သွေးလိုအပ်မှုစီမံခြင်းနှင့် စာရင်းအင်းထုတ်ယူခြင်းအထိ တစ်နေရာတည်းတွင် စီမံခန့်ခွဲနိုင်သည့် **Android Application + Web Donor Registration Form + Supabase Cloud Database** စနစ်အပြည့်အစုံဖြစ်ပါသည်။

## ဖိုင်ဖွဲ့စည်းပုံ (Project Structure)

- `android-app/` — Native Android Application (Kotlin + Jetpack Compose + Material 3)
  - ဖုန်း (Bottom Navigation) နှင့် Tablet (Navigation Rail) နှစ်မျိုးလုံးတွင် အသုံးပြုနိုင်သည်
  - Demo/Local Mode ဖြင့် ချက်ချင်းစမ်းသပ်နိုင်ပြီး Cloud Database ချိတ်ဆက်ပါက Multi-device Sync အလိုအလျောက်လုပ်ဆောင်သည်
- `web-registration/` — သွေးလှူရှင်များ App ထည့်သွင်းရန်မလိုဘဲ Link မှတစ်ဆင့် စာရင်းပေးသွင်းနိုင်သည့် Web Form (GitHub Pages တွင် VPN မလိုဘဲ တိုက်ရိုက်တင်သုံးနိုင်သည်)
- `supabase/schema.sql` — Online Cloud Database (PostgreSQL tables, RLS policies, Realtime Sync, Triggers, Seed data)

## ပါဝင်သော လုပ်ဆောင်ချက်များ (All Implemented Features)

1. **သွေးလှူရှင်စာရင်းပေးသွင်းခြင်းစနစ်**: App မှတစ်ဆင့် Registration Link မျှဝေနိုင်ပြီး Web Form မှဖြည့်သွင်းသည့်အချက်အလက်များ Admin ထံ အလိုအလျောက်ရောက်ရှိခြင်း (ကိုယ်ရေးအချက်အလက် သဘောတူညီချက် Checkbox ပါဝင်သည်)။
2. **အတည်ပြုခြင်းစနစ် (Approval & Duplicate Check)**: အသစ်ဝင်လာသူများ (အဝါရောင်) ကို ဖုန်းနံပါတ်/အမည်+သွေးအုပ်စု ထပ်နေခြင်း ရှိ/မရှိ အလိုအလျောက်စစ်ဆေးပေးပြီး Approve၊ Edit၊ Reject ပြုလုပ်နိုင်ခြင်း။
3. **အရောင် ၆ မျိုး အခြေအနေစနစ် (6-Color Status System)**:
   - အဝါရောင် — အတည်ပြုရန် စောင့်ဆိုင်းနေသူ (`PENDING`)
   - အပြာရောင် — အတည်ပြုပြီးသော သွေးလှူရှင် (`APPROVED`)
   - ခရမ်းရောင် — သွေးလှူဒါန်းရန် ရွေးချယ်ထားသူ (`SELECTED`)
   - အစိမ်းရောင် — သွေးလှူဒါန်းပြီးသူ (`DONATED`)
   - အနီရောင် — လတ်တလော အဆင်မပြေသူ (`UNAVAILABLE`)
   - မီးခိုးရောင် — ယာယီရပ်နားထားသူ (`PAUSED`)
4. **ရှာဖွေရွေးချယ်ခြင်းစနစ်**: အမည်၊ ဖုန်း၊ သွေးအုပ်စု၊ မြို့နယ်၊ အခြေအနေ၊ နောက်ဆုံးလှူခဲ့သည့်ရက်စွဲအလိုက် စစ်ထုတ်နိုင်ပြီး တစ်ဦးချင်း/အများအပြား ရွေးချယ်ခြင်းနှင့် တိုက်ရိုက်ဖုန်းခေါ်ဆိုခြင်း။
5. **သွေးလှူဒါန်းမှုမှတ်တမ်းစနစ်**: ရက်စွဲ၊ ဆေးရုံ၊ နေရာ မှတ်တမ်းတင်နိုင်ပြီး အကြိမ်ရေနှင့် နောက်ဆုံးလှူခဲ့သည့်ရက်မှ ကြာမြင့်ချိန်ကို အလိုအလျောက်တွက်ချက်ပြသခြင်း။
6. **အရေးပေါ်သွေးလိုအပ်မှုစနစ်**: လိုအပ်သည့်သွေးအုပ်စု၊ ပမာဏ၊ ဆေးရုံ၊ အချိန် ထည့်သွင်း၍ သက်ဆိုင်ရာသွေးလှူရှင်များ ချက်ချင်းရှာဖွေတွဲဖက်ခြင်းနှင့် ပြီးစီးမှုမှတ်တမ်းတင်ခြင်း။
7. **Dashboard နှင့် စာရင်းအင်းဂရပ်များ**: စုစုပေါင်းအရေအတွက်၊ အတည်ပြုရန်ကျန်၊ သွေးအုပ်စုအလိုက် Bar Chart၊ လစဉ်/နှစ်စဉ် သွေးလှူဒါန်းမှုဂရပ်။
8. **Data Export & Backup**: Excel-compatible CSV (UTF-8 BOM — မြန်မာစာမှန်ကန်စွာပေါ်သည်)၊ PDF အစီရင်ခံစာ၊ သွေးအုပ်စုအလိုက် Export၊ နှစ်စဉ်အစီရင်ခံစာနှင့် JSON Backup။
9. **Admin Management & Audit Log**: Role ၃ မျိုး (`SUPER_ADMIN`, `ADMIN`, `STAFF`) ဖြင့် ခွင့်ပြုချက်ထိန်းချုပ်ခြင်းနှင့် ပြောင်းလဲမှုတိုင်းကို Audit Log မှတ်တမ်းတင်ခြင်း။
10. **Organization Branding**: အဖွဲ့အစည်းအမည်၊ Theme Color၊ Registration URL နှင့် Hotline ကို App အတွင်းမှ စိတ်ကြိုက်ပြင်ဆင်နိုင်ခြင်း။

## စတင်အသုံးပြုနည်း (Setup Guide)

### ၁။ Android App ဖွင့်၍ Build ပြုလုပ်ခြင်း
1. **Android Studio** တွင် `android-app/` ဖိုဒါကို Open Project လုပ်ပါ။
2. Gradle Sync ပြီးဆုံးပါက Android ဖုန်း/Emulator ပေါ်တွင် Run နှိပ်၍ ချက်ချင်းစမ်းသပ်နိုင်ပါသည်။
3. Demo Login အကောင့်များ (သို့မဟုတ် Login screen ရှိ Demo Role ခလုတ်များကို တစ်ချက်နှိပ်၍ ဝင်နိုင်သည်):
   - စီမံခန့်ခွဲသူချုပ်: `superadmin@blooddonor.mm` / `admin123`
   - တာဝန်ရှိသူ: `admin@blooddonor.mm` / `admin123`
   - ဝန်ထမ်း: `staff@blooddonor.mm` / `staff123`

### ၂။ Supabase Cloud Database ချိတ်ဆက်ခြင်း
1. Supabase Project အသစ်တစ်ခု ဖန်တီးပြီး SQL Editor တွင် `supabase/schema.sql` ကို Run ပါ။
2. `android-app/app/src/main/java/com/blooddonor/app/config/AppConfig.kt` တွင် `CLOUD_ENDPOINT_URL` နှင့် `CLOUD_PUBLIC_TOKEN` ကို ထည့်ပါ။
3. `web-registration/app.js` ရှိ `WEB_CONFIG` တွင်လည်း တူညီသော URL နှင့် public anon header ကို ထည့်ပါ။

### ၃။ Web Registration Form ကို GitHub Pages တွင် တင်ခြင်း
1. `web-registration/` ဖိုင် ၃ ခု (`index.html`, `styles.css`, `app.js`) ကို GitHub Repository တစ်ခုသို့ Upload တင်ပြီး GitHub Pages ဖွင့်ပါ။
2. ရရှိလာသော URL ကို Android App ၏ **စီမံရန် (Settings) > Web Registration Form URL** တွင် ထည့်သွင်းပြီး သွေးလှူရှင်များထံ မျှဝေအသုံးပြုနိုင်ပါပြီ။

---
> **ဆေးဘက်ဆိုင်ရာ အသိပေးချက် —** သွေးလှူဒါန်းရန် ဆေးဘက်ဆိုင်ရာ သင့်လျော်မှုကို သက်ဆိုင်ရာ ကျန်းမာရေးတာဝန်ရှိသူများ၏ စစ်ဆေးအတည်ပြုချက်ဖြင့်သာ သတ်မှတ်ရမည်ဖြစ်ပါသည်။
