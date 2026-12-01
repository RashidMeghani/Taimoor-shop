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

/** One kind of item brought for repair, with a quantity (e.g. 10 gas cutters). */
data class Item(
    val itemType: ItemType,
    /** Gas for regulators, Straight/Profile for cutting machines, empty otherwise. */
    val subType: String = "",
    /** Item name when itemType is OTHER. */
    val otherName: String = "",
    /** How many of this item came in. */
    val qty: Int = 1,
    /** How many of them have gone out so far. */
    val outQty: Int = 0,
    /** Time of the latest out for this item (epoch millis). */
    val outAt: Long? = null,
) {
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
) {
    val totalQty: Int get() = items.sumOf { it.qty }
    val outQty: Int get() = items.sumOf { it.outQty }

    val status: Status
        get() = when {
            items.isNotEmpty() && outQty >= totalQty -> Status.OUT
            outQty > 0 -> Status.PARTIAL
            else -> Status.IN_SHOP
        }
}
