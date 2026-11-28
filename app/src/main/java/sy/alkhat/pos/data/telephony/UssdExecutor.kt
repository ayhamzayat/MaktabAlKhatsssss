package sy.alkhat.pos.data.telephony

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.annotation.RequiresPermission
import kotlinx.coroutines.suspendCancellableCoroutine
import sy.alkhat.pos.domain.UssdMode
import kotlin.coroutines.resume

sealed class UssdOutcome {
    data class DirectReply(val text: String) : UssdOutcome()
    data class DirectFailed(val reason: String) : UssdOutcome()
    data object MenuOpened : UssdOutcome()
    data class Error(val message: String) : UssdOutcome()
}

class UssdExecutor(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())

    @RequiresPermission(Manifest.permission.CALL_PHONE)
    suspend fun execute(code: String, mode: UssdMode, subscriptionId: Int): UssdOutcome {
        if (code.isBlank()) return UssdOutcome.Error("الكود فارغ")
        return when (mode) {
            UssdMode.DIRECT -> sendDirect(code, subscriptionId)
            UssdMode.MENU -> openMenu(code, subscriptionId)
        }
    }

    @RequiresPermission(Manifest.permission.CALL_PHONE)
    private suspend fun sendDirect(code: String, subscriptionId: Int): UssdOutcome {
        val base = context.getSystemService(TelephonyManager::class.java)
            ?: return UssdOutcome.Error("الهاتف لا يدعم خدمة الاتصال")
        val tm = try {
            base.createForSubscriptionId(subscriptionId)
        } catch (e: Exception) {
            return UssdOutcome.Error("تعذر اختيار الشريحة: ${e.message}")
        }
        return suspendCancellableCoroutine { cont ->
            val callback = object : TelephonyManager.UssdResponseCallback() {
                override fun onReceiveUssdResponse(
                    telephonyManager: TelephonyManager,
                    request: String,
                    response: CharSequence,
                ) {
                    if (cont.isActive) cont.resume(UssdOutcome.DirectReply(response.toString()))
                }

                override fun onReceiveUssdResponseFailed(
                    telephonyManager: TelephonyManager,
                    request: String,
                    failureCode: Int,
                ) {
                    val reason = when (failureCode) {
                        TelephonyManager.USSD_RETURN_FAILURE -> "الشبكة رفضت الكود أو انتهت المهلة"
                        TelephonyManager.USSD_ERROR_SERVICE_UNAVAIL -> "خدمة USSD غير متاحة على هذه الشريحة"
                        else -> "فشل USSD برقم $failureCode"
                    }
                    if (cont.isActive) cont.resume(UssdOutcome.DirectFailed(reason))
                }
            }
            try {
                tm.sendUssdRequest(code, callback, handler)
            } catch (se: SecurityException) {
                if (cont.isActive) cont.resume(UssdOutcome.Error("لا توجد صلاحية اتصال"))
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(UssdOutcome.Error(e.message ?: "خطأ غير معروف"))
            }
        }
    }

    @RequiresPermission(Manifest.permission.CALL_PHONE)
    private fun openMenu(code: String, subscriptionId: Int): UssdOutcome {
        val encoded = encodeUssd(code)
        val intent = Intent(Intent.ACTION_CALL, encoded).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("com.android.phone.force.slot", true)
            putExtra("com.android.phone.extra.slot", slotHint(subscriptionId))
            putExtra("android.telecom.extra.PHONE_ACCOUNT_HANDLE", subscriptionId)
            putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, subscriptionId)
            putExtra("subscription", subscriptionId)
            putExtra("android.telecom.extra.START_CALL_WITH_SPEAKERPHONE", false)
        }
        return try {
            placeCallOnSim(intent, subscriptionId)
            UssdOutcome.MenuOpened
        } catch (e: Exception) {
            UssdOutcome.Error("تعذر فتح قائمة الكود: ${e.message}")
        }
    }

    @RequiresPermission(Manifest.permission.CALL_PHONE)
    private fun placeCallOnSim(intent: Intent, subscriptionId: Int) {
        val telecom = context.getSystemService(TelecomManager::class.java)
        val handle = telecom?.callCapablePhoneAccounts?.firstOrNull { account ->
            account.id.contains(subscriptionId.toString()) ||
                account.id == subscriptionId.toString()
        }
        if (telecom != null && handle != null) {
            intent.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
            telecom.placeCall(intent.data, intent.extras)
        } else {
            context.startActivity(intent)
        }
    }

    private fun slotHint(subscriptionId: Int): Int {
        val sm = context.getSystemService(android.telephony.SubscriptionManager::class.java)
        val info = sm.activeSubscriptionInfoList?.firstOrNull { it.subscriptionId == subscriptionId }
        return info?.simSlotIndex ?: 0
    }

    companion object {
        fun encodeUssd(code: String): Uri {
            val trimmed = code.trim()
            val encoded = trimmed.replace("#", Uri.encode("#"))
            return Uri.parse("tel:$encoded")
        }
    }
}
