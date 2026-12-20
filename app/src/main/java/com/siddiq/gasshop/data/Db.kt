package com.siddiq.gasshop.data

import android.app.backup.BackupManager
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

/** Local SQLite storage. Works fully offline. */
class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "siddiq.db", null, 7) {

    private val appContext = context.applicationContext

    /** Tells Android the data changed so its Google-account backup picks it up. */
    private fun changed() {
        try { BackupManager.dataChanged(appContext.packageName) } catch (_: Exception) {}
        AutoBackup.onChanged(appContext, this)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE entries (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "mobile TEXT NOT NULL," +
                "in_at INTEGER NOT NULL," +
                "estimate INTEGER NOT NULL DEFAULT 0," +
                "payments TEXT NOT NULL DEFAULT ''," +
                "advance INTEGER NOT NULL DEFAULT 0," +
                "bill_no TEXT NOT NULL DEFAULT ''," +
                "rack_no TEXT NOT NULL DEFAULT ''," +
                "bill_image TEXT NOT NULL DEFAULT ''," +
                "details TEXT NOT NULL DEFAULT '')"
        )
        db.execSQL(
            "CREATE TABLE items (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "entry_id INTEGER NOT NULL," +
                "item_type TEXT NOT NULL," +
                "sub_type TEXT NOT NULL DEFAULT ''," +
                "other_name TEXT NOT NULL DEFAULT ''," +
                "qty INTEGER NOT NULL DEFAULT 1," +
                "outs TEXT NOT NULL DEFAULT ''," +
                "out_qty INTEGER NOT NULL DEFAULT 0," +
                "out_at INTEGER)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE items ADD COLUMN qty INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE items ADD COLUMN out_qty INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE items SET out_qty = 1 WHERE out_at IS NOT NULL")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE items ADD COLUMN outs TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE items SET outs = out_qty || ':' || out_at WHERE out_qty > 0 AND out_at IS NOT NULL")
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE entries ADD COLUMN estimate INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE entries ADD COLUMN payments TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE entries ADD COLUMN advance INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE entries ADD COLUMN bill_no TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE entries ADD COLUMN rack_no TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE entries ADD COLUMN bill_image TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE entries ADD COLUMN details TEXT NOT NULL DEFAULT ''")
        }
    }

    /** Newest first. */
    fun all(): List<Entry> {
        val db = readableDatabase
        val itemsByEntry = HashMap<Long, MutableList<Item>>()
        db.rawQuery(
            "SELECT entry_id,item_type,sub_type,other_name,out_at,qty,out_qty,outs FROM items ORDER BY id", null
        ).use { c ->
            while (c.moveToNext()) {
                itemsByEntry.getOrPut(c.getLong(0)) { ArrayList() }.add(
                    Item(
                        itemType = ItemType.from(c.getString(1)),
                        subType = c.getString(2),
                        otherName = c.getString(3),
                        qty = c.getInt(5),
                        outs = decodeOuts(c.getString(7)),
                    )
                )
            }
        }
        val list = ArrayList<Entry>()
        db.rawQuery("SELECT id,name,mobile,in_at,estimate,payments,advance,bill_no,rack_no,bill_image,details FROM entries ORDER BY in_at DESC, id DESC", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                list.add(
                    Entry(
                        id, c.getString(1), c.getString(2), c.getLong(3), itemsByEntry[id] ?: emptyList(),
                        c.getLong(4), decodePayments(c.getString(5)), c.getLong(6),
                        c.getString(7), c.getString(8), c.getString(9), c.getString(10)
                    )
                )
            }
        }
        return list
    }

    private fun insertEntry(db: SQLiteDatabase, e: Entry) {
        val id = db.insert(
            "entries", null,
            ContentValues().apply {
                put("name", e.name); put("mobile", e.mobile); put("in_at", e.inAt); put("estimate", e.estimate); put("payments", encodePayments(e.payments)); put("advance", e.advance); put("bill_no", e.billNo); put("rack_no", e.rackNo); put("bill_image", e.billImage); put("details", e.details)
            }
        )
        for (it in e.items) {
            db.insert(
                "items", null,
                ContentValues().apply {
                    put("entry_id", id)
                    put("item_type", it.itemType.name)
                    put("sub_type", it.subType)
                    put("other_name", it.otherName)
                    put("qty", it.qty)
                    put("out_qty", it.outQty)
                    put("outs", encodeOuts(it.outs))
                    val lastOut = it.outAt
                    if (lastOut == null) putNull("out_at") else put("out_at", lastOut)
                }
            )
        }
    }

    fun insert(e: Entry) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            insertEntry(db, e)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            changed()
        }
    }

    /** Replaces the entry (same id) together with its items. */
    fun update(e: Entry) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update(
                "entries",
                ContentValues().apply { put("name", e.name); put("mobile", e.mobile); put("in_at", e.inAt); put("estimate", e.estimate); put("payments", encodePayments(e.payments)); put("advance", e.advance); put("bill_no", e.billNo); put("rack_no", e.rackNo); put("bill_image", e.billImage); put("details", e.details) },
                "id=?", arrayOf(e.id.toString())
            )
            db.delete("items", "entry_id=?", arrayOf(e.id.toString()))
            for (it in e.items) {
                db.insert(
                    "items", null,
                    ContentValues().apply {
                        put("entry_id", e.id)
                        put("item_type", it.itemType.name)
                        put("sub_type", it.subType)
                        put("other_name", it.otherName)
                    put("qty", it.qty)
                    put("out_qty", it.outQty)
                    put("outs", encodeOuts(it.outs))
                    val lastOut = it.outAt
                    if (lastOut == null) putNull("out_at") else put("out_at", lastOut)
                    }
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            changed()
        }
    }

    fun delete(id: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("items", "entry_id=?", arrayOf(id.toString()))
            db.delete("entries", "id=?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            changed()
        }
    }

    // ---- Backup / restore ----

    private fun parseOutsJson(o: JSONObject): List<OutRecord> {
        val arr = o.optJSONArray("outs")
        if (arr != null) {
            return (0 until arr.length()).map { i ->
                val r = arr.getJSONObject(i)
                OutRecord(r.getInt("qty"), r.getLong("at"))
            }
        }
        // Older backup files had a single outQty/outAt pair.
        val oq = o.optInt("outQty", if (o.isNull("outAt")) 0 else o.optInt("qty", 1))
        return if (oq > 0 && !o.isNull("outAt")) listOf(OutRecord(oq, o.getLong("outAt"))) else emptyList()
    }

    /** [images] adds the bill photos (as text) so a restore on a new phone brings them back. */
    fun exportJson(images: Boolean = false): String {
        val arr = JSONArray()
        for (e in all()) {
            val items = JSONArray()
            for (it in e.items) {
                items.put(
                    JSONObject()
                        .put("itemType", it.itemType.name)
                        .put("subType", it.subType)
                        .put("otherName", it.otherName)
                        .put("qty", it.qty)
                        .put(
                            "outs",
                            JSONArray().apply { it.outs.forEach { o -> put(JSONObject().put("qty", o.qty).put("at", o.at)) } }
                        )
                )
            }
            arr.put(
                JSONObject()
                    .put("name", e.name)
                    .put("mobile", e.mobile)
                    .put("inAt", e.inAt)
                    .put("estimate", e.estimate)
                    .put("advance", e.advance)
                    .put("payments", JSONArray().apply { e.payments.forEach { p -> put(JSONObject().put("amount", p.amount).put("at", p.at)) } })
                    .put("items", items)
                    .put("billNo", e.billNo)
                    .put("rackNo", e.rackNo)
                    .put("details", e.details)
                    .apply {
                        if (images && e.billImage.isNotBlank()) {
                            BillImages.toBase64(appContext, e.billImage)?.let { put("billImageData", it) }
                        }
                    }
            )
        }
        return JSONObject()
            .put("app", "siddiq-gas-shop")
            .put("version", 8)
            .put("exportedAt", System.currentTimeMillis())
            .put("entries", arr)
            .toString(2)
    }

    /** Replaces all current data with the backup. Returns the number of entries restored. */
    fun importJson(text: String): Int {
        val root = JSONObject(text)
        require(root.optString("app") == "siddiq-gas-shop") { "This is not a Siddiq Gas backup file" }
        val arr = root.getJSONArray("entries")
        val parsed = ArrayList<Entry>()
        val imgs = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val itemsJson = o.getJSONArray("items")
            val items = ArrayList<Item>()
            for (j in 0 until itemsJson.length()) {
                val it = itemsJson.getJSONObject(j)
                items.add(
                    Item(
                        itemType = ItemType.from(it.getString("itemType")),
                        subType = it.optString("subType", ""),
                        otherName = it.optString("otherName", ""),
                        qty = it.optInt("qty", 1),
                        outs = parseOutsJson(it),
                    )
                )
            }
            val pays = ArrayList<Payment>()
            val pj = o.optJSONArray("payments")
            if (pj != null) for (k in 0 until pj.length()) {
                val p = pj.getJSONObject(k)
                pays.add(Payment(p.getLong("amount"), p.getLong("at")))
            }
            imgs.add(o.optString("billImageData", ""))
            parsed.add(
                Entry(
                    0, o.getString("name"), o.getString("mobile"), o.getLong("inAt"), items,
                    o.optLong("estimate", 0L), pays, o.optLong("advance", 0L),
                    o.optString("billNo", ""), o.optString("rackNo", ""), "", o.optString("details", "")
                )
            )
        }
        // Parsing succeeded: now replace the bill photos too.
        BillImages.clearAll(appContext)
        val restored = parsed.mapIndexed { i, e ->
            if (imgs[i].isNotEmpty()) e.copy(billImage = BillImages.fromBase64(appContext, imgs[i]) ?: "") else e
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("items", null, null)
            db.delete("entries", null, null)
            // Oldest first so ids follow the order entries were made.
            for (e in restored.sortedBy { it.inAt }) insertEntry(db, e)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            changed()
        }
        return parsed.size
    }
}
