package sy.alkhat.pos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import sy.alkhat.pos.domain.CommissionCalc
import sy.alkhat.pos.domain.Operator
import sy.alkhat.pos.domain.PhoneValidator
import sy.alkhat.pos.domain.DefaultCodes
import sy.alkhat.pos.domain.Denominations
import sy.alkhat.pos.domain.Inquiries
import sy.alkhat.pos.domain.ServiceType
import sy.alkhat.pos.domain.UssdRenderer
import sy.alkhat.pos.domain.UssdVars

class DomainLogicTest {
    @Test
    fun syriatelPrefixes() {
        assertEquals(Operator.SYRIATEL, PhoneValidator.check("0931234567").operator)
        assertEquals(Operator.SYRIATEL, PhoneValidator.check("0981234567").operator)
        assertEquals(Operator.SYRIATEL, PhoneValidator.check("0991234567").operator)
    }

    @Test
    fun mtnPrefixes() {
        assertEquals(Operator.MTN, PhoneValidator.check("0941234567").operator)
        assertEquals(Operator.MTN, PhoneValidator.check("0951234567").operator)
        assertEquals(Operator.MTN, PhoneValidator.check("0961234567").operator)
    }

    @Test
    fun otherPrefixRejected() {
        assertNull(PhoneValidator.check("0911234567").operator)
        assertNull(PhoneValidator.check("0921234567").operator)
        assertTrue(PhoneValidator.check("0911234567").error!!.isNotBlank())
    }

    @Test
    fun mustBeTenAndStart09() {
        assertNull(PhoneValidator.check("931234567").operator)
        assertNull(PhoneValidator.check("093123456").operator)
    }

    @Test
    fun commissionTwoPercent() {
        assertEquals(20L, CommissionCalc.of(1000, 2.0))
        assertEquals(0L, CommissionCalc.of(0, 2.0))
        assertEquals(1L, CommissionCalc.of(50, 2.0))
        assertEquals(1L, CommissionCalc.of(5, 2.0))
    }

    @Test
    fun ussdRender() {
        assertEquals(
            "*133*500*0931234567#",
            UssdRenderer.render("*133*{amount}*{number}#", "0931234567", 500),
        )
        assertEquals(
            "*121*0941234567*200#",
            UssdRenderer.render("*121*{number}*{amount}#", "0941234567", 200),
        )
    }

    @Test
    fun emptyCodeNotConfigured() {
        assertEquals(false, UssdRenderer.isConfigured(""))
        assertEquals(true, UssdRenderer.isConfigured("*3040#"))
    }

    private fun code(op: Operator, svc: ServiceType) =
        DefaultCodes.all.first { it.operator == op && it.service == svc }.template

    @Test
    fun syriatelUnitsRealCode() {
        val v = UssdVars(number = "0931234567", category = 100, pin = "1234")
        assertEquals(
            "*150*1*1234*1*100*0931234567*0931234567#",
            UssdRenderer.render(code(Operator.SYRIATEL, ServiceType.UNITS), v),
        )
    }

    @Test
    fun mtnBillRealCode() {
        val v = UssdVars(number = "0941234567", amount = 5000, pin = "4321")
        assertEquals(
            "*154*4321*0941234567*5000#",
            UssdRenderer.render(code(Operator.MTN, ServiceType.BILL), v),
        )
    }

    @Test
    fun secretsAreMasked() {
        val v = UssdVars(number = "0941234567", amount = 5000, pin = "4321")
        val masked = UssdRenderer.render(code(Operator.MTN, ServiceType.BILL), v, maskSecrets = true)
        assertTrue(!masked.contains("4321"))
        assertTrue(masked.contains("****"))
    }

    @Test
    fun missingSecretsDetected() {
        val v = UssdVars(number = "0941234567", amount = 5000)
        assertTrue(UssdRenderer.missingSecrets(code(Operator.MTN, ServiceType.BILL), v).isNotEmpty())
    }

    @Test
    fun denominationsAndInquiriesExist() {
        assertTrue(Denominations.of(Operator.SYRIATEL).isNotEmpty())
        assertTrue(Denominations.of(Operator.MTN).isNotEmpty())
        assertTrue(Inquiries.of(Operator.SYRIATEL).isNotEmpty())
        assertTrue(Inquiries.of(Operator.MTN).isNotEmpty())
    }
}
