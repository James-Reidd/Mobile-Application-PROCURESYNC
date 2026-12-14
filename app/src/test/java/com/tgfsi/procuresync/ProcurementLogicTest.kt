package com.tgfsi.procuresync

import org.junit.Assert.assertEquals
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
}
