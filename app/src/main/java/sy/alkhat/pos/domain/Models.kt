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
        // كل عملية لها عمولة: الحد الأدنى 1 ل.س
        return maxOf(1L, kotlin.math.round(amount * percent / 100.0).toLong())
    }
}

data class UssdVars(
    val number: String = "",
    val amount: Long = 0,
    val category: Long = 0,
    val pin: String = "",
    val dist: String = "",
)

object UssdRenderer {
    fun render(template: String, vars: UssdVars, maskSecrets: Boolean = false): String {
        val pin = if (maskSecrets) "****" else vars.pin
        val dist = if (maskSecrets) "****" else vars.dist
        return template
            .replace("{number}", vars.number)
            .replace("{amount}", vars.amount.toString())
            .replace("{category}", vars.category.toString())
            .replace("{pin}", pin)
            .replace("{dist}", dist)
            .trim()
    }

    fun render(template: String, number: String, amount: Long): String =
        render(template, UssdVars(number = number, amount = amount))

    fun missingSecrets(template: String, vars: UssdVars): List<String> {
        val out = mutableListOf<String>()
        if (template.contains("{pin}") && vars.pin.isBlank()) out += "الرمز السري"
        if (template.contains("{dist}") && vars.dist.isBlank()) out += "كود الموزع"
        return out
    }

    fun isConfigured(template: String): Boolean {
        return template.isNotBlank() && !template.contains("غير معروف", ignoreCase = true)
    }
}

data class InquiryCode(
    val id: String,
    val label: String,
    val operator: Operator,
    val template: String,
)

/** أكواد الاستعلام عن الرصيد (أكواد الموزع). */
object Inquiries {
    val all: List<InquiryCode> = listOf(
        InquiryCode("sy_bal_units", "رصيد الوحدات", Operator.SYRIATEL, "*150*2*{dist}*{pin}*1#"),
        InquiryCode("sy_bal_bills", "رصيد الفواتير", Operator.SYRIATEL, "*150*2*{dist}*{pin}*5#"),
        InquiryCode("sy_bal_cash", "رصيد الكاش", Operator.SYRIATEL, "*150*2*{dist}*{pin}*3#"),
        InquiryCode("mtn_bal_units", "رصيد الوحدات", Operator.MTN, "*155*1#"),
        InquiryCode("mtn_bal_cash", "رصيد الكاش", Operator.MTN, "*155#"),
    )

    fun of(operator: Operator): List<InquiryCode> = all.filter { it.operator == operator }
}

/** فئة تعبئة وحدات: face هي القيمة التي تُدخل بالكود، وprice السعر كما في مصدر الأسعار. */
data class Denomination(val face: Long, val price: Double) {
    val priceText: String
        get() = if (price % 1.0 == 0.0) price.toLong().toString() else price.toString()
}

object Denominations {
    private fun d(face: Long, price: Double) = Denomination(face, price)

    val syriatel: List<Denomination> = listOf(
        d(5, 3.84), d(10, 5.67), d(15, 9.61), d(25, 20.19), d(30, 25.96), d(35, 30.76),
        d(50, 40.38), d(55, 45.19), d(60, 48.07), d(65, 52.88), d(70, 62.5), d(80, 68.26),
        d(85, 72.11), d(95, 77.88), d(100, 81.73), d(120, 100.96), d(140, 115.38),
        d(160, 130.76), d(175, 144.23), d(190, 160.57), d(200, 163.46), d(210, 173.07),
        d(220, 183.65), d(230, 192.3), d(250, 211.53), d(290, 240.38), d(350, 288.46),
        d(380, 317.3), d(450, 370.19), d(520, 432.69), d(580, 480.76), d(700, 576.92),
        d(850, 721.15), d(950, 769.23), d(1150, 951.92), d(1250, 1057.69),
        d(2300, 1923.07), d(2550, 2115.38), d(2900, 2403.84),
    )

    val mtn: List<Denomination> = listOf(
        d(15, 12.0), d(25, 20.0), d(30, 25.0), d(35, 30.0), d(45, 35.0), d(50, 40.0),
        d(60, 50.0), d(75, 60.0), d(100, 85.0), d(110, 90.0), d(120, 100.0), d(180, 150.0),
        d(190, 160.0), d(200, 170.0), d(220, 180.0), d(230, 190.0), d(265, 220.0),
        d(275, 230.0), d(300, 250.0), d(325, 270.0), d(340, 280.0), d(360, 300.0),
        d(385, 320.0), d(395, 330.0), d(410, 340.0), d(420, 350.0), d(430, 360.0),
        d(450, 370.0), d(480, 400.0), d(530, 440.0), d(540, 450.0), d(580, 460.0),
        d(600, 500.0), d(640, 530.0), d(660, 550.0), d(700, 580.0), d(720, 600.0),
        d(780, 650.0), d(850, 700.0), d(900, 750.0), d(960, 800.0), d(1200, 1000.0),
    )

    fun of(operator: Operator): List<Denomination> =
        if (operator == Operator.SYRIATEL) syriatel else mtn
}

/** أكواد الموزع (خط عبيلي). تحتوي {pin} والرمز السري يُحقن وقت التنفيذ فقط. */
object DefaultCodes {
    private fun c(
        id: String,
        label: String,
        operator: Operator,
        service: ServiceType,
        template: String,
    ) = UssdCode(
        id = id,
        label = label,
        operator = operator,
        service = service,
        template = template,
        mode = UssdMode.DIRECT,
        isPrimary = true,
        enabled = true,
    )

    val all: List<UssdCode> = listOf(
        c("v2_sy_units", "وحدات سيرياتيل", Operator.SYRIATEL, ServiceType.UNITS,
            "*150*1*{pin}*1*{category}*{number}*{number}#"),
        c("v2_sy_bill", "فاتورة سيرياتيل", Operator.SYRIATEL, ServiceType.BILL,
            "*150*1*{pin}*5*{amount}*{number}*{number}#"),
        c("v2_sy_cash", "كاش سيرياتيل", Operator.SYRIATEL, ServiceType.CASH,
            "*150*10*{pin}*1*{amount}*{number}*{number}#"),
        c("v2_mtn_units", "وحدات MTN", Operator.MTN, ServiceType.UNITS,
            "*150*{pin}*{number}*{category}#"),
        c("v2_mtn_bill", "فاتورة MTN", Operator.MTN, ServiceType.BILL,
            "*154*{pin}*{number}*{amount}#"),
        c("v2_mtn_cash", "كاش MTN", Operator.MTN, ServiceType.CASH,
            "*151*1*{pin}*{number}*{amount}#"),
    )
}
