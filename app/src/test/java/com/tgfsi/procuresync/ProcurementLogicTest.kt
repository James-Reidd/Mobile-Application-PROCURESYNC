package com.tgfsi.procuresync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying TGFSi PROCURE-SYNC document numbering and 12% VAT calculation accuracy.
 * Matches Capstone test cases TC-F01, TC-F04, and TC-F06 (Figure 10 of Capstone Manuscript).
 */
class ProcurementLogicTest {

    @Test
    fun mrfAndPoNumberFormatting_matchesCapstoneSpecification() {
        assertEquals("MRF-2026-0001", ProcureSyncCalculator.formatMrfNumber(2026, 1))
        assertEquals("PR-2026-0001", ProcureSyncCalculator.formatPrNumber(2026, 1))
        assertEquals("P2026-1201", ProcureSyncCalculator.formatPoNumber(2026, 12, 1))
        assertEquals("P2026-0754", ProcureSyncCalculator.formatPoNumber(2026, 7, 54))
    }

    @Test
    fun vatBreakdown_matchesManuscriptFigure10ExactCentavos() {
        // Figure 10 in Capstone Manuscript: Gross Total PHP 38,375.00
        // Expected Net of VAT = 34,263.39, 12% VAT = 4,111.61, Total = 38,375.00
        val breakdown = ProcureSyncCalculator.calculateVatBreakdown(
            quantity = 1,
            unitPrice = 38375.00,
            shippingCost = 0.00
        )

        assertEquals(38375.00, breakdown.grossTotal, 0.001)
        assertEquals(34263.39, breakdown.netOfVat, 0.001)
        assertEquals(4111.61, breakdown.vatAmount, 0.001)
        assertEquals("PHP 38,375.00", ProcureSyncCalculator.formatPhp(breakdown.grossTotal))
    }

    @Test
    fun rfpSchedule_existingSupplierAdds30Days_andSubtractsDownpayment() {
        // TC-F07: Existing supplier with 30-day credit term from 2026-12-01 -> 2026-12-31
        val result = ProcureSyncCalculator.calculateRfpSchedule(
            awardDate = "2026-12-01",
            requestedCreditDays = 30,
            isFirstTimeSupplier = false,
            poAmount = 38375.00,
            downpayment = 8375.00
        )

        assertEquals("2026-12-31", result.dueDate)
        assertEquals(30, result.effectiveCreditDays)
        assertEquals(false, result.isFirstPurchaseLockApplied)
        assertEquals(30000.00, result.netPayable, 0.001)
    }

    @Test
    fun rfpSchedule_firstTimeSupplierLockedToZeroDays_paymentFirst() {
        // FR-09 / BN-06: First-time supplier is locked to 0 credit days regardless of requested 30 days
        val result = ProcureSyncCalculator.calculateRfpSchedule(
            awardDate = "2026-12-15",
            requestedCreditDays = 30,
            isFirstTimeSupplier = true,
            poAmount = 25000.00,
            downpayment = 0.00
        )

        assertEquals("2026-12-15", result.dueDate)
        assertEquals(0, result.effectiveCreditDays)
        assertEquals(true, result.isFirstPurchaseLockApplied)
        assertEquals(25000.00, result.netPayable, 0.001)
    }

    @Test
    fun isoDateValidation_acceptsValidDates_andRejectsMalformedInput() {
        assertTrue(ProcureSyncCalculator.isValidIsoDate("2026-12-15"))
        assertFalse(ProcureSyncCalculator.isValidIsoDate("2026-02-30"))
        assertFalse(ProcureSyncCalculator.isValidIsoDate("2026-1-5"))
        assertFalse(ProcureSyncCalculator.isValidIsoDate("12/15/2026"))
    }
}
