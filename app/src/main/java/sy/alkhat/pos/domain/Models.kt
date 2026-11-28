package sy.alkhat.pos.domain

enum class Operator(val arabicName: String) {
    SYRIATEL("سيرياتيل"),
    MTN("MTN"),
}

enum class ServiceType(val arabicName: String) {
    UNITS("وحدات"),
    CASH("كاش"),
    BILL("فاتورة"),
}

enum class OperationStatus(val arabicName: String) {
    SUCCESS("ناجحة"),
    FAILED("فاشلة"),
    UNKNOWN("غير معروفة"),
    DEMO("تجريبية"),
}

enum class UssdMode {
    DIRECT,
    MENU,
}

enum class CommissionState(val arabicName: String) {
    NONE("لا عمولة"),
    DUE("مستحقة"),
    SENT_WAITING("أُرسلت وبانتظار التأكيد"),
}

data class UssdCode(
    val id: String,
    val label: String,
    val operator: Operator,
    val service: ServiceType,
    val template: String,
    val mode: UssdMode,
    val isPrimary: Boolean,
    val enabled: Boolean,
)

data class PhoneCheck(
    val normalized: String,
    val operator: Operator?,
    val error: String?,
)

object PhoneValidator {
    fun check(raw: String): PhoneCheck {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != 10) {
            return PhoneCheck(digits, null, "الرقم يجب أن يكون 10 خانات ويبدأ بـ 09")
        }
        if (!digits.startsWith("09")) {
            return PhoneCheck(digits, null, "الرقم يجب أن يبدأ بـ 09")
        }
        val prefix = digits.substring(0, 3)
        val operator = when (prefix) {
            "093", "098", "099" -> Operator.SYRIATEL
            "094", "095", "096" -> Operator.MTN
            else -> null
        }
        if (operator == null) {
            return PhoneCheck(
                digits,
                null,
                "هذه البادئة غير مدعومة. سيرياتيل: 093 / 098 / 099 — MTN: 094 / 095 / 096",
            )
        }
        return PhoneCheck(digits, operator, null)
    }
}

object CommissionCalc {
    fun of(amount: Long, percent: Double): Long {
        if (amount <= 0 || percent <= 0) return 0L
        return kotlin.math.round(amount * percent / 100.0).toLong()
    }
}

object UssdRenderer {
    fun render(template: String, number: String, amount: Long): String {
        return template
            .replace("{number}", number)
            .replace("{amount}", amount.toString())
            .replace("المبلغ", amount.toString())
            .replace("الرقم", number)
            .trim()
    }

    fun isConfigured(template: String): Boolean {
        return template.isNotBlank() && !template.contains("غير معروف", ignoreCase = true)
    }
}

object DefaultCodes {
    val all: List<UssdCode> = listOf(
        UssdCode(
            id = "sy_units",
            label = "وحدات سيرياتيل",
            operator = Operator.SYRIATEL,
            service = ServiceType.UNITS,
            template = "*133*{amount}*{number}#",
            mode = UssdMode.DIRECT,
            isPrimary = true,
            enabled = true,
        ),
        UssdCode(
            id = "sy_units_alt",
            label = "وحدات سيرياتيل (قائمة)",
            operator = Operator.SYRIATEL,
            service = ServiceType.UNITS,
            template = "*1233#",
            mode = UssdMode.MENU,
            isPrimary = false,
            enabled = true,
        ),
        UssdCode(
            id = "mtn_units",
            label = "وحدات MTN",
            operator = Operator.MTN,
            service = ServiceType.UNITS,
            template = "*121*{number}*{amount}#",
            mode = UssdMode.DIRECT,
            isPrimary = true,
            enabled = true,
        ),
        UssdCode(
            id = "mtn_units_alt",
            label = "وحدات MTN (بديل)",
            operator = Operator.MTN,
            service = ServiceType.UNITS,
            template = "*181*{number}*{amount}#",
            mode = UssdMode.DIRECT,
            isPrimary = false,
            enabled = true,
        ),
        UssdCode(
            id = "sy_cash",
            label = "كاش سيرياتيل",
            operator = Operator.SYRIATEL,
            service = ServiceType.CASH,
            template = "*3040#",
            mode = UssdMode.MENU,
            isPrimary = true,
            enabled = true,
        ),
        UssdCode(
            id = "sy_bill",
            label = "فاتورة سيرياتيل",
            operator = Operator.SYRIATEL,
            service = ServiceType.BILL,
            template = "*3040#",
            mode = UssdMode.MENU,
            isPrimary = true,
            enabled = true,
        ),
        UssdCode(
            id = "mtn_cash",
            label = "كاش MTN",
            operator = Operator.MTN,
            service = ServiceType.CASH,
            template = "*2021#",
            mode = UssdMode.MENU,
            isPrimary = true,
            enabled = true,
        ),
        UssdCode(
            id = "mtn_bill",
            label = "فاتورة MTN",
            operator = Operator.MTN,
            service = ServiceType.BILL,
            template = "",
            mode = UssdMode.MENU,
            isPrimary = true,
            enabled = false,
        ),
    )
}
