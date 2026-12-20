package com.siddiq.gasshop.data

import android.content.Context
import com.siddiq.gasshop.ui.formatDateTime
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Copies all entries to the user's own Google Sheet through a small Google Apps Script web app
 * (no API key, no Google Cloud project). The script keeps two tabs:
 *  - "Entries": one readable row per item,
 *  - "Backup": the full backup text, used to restore on a new phone.
 */
object SheetSync {
    /** Script template. SHEET_ID is filled in by [script] so it also works as a stand-alone script. */
    private val SCRIPT_TEMPLATE = """var SHEET_ID = '';

function openSheet() {
  return SHEET_ID ? SpreadsheetApp.openById(SHEET_ID) : SpreadsheetApp.getActiveSpreadsheet();
}

function doPost(e) {
  var d = JSON.parse(e.postData.contents);
  var ss = openSheet();
  var sh = ss.getSheetByName('Entries') || ss.insertSheet('Entries');
  sh.clear();
  if (d.rows && d.rows.length) {
    sh.getRange(1, 1, d.rows.length, d.rows[0].length).setValues(d.rows);
    sh.getRange(1, 1, 1, d.rows[0].length).setFontWeight('bold');
    sh.setFrozenRows(1);
  }
  var b = ss.getSheetByName('Backup') || ss.insertSheet('Backup');
  b.clear();
  var text = d.backup, size = 40000, parts = [];
  for (var i = 0; i < text.length; i += size) parts.push([text.substring(i, i + size)]);
  var r = b.getRange(1, 1, parts.length, 1);
  r.setNumberFormat('@');
  r.setValues(parts);
  return ContentService.createTextOutput('ok');
}

function doGet(e) {
  var b = openSheet().getSheetByName('Backup');
  if (!b || b.getLastRow() < 1) return ContentService.createTextOutput('');
  var vals = b.getRange(1, 1, b.getLastRow(), 1).getValues();
  return ContentService.createTextOutput(vals.map(function (r) { return r[0]; }).join(''));
}
"""

    /** The script to paste into Apps Script. [sheetLink] is the link (or id) of the user's Google Sheet; may be blank. */
    fun script(sheetLink: String): String {
        val id = Regex("/d/([a-zA-Z0-9_-]+)").find(sheetLink)?.groupValues?.get(1)
            ?: sheetLink.trim().takeIf { Regex("^[a-zA-Z0-9_-]{20,}$").matches(it) }
            ?: ""
        return SCRIPT_TEMPLATE.replace("var SHEET_ID = '';", "var SHEET_ID = '$id';")
    }

    private fun http(method: String, url: String, body: String?): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        conn.instanceFollowRedirects = true
        if (body != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        if (code !in 200..299) throw IOException("Google returned error $code")
        // A web page instead of our reply means the script is not deployed for "Anyone".
        if (text.trimStart().startsWith("<")) {
            throw IllegalStateException("The link does not work. Deploy the script as a Web app with access set to \"Anyone\".")
        }
        return text
    }

    /** Throws if the link is not a working deployed script. */
    fun check(url: String) {
        http("GET", url, null)
    }

    fun download(url: String): String = http("GET", url, null)

    private fun rows(entries: List<Entry>): JSONArray {
        val all = JSONArray()
        all.put(
            JSONArray(
                listOf(
                    "Entry ID", "Customer", "Mobile", "In date & time", "Bill no", "Rack no", "Bill photo", "Item", "Qty", "Qty out", "Out details",
                    "Status", "Estimated bill", "Advance paid", "Total paid", "Balance due", "Details"
                )
            )
        )
        for (e in entries) {
            val status = when (e.status) {
                Status.IN_SHOP -> "IN SHOP"
                Status.PARTIAL -> "PARTIAL OUT"
                Status.OUT -> "COMPLETED"
            }
            e.items.forEachIndexed { i, item ->
                val first = i == 0
                all.put(
                    JSONArray().apply {
                        put(e.id); put(e.name); put(e.mobile); put(formatDateTime(e.inAt))
                        put(e.billNo); put(e.rackNo); put(if (e.billImage.isNotBlank()) "Yes" else "No")
                        put(item.title); put(item.qty); put(item.outQty)
                        put(item.outs.joinToString("; ") { "${it.qty} on ${formatDateTime(it.at)}" })
                        put(status)
                        // Money only on the first row of an entry so column totals are not counted twice.
                        put(if (first) e.estimate else "")
                        put(if (first) e.advance else "")
                        put(if (first) e.paid else "")
                        put(if (first) e.due else "")
                        put(if (first) e.details else "")
                    }
                )
            }
        }
        return all
    }

    /** Uploads everything. Returns false (and uploads nothing) when there are no entries yet. */
    fun upload(ctx: Context, url: String, db: Db): Boolean {
        val entries = db.all()
        // Never replace a Sheet backup with an empty database (e.g. a new phone before restoring).
        if (entries.isEmpty()) return false
        val payload = JSONObject().put("backup", db.exportJson()).put("rows", rows(entries)).toString()
        val reply = http("POST", url, payload)
        if (!reply.trim().startsWith("ok")) throw IOException("Unexpected reply from the script")
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
            .putLong("sheet_last", System.currentTimeMillis()).remove("sheet_error").apply()
        return true
    }
}
