package ua.kpi.powerforecast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.powerforecast.domain.FormValidator

class FormValidatorTest {

    @Test
    fun correctDataHasNoErrors() {
        assertTrue(FormValidator.validate("Школа № 12", "school12@kyiv.ua", "energy2026", 85.0).isEmpty)
    }

    @Test
    fun emptyFormReportsEveryField() {
        val errors = FormValidator.validate("", "", "", null)
        assertNotNull(errors.name)
        assertNotNull(errors.email)
        assertNotNull(errors.password)
        assertNotNull(errors.power)
    }

    @Test
    fun wrongEmails() {
        for (email in listOf("school", "school@", "@kyiv.ua", "a b@kyiv.ua", "school@kyiv", "school@.ua")) {
            assertNotNull(email, FormValidator.validate("a", email, "energy2026", 1.0).email)
        }
    }

    @Test
    fun passwordRules() {
        assertEquals("Потрібно щонайменше 8 символів", FormValidator.validate("a", "a@b.ua", "abc1", 1.0).password)
        assertEquals("Додайте хоча б одну цифру", FormValidator.validate("a", "a@b.ua", "abcdefgh", 1.0).password)
        assertNull(FormValidator.validate("a", "a@b.ua", "abcdefg1", 1.0).password)
    }

    @Test
    fun powerMustBePositive() {
        assertNotNull(FormValidator.validate("a", "a@b.ua", "abcdefg1", 0.0).power)
        assertNull(FormValidator.validate("a", "a@b.ua", "abcdefg1", 0.5).power)
    }
}
