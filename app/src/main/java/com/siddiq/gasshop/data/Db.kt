package com.siddiq.gasshop.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

/** Local SQLite storage. Works fully offline. */
class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "siddiq.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE entries (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "mobile TEXT NOT NULL," +
                "item_type TEXT NOT NULL," +
                "sub_type TEXT NOT NULL DEFAULT ''," +
                "other_name TEXT NOT NULL DEFAULT ''," +
                "in_at INTEGER NOT NULL," +
                "out_at INTEGER)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    private fun values(e: Entry) = ContentValues().apply {
        put("name", e.name)
        put("mobile", e.mobile)
        put("item_type", e.itemType.name)
        put("sub_type", e.subType)
        put("other_name", e.otherName)
        put("in_at", e.inAt)
        if (e.outAt == null) putNull("out_at") else put("out_at", e.outAt)
    }

    private fun read(c: Cursor) = Entry(
        id = c.getLong(0),
        name = c.getString(1),
        mobile = c.getString(2),
        itemType = ItemType.from(c.getString(3)),
        subType = c.getString(4),
        otherName = c.getString(5),
        inAt = c.getLong(6),
        outAt = if (c.isNull(7)) null else c.getLong(7),
    )

    /** Newest first. */
    fun all(): List<Entry> {
        val list = ArrayList<Entry>()
        readableDatabase.rawQuery(
            "SELECT id,name,mobile,item_type,sub_type,other_name,in_at,out_at FROM entries ORDER BY in_at DESC, id DESC",
            null
        ).use { c -> while (c.moveToNext()) list.add(read(c)) }
        return list
    }

    fun insert(e: Entry): Long = writableDatabase.insert("entries", null, values(e))

    fun update(e: Entry) {
        writableDatabase.update("entries", values(e), "id=?", arrayOf(e.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("entries", "id=?", arrayOf(id.toString()))
    }

    // ---- Backup / restore ----

    fun exportJson(): String {
        val arr = JSONArray()
        for (e in all()) {
            arr.put(
                JSONObject()
                    .put("name", e.name)
                    .put("mobile", e.mobile)
                    .put("itemType", e.itemType.name)
                    .put("subType", e.subType)
                    .put("otherName", e.otherName)
                    .put("inAt", e.inAt)
                    .put("outAt", e.outAt ?: JSONObject.NULL)
            )
        }
        return JSONObject()
            .put("app", "siddiq-gas-shop")
            .put("version", 1)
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
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            parsed.add(
                Entry(
                    name = o.getString("name"),
                    mobile = o.getString("mobile"),
                    itemType = ItemType.from(o.getString("itemType")),
                    subType = o.optString("subType", ""),
                    otherName = o.optString("otherName", ""),
                    inAt = o.getLong("inAt"),
                    outAt = if (o.isNull("outAt")) null else o.getLong("outAt"),
                )
            )
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("entries", null, null)
            // Oldest first so ids follow the order entries were made.
            for (e in parsed.sortedBy { it.inAt }) db.insert("entries", null, values(e))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return parsed.size
    }
}
