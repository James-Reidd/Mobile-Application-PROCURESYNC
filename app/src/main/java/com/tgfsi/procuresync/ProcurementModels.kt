package com.tgfsi.procuresync

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Data class representing a generated Material Request Form (MRF) record (Module M2).
 */
data class MrfRecord(
    val mrfNumber: String,
    val requesterName: String,
    val department: String,
    val projectName: String,
    val itemDescription: String,
    val quantity: Int,
    val unit: String,
    val isOutOfStock: Boolean,
    val linkedPrNumber: String?
)

/**
 * Data class representing a generated Purchase Order (PO) & Award Costing record (Modules M3 & M4).
 */
data class PoRecord(
    val poNumber: String,
    val supplierName: String,
    val itemDescription: String,
    val quantity: Int,
    val unitPrice: Double,
    val shippingCost: Double,
    val itemsSubtotal: Double,
    val grossTotal: Double,
    val netOfVat: Double,
    val vatAmount: Double,
    val quoteCount: Int,
    val exceptionReason: String
)

/**
 * Pure Kotlin helper object encapsulating PROCURE-SYNC numbering, VAT math, and formatting rules
 * from the approved TGFSi Capstone System. Shared across MainActivity and unit tests.
 */
object ProcureSyncCalculator {

    private val VAT_DIVISOR = BigDecimal("1.12")

    /**
     * Formats an MRF number using TGFSi's MRF-YYYY-NNNN convention (FR-29 / TC-F01).
     */
    fun formatMrfNumber(year: Int, sequence: Int): String {
        return String.format(Locale.US, "MRF-%04d-%04d", year, sequence)
    }

    /**
     * Formats a Purchase Request (PR) number created from an out-of-stock MRF (FR-31 / TC-F02).
     */
    fun formatPrNumber(year: Int, sequence: Int): String {
        return String.format(Locale.US, "PR-%04d-%04d", year, sequence)
    }

    /**
     * Formats a Purchase Order (PO) number using TGFSi's PYYYY-MMNN monthly sequence (FR-13 / TC-F04).
     */
    fun formatPoNumber(year: Int, month: Int, monthlySequence: Int): String {
        return String.format(Locale.US, "P%04d-%02d%02d", year, month, monthlySequence)
    }

    /**
     * Computes VAT-inclusive breakdown (FR-24 / TC-F06):
     * - Items Subtotal = quantity * unitPrice
     * - Gross Total = Items Subtotal + shippingCost
     * - Net of VAT = Gross Total / 1.12 (rounded to 2 decimal places)
     * - 12% VAT = Gross Total - Net of VAT (exact centavo reconciliation)
     */
    fun calculateVatBreakdown(
        quantity: Int,
        unitPrice: Double,
        shippingCost: Double
    ): VatBreakdown {
        val subtotalBd = BigDecimal.valueOf(unitPrice)
            .multiply(BigDecimal.valueOf(quantity.toLong()))
            .setScale(2, RoundingMode.HALF_UP)
        val shippingBd = BigDecimal.valueOf(shippingCost)
            .setScale(2, RoundingMode.HALF_UP)
        val grossBd = subtotalBd.add(shippingBd)
            .setScale(2, RoundingMode.HALF_UP)

        val netOfVatBd = grossBd.divide(VAT_DIVISOR, 2, RoundingMode.HALF_UP)
        val vatBd = grossBd.subtract(netOfVatBd).setScale(2, RoundingMode.HALF_UP)

        return VatBreakdown(
            itemsSubtotal = subtotalBd.toDouble(),
            shippingCost = shippingBd.toDouble(),
            grossTotal = grossBd.toDouble(),
            netOfVat = netOfVatBd.toDouble(),
            vatAmount = vatBd.toDouble()
        )
    }

    /**
     * Formats a numeric amount as PHP currency (e.g., "PHP 38,375.00").
     */
    fun formatPhp(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "PHP ${formatter.format(amount)}"
    }
}

data class VatBreakdown(
    val itemsSubtotal: Double,
    val shippingCost: Double,
    val grossTotal: Double,
    val netOfVat: Double,
    val vatAmount: Double
)
