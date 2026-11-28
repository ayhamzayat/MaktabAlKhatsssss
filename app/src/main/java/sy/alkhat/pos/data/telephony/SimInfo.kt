package sy.alkhat.pos.data.telephony

data class SimSlot(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val number: String,
    val guessedOperator: String?,
)
