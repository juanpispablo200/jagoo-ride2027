package com.rideapp.core

import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validateFullName
import com.rideapp.core.ui.validatePassword
import com.rideapp.core.ui.validatePasswordConfirmation
import com.rideapp.core.ui.validatePhone
import com.rideapp.core.ui.validatePlate
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun `validateEmail accepts valid email and rejects invalid`() {
        assertNull(validateEmail("pasajero@rideapp.com"))
        assertNull(validateEmail("juan.pablo+1@gmail.com"))
        assertNotNull(validateEmail(""))
        assertNotNull(validateEmail("sin-arroba.com"))
        assertNotNull(validateEmail("mal@dominio"))
    }

    @Test
    fun `validatePhone accepts 10 digits and +593 Ecuador format`() {
        assertNull(validatePhone("0990330074"))
        assertNull(validatePhone("+593990330074"))
        assertNotNull(validatePhone(""))
        assertNotNull(validatePhone("12345"))
        assertNotNull(validatePhone("+593123"))
    }

    @Test
    fun `validatePassword enforces minimum 8 characters`() {
        assertNull(validatePassword("12345678"))
        assertNotNull(validatePassword("1234567"))
        assertNotNull(validatePassword(""))
    }

    @Test
    fun `validatePasswordConfirmation checks equality`() {
        assertNull(validatePasswordConfirmation("Secret123!", "Secret123!"))
        assertNotNull(validatePasswordConfirmation("Secret123!", "Otra123!"))
        assertNotNull(validatePasswordConfirmation("Secret123!", ""))
    }

    @Test
    fun `validateFullName and validatePlate enforce required fields`() {
        assertNull(validateFullName("Juan Pablo"))
        assertNotNull(validateFullName("Jo"))
        assertNull(validatePlate("LBA-1234"))
        assertNotNull(validatePlate("   "))
    }
}
