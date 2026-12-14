package com.tgfsi.procuresync

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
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
 * Data class representing a generated Request for Payment (RFP) schedule record (Module M5).
 */
data class RfpRecord(
    val poNumber: String,
    val awardDate: String,
    val dueDate: String,
    val supplierStatus: String,
    val requestedCreditDays: Int,
    val effectiveCreditDays: Int,
    val isFirstPurchaseLockApplied: Boolean,
    val poAmount: Double,
    val downpayment: Double,
    val netPayable: Double
)

data class RfpCalculationResult(
    val dueDate: String,
    val effectiveCreditDays: Int,
    val isFirstPurchaseLockApplied: Boolean,
    val netPayable: Double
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

    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    /**
     * Validates a strict ISO date string (YYYY-MM-DD) using minSdk 24-compatible SimpleDateFormat.
     */
    fun isValidIsoDate(dateStr: String): Boolean {
        val trimmed = dateStr.trim()
        if (!ISO_DATE_REGEX.matches(trimmed)) return false
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
        return try {
            sdf.parse(trimmed) != null
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Adds [days] to an ISO date string (YYYY-MM-DD) using Calendar (minSdk 24-safe).
     */
    fun addDaysToIsoDate(dateStr: String, days: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
        val parsed = sdf.parse(dateStr.trim())
            ?: throw IllegalArgumentException("Invalid date format: $dateStr")
        val calendar = Calendar.getInstance(Locale.US).apply {
            time = parsed
            add(Calendar.DAY_OF_MONTH, days)
        }
        return sdf.format(calendar.time)
    }

    /**
     * Computes RFP payment due date and net payable (PP-13, FR-09, FR-15, TC-F07).
     * First-time suppliers are locked to 0 credit days (Payment First).
     */
    fun calculateRfpSchedule(
        awardDate: String,
        requestedCreditDays: Int,
        isFirstTimeSupplier: Boolean,
        poAmount: Double,
        downpayment: Double
    ): RfpCalculationResult {
        val effectiveDays = if (isFirstTimeSupplier) 0 else requestedCreditDays
        val dueDate = addDaysToIsoDate(awardDate, effectiveDays)
        val poBd = BigDecimal.valueOf(poAmount).setScale(2, RoundingMode.HALF_UP)
        val downBd = BigDecimal.valueOf(downpayment).setScale(2, RoundingMode.HALF_UP)
        val netBd = poBd.subtract(downBd).setScale(2, RoundingMode.HALF_UP)

        return RfpCalculationResult(
            dueDate = dueDate,
            effectiveCreditDays = effectiveDays,
            isFirstPurchaseLockApplied = isFirstTimeSupplier,
            netPayable = netBd.toDouble()
        )
    }
}

data class VatBreakdown(
    val itemsSubtotal: Double,
    val shippingCost: Double,
    val grossTotal: Double,
    val netOfVat: Double,
    val vatAmount: Double
)
