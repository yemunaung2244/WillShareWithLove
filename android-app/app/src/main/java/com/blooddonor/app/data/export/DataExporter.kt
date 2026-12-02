package com.blooddonor.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.model.AppBackupSnapshot
import com.blooddonor.app.data.model.DonationRecord
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.OrgBranding
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles exporting Donor lists & Donation reports to Excel-compatible CSV (UTF-8 BOM),
 * formatted multi-page PDF documents, and JSON Backup snapshots.
 */
object DataExporter {

    private val json = Json { prettyPrint = true }

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun timestampTag(): String =
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    /**
     * Export Donors as Excel-compatible CSV (UTF-8 with BOM so Myanmar Unicode displays cleanly in Excel).
     */
    fun exportDonorsToExcelCsv(
        context: Context,
        donors: List<Donor>,
        bloodGroupFilter: String? = null
    ): File {
        val suffix = bloodGroupFilter?.replace("+", "pos")?.replace("-", "neg") ?: "ALL"
        val file = File(exportDir(context), "BloodDonors_${suffix}_${timestampTag()}.csv")
        val sb = StringBuilder()
        // UTF-8 BOM for Microsoft Excel
        sb.append('\uFEFF')
        sb.appendLine("စဉ်,သွေးလှူရှင် ID,အမည်,အသက်,ကျား/မ,သွေးအုပ်စု,ဖုန်းနံပါတ်,မြို့နယ်,နေရပ်လိပ်စာ,အခြေအနေ,လှူဒါန်းအကြိမ်ရေ,နောက်ဆုံးလှူဒါန်းရက်စွဲ,မှတ်ချက်")
        donors.forEachIndexed { idx, d ->
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    escapeCsv(d.donorCode.ifBlank { "-" }),
                    escapeCsv(d.fullName),
                    d.age.toString(),
                    escapeCsv(d.gender),
                    escapeCsv(d.bloodGroup),
                    escapeCsv(d.phone),
                    escapeCsv(d.township),
                    escapeCsv(d.address),
                    escapeCsv(d.status.labelMm),
                    d.donationCount.toString(),
                    escapeCsv(d.lastDonationDate ?: "မလှူရသေး"),
                    escapeCsv(d.healthNotes)
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    /**
     * Export Monthly / Yearly Donation Report as Excel-compatible CSV.
     */
    fun exportDonationsToExcelCsv(
        context: Context,
        donations: List<DonationRecord>,
        periodLabel: String
    ): File {
        val file = File(exportDir(context), "DonationReport_${timestampTag()}.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("အစီရင်ခံစာကာလ,${escapeCsv(periodLabel)}")
        sb.appendLine("စဉ်,ရက်စွဲ,သွေးလှူရှင်အမည်,သွေးအုပ်စု,ဆေးရုံအမည်,နေရာ,ပမာဏ(လုံး),မှတ်တမ်းတင်သူ,မှတ်ချက်")
        donations.forEachIndexed { idx, r ->
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    escapeCsv(r.donationDate),
                    escapeCsv(r.donorName),
                    escapeCsv(r.bloodGroup),
                    escapeCsv(r.hospitalName),
                    escapeCsv(r.location),
                    r.units.toString(),
                    escapeCsv(r.recordedBy),
                    escapeCsv(r.notes)
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    /**
     * Export Donors List as a clean multi-page A4 PDF report.
     */
    fun exportDonorsToPdf(
        context: Context,
        branding: OrgBranding,
        donors: List<Donor>,
        titleSubtitle: String
    ): File {
        val file = File(exportDir(context), "BloodDonors_Report_${timestampTag()}.pdf")
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val titlePaint = Paint().apply {
            color = Color.parseColor("#C81E3A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#4B5563")
            textSize = 11f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#F3F4F6")
        }
        val headerTextPaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowTextPaint = Paint().apply {
            color = Color.parseColor("#1F2937")
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }
        val footerPaint = Paint().apply {
            color = Color.parseColor("#6B7280")
            textSize = 8f
            isAntiAlias = true
        }

        val rowsPerPage = 24
        val totalPages = ((donors.size + rowsPerPage - 1) / rowsPerPage).coerceAtLeast(1)
        val generatedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        for (pageIndex in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            // Header
            canvas.drawText(branding.orgName, 36f, 44f, titlePaint)
            canvas.drawText("$titleSubtitle  •  စုစုပေါင်း: ${donors.size} ဦး", 36f, 64f, subtitlePaint)
            canvas.drawText("ထုတ်ယူသည့်အချိန်: $generatedDate", 36f, 80f, subtitlePaint)

            // Table Header
            var y = 104f
            canvas.drawRect(32f, y - 14f, pageWidth - 32f, y + 8f, headerBgPaint)
            canvas.drawText("စဉ်", 38f, y, headerTextPaint)
            canvas.drawText("အမည်", 66f, y, headerTextPaint)
            canvas.drawText("သွေး", 185f, y, headerTextPaint)
            canvas.drawText("ဖုန်းနံပါတ်", 225f, y, headerTextPaint)
            canvas.drawText("မြို့နယ်", 320f, y, headerTextPaint)
            canvas.drawText("အခြေအနေ", 405f, y, headerTextPaint)
            canvas.drawText("အကြိမ်", 518f, y, headerTextPaint)

            y += 22f
            val start = pageIndex * rowsPerPage
            val end = minOf(start + rowsPerPage, donors.size)

            for (i in start until end) {
                val d = donors[i]
                canvas.drawText("${i + 1}", 38f, y, rowTextPaint)
                canvas.drawText(d.fullName.take(18), 66f, y, rowTextPaint)
                canvas.drawText(d.bloodGroup, 185f, y, headerTextPaint)
                canvas.drawText(d.phone.take(14), 225f, y, rowTextPaint)
                canvas.drawText(d.township.take(12), 320f, y, rowTextPaint)
                canvas.drawText(d.status.shortLabelMm.take(14), 405f, y, rowTextPaint)
                canvas.drawText("${d.donationCount}", 528f, y, rowTextPaint)
                canvas.drawLine(32f, y + 8f, pageWidth - 32f, y + 8f, linePaint)
                y += 26f
            }

            // Footer with Medical Disclaimer
            canvas.drawText(AppConfig.MEDICAL_DISCLAIMER_MM, 36f, pageHeight - 36f, footerPaint)
            canvas.drawText("စာမျက်နှာ ${pageIndex + 1} / $totalPages", pageWidth - 110f, pageHeight - 20f, footerPaint)

            document.finishPage(page)
        }

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    /**
     * Export full JSON Backup Snapshot.
     */
    fun exportBackupJson(context: Context, snapshot: AppBackupSnapshot): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "BloodDonor_Backup_${timestampTag()}.json")
        file.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
        return file
    }

    /**
     * Generates a self-contained single-file HTML Donor Registration Form right inside the Android App
     * so Admin can share it via Viber/Telegram without hosting any external website.
     */
    fun exportStandaloneRegistrationHtml(context: Context, branding: OrgBranding): File {
        val file = File(exportDir(context), "BloodDonor_RegisterForm.html")
        val safeOrg = branding.orgName.replace("\"", "&quot;")
        val cloudUrl = AppConfig.CLOUD_ENDPOINT_URL.trimEnd('/')
        val cloudKey = AppConfig.CLOUD_PUBLIC_TOKEN
        val html = """
<!DOCTYPE html>
<html lang="my">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>$safeOrg — သွေးလှူရှင်စာရင်းပေးသွင်းရန်</title>
<style>
body{margin:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;background:#f7f8fa;color:#111827;padding:16px}
.wrap{max-width:520px;margin:0 auto}
.hero{background:#c81e3a;color:#fff;padding:20px;border-radius:18px;text-align:center;margin-bottom:14px}
.card{background:#fff;border:1px solid #e5e7eb;border-radius:16px;padding:18px}
label{display:block;font-size:13px;font-weight:600;margin:10px 0 4px}
input,select,textarea{width:100%;box-sizing:border-box;padding:10px;border:1.5px solid #d1d5db;border-radius:10px;font-size:14px}
.btn{width:100%;margin-top:14px;padding:13px;border:none;border-radius:12px;background:#c81e3a;color:#fff;font-weight:700;font-size:15px}
.note{margin-top:10px;background:#fff7ed;border:1px solid #fed7aa;color:#9a3412;padding:10px;border-radius:10px;font-size:12px}
</style>
</head>
<body>
<div class="wrap">
  <div class="hero"><h2 style="margin:0">$safeOrg</h2><p style="margin:6px 0 0;font-size:13px">သွေးလှူရှင် စာရင်းပေးသွင်းရန် (App ထည့်ရန်မလိုပါ)</p></div>
  <div class="card" id="formCard">
    <form id="f">
      <label>အမည်အပြည့်အစုံ *</label><input id="name" required>
      <label>အသက် (၁၈-၆၅) *</label><input id="age" type="number" min="18" max="65" required>
      <label>ကျား/မ *</label><select id="gender"><option>ကျား</option><option>မ</option><option>အခြား</option></select>
      <label>သွေးအုပ်စု *</label><select id="bg"><option>O+</option><option>O-</option><option>A+</option><option>A-</option><option>B+</option><option>B-</option><option>AB+</option><option>AB-</option></select>
      <label>ဖုန်းနံပါတ် *</label><input id="phone" type="tel" required>
      <label>မြို့နယ် *</label><input id="township" required>
      <label>နေရပ်လိပ်စာ *</label><textarea id="address" rows="2" required></textarea>
      <label>နောက်ဆုံးသွေးလှူရက်စွဲ</label><input id="lastDate" type="date">
      <label>လှူဒါန်းခဲ့သည့်အကြိမ်ရေ</label><input id="count" type="number" min="0" value="0">
      <label style="display:flex;gap:8px;align-items:flex-start;margin-top:12px"><input id="consent" type="checkbox" style="width:auto" required><span>ကိုယ်ရေးအချက်အလက်များကို သွေးလှူဒါန်းရေးအတွက် Admin များအသုံးပြုခွင့် သဘောတူပါသည်။</span></label>
      <div class="note">${AppConfig.MEDICAL_DISCLAIMER_MM}</div>
      <button class="btn" type="submit" id="btn">စာရင်းပေးသွင်းမည်</button>
    </form>
  </div>
  <div class="card" id="ok" style="display:none;text-align:center"><h3>စာရင်းပေးသွင်းမှု အောင်မြင်ပါသည်</h3><p>Admin ထံသို့ အလိုအလျောက် ပေးပို့ပြီးပါပြီ။</p></div>
</div>
<script>
document.getElementById('f').addEventListener('submit', async function(e){
  e.preventDefault();
  const btn = document.getElementById('btn'); btn.disabled = true; btn.textContent = 'ပေးပို့နေပါသည်...';
  try {
    const res = await fetch('$cloudUrl/rest/v1/donors', {
      method: 'POST',
      headers: { 'apikey': '$cloudKey', 'Content-Type': 'application/json', 'Prefer': 'return=minimal' },
      body: JSON.stringify({
        full_name: document.getElementById('name').value.trim(),
        age: parseInt(document.getElementById('age').value, 10),
        gender: document.getElementById('gender').value,
        blood_group: document.getElementById('bg').value,
        phone: document.getElementById('phone').value.trim(),
        township: document.getElementById('township').value.trim(),
        address: document.getElementById('address').value.trim(),
        last_donation_date: document.getElementById('lastDate').value || null,
        donation_count: parseInt(document.getElementById('count').value, 10) || 0,
        consent_accepted: true, status: 'PENDING', registered_via: 'WEB_LINK'
      })
    });
    if (!res.ok) throw new Error('HTTP ' + res.status);
    document.getElementById('formCard').style.display = 'none';
    document.getElementById('ok').style.display = 'block';
  } catch(err) {
    alert('ပေးပို့ရာတွင် အမှားဖြစ်ပွားပါသည်: ' + err.message);
    btn.disabled = false; btn.textContent = 'စာရင်းပေးသွင်းမည်';
  }
});
</script>
</body>
</html>
        """.trimIndent()
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    /**
     * Share any exported file via Android Share Sheet.
     */
    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
