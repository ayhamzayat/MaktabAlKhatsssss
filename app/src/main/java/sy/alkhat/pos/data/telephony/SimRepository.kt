package sy.alkhat.pos.data.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import sy.alkhat.pos.domain.Operator

class SimRepository(private val context: Context) {
    fun hasPhonePermission(): Boolean {
        val call = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
        val state = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
        return call == PackageManager.PERMISSION_GRANTED && state == PackageManager.PERMISSION_GRANTED
    }

    fun listSims(): List<SimSlot> {
        if (!hasPhonePermission()) return emptyList()
        val sm = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
        val list = sm.activeSubscriptionInfoList ?: return emptyList()
        return list.map { info ->
            val carrier = (info.carrierName?.toString() ?: "").trim()
            val display = (info.displayName?.toString() ?: "شريحة ${info.simSlotIndex + 1}").trim()
            SimSlot(
                subscriptionId = info.subscriptionId,
                slotIndex = info.simSlotIndex,
                displayName = display.ifBlank { "شريحة ${info.simSlotIndex + 1}" },
                carrierName = carrier,
                number = info.number?.filter { it.isDigit() }.orEmpty(),
                guessedOperator = guess(carrier, info.mccString, info.mncString),
            )
        }.sortedBy { it.slotIndex }
    }

    fun pickSubscription(operator: Operator, syriatelSubId: Int, mtnSubId: Int): SimSlot? {
        val sims = listSims()
        val preferredId = if (operator == Operator.SYRIATEL) syriatelSubId else mtnSubId
        sims.firstOrNull { it.subscriptionId == preferredId }?.let { return it }
        // لا نختار شريحة عشوائية: إرسال كود شركة من شريحة شركة أخرى خطأ مكلف.
        return sims.firstOrNull { it.guessedOperator == operator.name }
    }

    private fun guess(carrier: String, mcc: String?, mnc: String?): String? {
        val c = carrier.lowercase()
        if (c.contains("syriatel") || c.contains("سيرياتيل") || c.contains("syria tel")) {
            return Operator.SYRIATEL.name
        }
        if (c.contains("mtn")) return Operator.MTN.name
        if (mcc == "417" && mnc == "01") return Operator.SYRIATEL.name
        if (mcc == "417" && (mnc == "02" || mnc == "03")) return Operator.MTN.name
        return null
    }
}
