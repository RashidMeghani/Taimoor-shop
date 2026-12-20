package com.siddiq.gasshop.data

enum class ItemType(val label: String) {
    GAS_CUTTER("Gas Cutter"),
    GAS_REGULATOR("Gas Regulator"),
    WELDING_TORCH("Welding Torch"),
    CUTTING_MACHINE("Cutting Machine"),
    OTHER("Other Item");

    companion object {
        fun from(name: String): ItemType = values().firstOrNull { it.name == name } ?: OTHER
    }
}

val REGULATOR_GASES = listOf("Oxygen", "CO2", "Nitrogen", "Acetylene", "LPG")
val MACHINE_KINDS = listOf("Straight", "Profile")

/** A payment received from the customer (amount in rupees). */
data class Payment(val amount: Long, val at: Long)

fun encodePayments(list: List<Payment>): String = list.joinToString(";") { "${it.amount}:${it.at}" }

fun decodePayments(text: String?): List<Payment> =
    if (text.isNullOrEmpty()) emptyList()
    else text.split(";").mapNotNull { p ->
        val parts = p.split(":")
        val a = parts.getOrNull(0)?.toLongOrNull()
        val t = parts.getOrNull(1)?.toLongOrNull()
        if (a != null && t != null) Payment(a, t) else null
    }

/** A batch of an item going out. */
data class OutRecord(val qty: Int, val at: Long)

fun encodeOuts(list: List<OutRecord>): String = list.joinToString(";") { "${it.qty}:${it.at}" }

fun decodeOuts(text: String?): List<OutRecord> =
    if (text.isNullOrEmpty()) emptyList()
    else text.split(";").mapNotNull { p ->
        val parts = p.split(":")
        val q = parts.getOrNull(0)?.toIntOrNull()
        val t = parts.getOrNull(1)?.toLongOrNull()
        if (q != null && t != null) OutRecord(q, t) else null
    }

/** One kind of item brought for repair, with a quantity (e.g. 10 gas cutters). */
data class Item(
    val itemType: ItemType,
    /** Gas for regulators, Straight/Profile for cutting machines, empty otherwise. */
    val subType: String = "",
    /** Item name when itemType is OTHER. */
    val otherName: String = "",
    /** How many of this item came in. */
    val qty: Int = 1,
    /** Every batch that went out, oldest first (quantity and date/time of each). */
    val outs: List<OutRecord> = emptyList(),
) {
    val outQty: Int get() = outs.sumOf { it.qty }
    /** Time of the latest out. */
    val outAt: Long? get() = outs.lastOrNull()?.at
    val isOut: Boolean get() = outQty >= qty
    val remaining: Int get() = qty - outQty

    val title: String
        get() = when (itemType) {
            ItemType.GAS_REGULATOR -> "Gas Regulator - $subType"
            ItemType.CUTTING_MACHINE -> "Cutting Machine - $subType"
            ItemType.OTHER -> otherName
            else -> itemType.label
        }

    /** Title with quantity, e.g. "Gas Cutter x 10 (out 4)". */
    val label: String
        get() = "$title x $qty" + (if (outQty in 1 until qty) " (out $outQty)" else "")
}

enum class Status { IN_SHOP, PARTIAL, OUT }

/** One customer visit with one or more items. */
data class Entry(
    val id: Long = 0,
    val name: String,
    val mobile: String,
    /** Time the items came in (epoch millis). */
    val inAt: Long,
    val items: List<Item>,
    /** Estimated bill given when the items came in (rupees). */
    val estimate: Long = 0,
    /** Payments received (paid bill), each with its date and time. */
    val payments: List<Payment> = emptyList(),
    /** Advance paid when the items came in (rupees). */
    val advance: Long = 0,
    /** Number written on the manual bill. */
    val billNo: String = "",
    /** Rack where the items are kept. */
    val rackNo: String = "",
    /** File name of the photo of the manual bill (see BillImages), blank if none. */
    val billImage: String = "",
    /** Extra comments or details about the job. */
    val details: String = "",
) {
    val paid: Long get() = advance + payments.sumOf { it.amount }
    val due: Long get() = estimate - paid
    val totalQty: Int get() = items.sumOf { it.qty }
    val outQty: Int get() = items.sumOf { it.outQty }

    val status: Status
        get() = when {
            items.isNotEmpty() && outQty >= totalQty -> Status.OUT
            outQty > 0 -> Status.PARTIAL
            else -> Status.IN_SHOP
        }
}
