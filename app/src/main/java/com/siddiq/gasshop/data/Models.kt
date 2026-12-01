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

/** One item brought for repair. */
data class Item(
    val itemType: ItemType,
    /** Gas for regulators, Straight/Profile for cutting machines, empty otherwise. */
    val subType: String = "",
    /** Item name when itemType is OTHER. */
    val otherName: String = "",
    /** Time this item went out (epoch millis); null while it is still in the shop. */
    val outAt: Long? = null,
) {
    val isOut: Boolean get() = outAt != null

    val title: String
        get() = when (itemType) {
            ItemType.GAS_REGULATOR -> "Gas Regulator - $subType"
            ItemType.CUTTING_MACHINE -> "Cutting Machine - $subType"
            ItemType.OTHER -> otherName
            else -> itemType.label
        }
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
    val outCount: Int get() = items.count { it.isOut }

    val status: Status
        get() = when {
            items.isNotEmpty() && outCount == items.size -> Status.OUT
            outCount > 0 -> Status.PARTIAL
            else -> Status.IN_SHOP
        }
}
