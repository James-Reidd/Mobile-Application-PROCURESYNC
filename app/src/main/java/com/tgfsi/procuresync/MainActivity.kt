package com.tgfsi.procuresync

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // In-memory session collections demonstrating Kotlin Collections & state tracking
    private val mrfRecords = mutableListOf<MrfRecord>()
    private val poRecords = mutableListOf<PoRecord>()

    // Header counters
    private lateinit var tvSessionStats: TextView

    // Feature 1 UI references (MRF Intake & Stock Screening)
    private lateinit var tvNextMrfPreview: TextView
    private lateinit var etMrfRequester: EditText
    private lateinit var etMrfDepartment: EditText
    private lateinit var etMrfProject: EditText
    private lateinit var etMrfItemDesc: EditText
    private lateinit var etMrfQuantity: EditText
    private lateinit var etMrfUnit: EditText
    private lateinit var etMrfStockStatus: EditText
    private lateinit var btnMrfSetOutStock: Button
    private lateinit var btnMrfSetInStock: Button
    private lateinit var btnGenerateMrf: Button
    private lateinit var btnClearMrf: Button
    private lateinit var llMrfOutputBox: LinearLayout
    private lateinit var tvMrfOutputTitle: TextView
    private lateinit var tvMrfOutput: TextView

    // Feature 2 UI references (PO Award Costing, 12% VAT & 3-Quote Check)
    private lateinit var tvNextPoPreview: TextView
    private lateinit var etPoSupplierName: EditText
    private lateinit var etPoItemDesc: EditText
    private lateinit var etPoQuantity: EditText
    private lateinit var etPoUnitPrice: EditText
    private lateinit var etPoShippingCost: EditText
    private lateinit var etPoQuoteCount: EditText
    private lateinit var etPoExceptionReason: EditText
    private lateinit var btnCalculatePo: Button
    private lateinit var btnClearPo: Button
    private lateinit var llPoOutputBox: LinearLayout
    private lateinit var tvPoOutputTitle: TextView
    private lateinit var tvPoOutput: TextView

    // Feature 3: RFP Payment Due Date & Credit-Term Calculator (Module M5: FR-09, FR-15, PP-13)
    private val rfpRecords = mutableListOf<RfpRecord>()
    private lateinit var btnRfpAutofillPo: Button
    private lateinit var etRfpPoNumber: EditText
    private lateinit var etRfpAwardDate: EditText
    private lateinit var etRfpSupplierStatus: EditText
    private lateinit var btnRfpSetExisting: Button
    private lateinit var btnRfpSetFirstTime: Button
    private lateinit var etRfpCreditDays: EditText
    private lateinit var etRfpPoAmount: EditText
    private lateinit var etRfpDownpayment: EditText
    private lateinit var btnCalculateRfp: Button
    private lateinit var btnClearRfp: Button
    private lateinit var llRfpOutputBox: LinearLayout
    private lateinit var tvRfpOutputTitle: TextView
    private lateinit var tvRfpOutput: TextView

    // Exposed latest PO record so Feature 3 (Co-Developer) can optionally read or auto-fill from it
    val latestPoRecord: PoRecord?
        get() = poRecords.lastOrNull()

    // Track current year & month for TGFSi document numbering (MRF-YYYY-NNNN & PYYYY-MMNN)
    private var currentYear: Int = 2026
    private var currentMonth: Int = 12
    private var nextMrfSequence: Int = 1
    private var nextPrSequence: Int = 1
    private var nextPoMonthlySequence: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val calendar = Calendar.getInstance()
        currentYear = calendar.get(Calendar.YEAR)
        currentMonth = calendar.get(Calendar.MONTH) + 1

        // 1. Bind XML views using findViewById()
        tvSessionStats = findViewById(R.id.tvSessionStats)
        bindFeature1Views()
        bindFeature2Views()
        bindFeature3Views()

        // 2. Attach button click listeners using setOnClickListener
        setupFeature1MrfGenerator()
        setupFeature2PoVatCalculator()

        // 3. Co-Developer Hook for Feature 3 (RFP Payment Due Date & Credit-Term Calculator)
        setupFeature3RfpCalculator()

        // Initialize header & sequence previews
        updateSequencePreviews()
    }

    // =========================================================================
    // FEATURE 1: MRF INTAKE & REFERENCE GENERATOR (Module M2: FR-29, FR-30)
    // =========================================================================

    private fun bindFeature1Views() {
        tvNextMrfPreview = findViewById(R.id.tvNextMrfPreview)
        etMrfRequester = findViewById(R.id.etMrfRequester)
        etMrfDepartment = findViewById(R.id.etMrfDepartment)
        etMrfProject = findViewById(R.id.etMrfProject)
        etMrfItemDesc = findViewById(R.id.etMrfItemDesc)
        etMrfQuantity = findViewById(R.id.etMrfQuantity)
        etMrfUnit = findViewById(R.id.etMrfUnit)
        etMrfStockStatus = findViewById(R.id.etMrfStockStatus)
        btnMrfSetOutStock = findViewById(R.id.btnMrfSetOutStock)
        btnMrfSetInStock = findViewById(R.id.btnMrfSetInStock)
        btnGenerateMrf = findViewById(R.id.btnGenerateMrf)
        btnClearMrf = findViewById(R.id.btnClearMrf)
        llMrfOutputBox = findViewById(R.id.llMrfOutputBox)
        tvMrfOutputTitle = findViewById(R.id.tvMrfOutputTitle)
        tvMrfOutput = findViewById(R.id.tvMrfOutput)
    }

    private fun setupFeature1MrfGenerator() {
        btnMrfSetOutStock.setOnClickListener {
            etMrfStockStatus.setText("Out of Stock")
        }

        btnMrfSetInStock.setOnClickListener {
            etMrfStockStatus.setText("In Stock")
        }

        btnGenerateMrf.setOnClickListener {
            processMrfSubmission()
        }

        btnClearMrf.setOnClickListener {
            etMrfRequester.text.clear()
            etMrfDepartment.text.clear()
            etMrfProject.text.clear()
            etMrfItemDesc.text.clear()
            etMrfQuantity.text.clear()
            etMrfUnit.setText("pc")
            etMrfStockStatus.setText("Out of Stock")

            applyOutputBoxStyle(
                box = llMrfOutputBox,
                titleView = tvMrfOutputTitle,
                bodyView = tvMrfOutput,
                state = OutputState.NEUTRAL,
                title = "MRF Output & Workflow Routing",
                message = "Fields cleared. Enter requester and material details above, then tap \"Submit & Generate MRF\"."
            )
        }
    }

    private fun processMrfSubmission() {
        // INPUT: Retrieve actual user-entered values
        val requester = etMrfRequester.text.toString().trim()
        val department = etMrfDepartment.text.toString().trim()
        val project = etMrfProject.text.toString().trim()
        val itemDesc = etMrfItemDesc.text.toString().trim()
        val quantityRaw = etMrfQuantity.text.toString().trim()
        val unit = etMrfUnit.text.toString().trim()
        val stockStatusRaw = etMrfStockStatus.text.toString().trim()

        // PROCESS: Validate required fields & positive quantity (TC-V01)
        if (requester.isEmpty() || department.isEmpty() || project.isEmpty() ||
            itemDesc.isEmpty() || quantityRaw.isEmpty() || unit.isEmpty() || stockStatusRaw.isEmpty()
        ) {
            applyOutputBoxStyle(
                box = llMrfOutputBox,
                titleView = tvMrfOutputTitle,
                bodyView = tvMrfOutput,
                state = OutputState.ERROR,
                title = "Validation Error (TC-V01)",
                message = "All MRF fields are required. Please complete Requester, Department, Project, Item Description, Quantity, Unit, and Stock Status."
            )
            return
        }

        val quantity = quantityRaw.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            applyOutputBoxStyle(
                box = llMrfOutputBox,
                titleView = tvMrfOutputTitle,
                bodyView = tvMrfOutput,
                state = OutputState.ERROR,
                title = "Invalid Quantity (TC-V01)",
                message = "Quantity must be a whole number greater than 0."
            )
            return
        }

        val normalizedStock = stockStatusRaw.lowercase(Locale.US)
        val isOutOfStock = when {
            normalizedStock.contains("out") -> true
            normalizedStock.contains("in") || normalizedStock.contains("issued") -> false
            else -> {
                applyOutputBoxStyle(
                    box = llMrfOutputBox,
                    titleView = tvMrfOutputTitle,
                    bodyView = tvMrfOutput,
                    state = OutputState.ERROR,
                    title = "Invalid Stock Verification Result",
                    message = "Enter \"Out of Stock\" or \"In Stock\" (or tap one of the quick-select buttons)."
                )
                return
            }
        }

        // Generate sequential MRF number (MRF-YYYY-NNNN) and linked PR if out of stock
        val mrfCode = ProcureSyncCalculator.formatMrfNumber(currentYear, nextMrfSequence)
        nextMrfSequence++

        val linkedPrCode = if (isOutOfStock) {
            val pr = ProcureSyncCalculator.formatPrNumber(currentYear, nextPrSequence)
            nextPrSequence++
            pr
        } else {
            null
        }

        val record = MrfRecord(
            mrfNumber = mrfCode,
            requesterName = requester,
            department = department,
            projectName = project,
            itemDescription = itemDesc,
            quantity = quantity,
            unit = unit,
            isOutOfStock = isOutOfStock,
            linkedPrNumber = linkedPrCode
        )
        mrfRecords.add(record)
        updateSequencePreviews()

        // OUTPUT: Display dynamic workflow summary based on Admin stock check
        if (record.isOutOfStock) {
            val summary = buildString {
                appendLine("MRF Number: ${record.mrfNumber}")
                appendLine("Generated PR: ${record.linkedPrNumber}")
                appendLine("Requester: ${record.requesterName} (${record.department})")
                appendLine("Project / Site: ${record.projectName}")
                appendLine("Requested Item: ${record.quantity} ${record.unit} — ${record.itemDescription}")
                appendLine("Admin Stock Check: OUT OF STOCK")
                append("Workflow Action: Auto-carried items to ${record.linkedPrNumber}. Ready for Employee PR E-Signing (FR-06) and 3-Supplier Quotation Sourcing.")
            }
            applyOutputBoxStyle(
                box = llMrfOutputBox,
                titleView = tvMrfOutputTitle,
                bodyView = tvMrfOutput,
                state = OutputState.WARNING,
                title = "MRF Recorded → Converted to Purchase Request",
                message = summary
            )
        } else {
            val summary = buildString {
                appendLine("MRF Number: ${record.mrfNumber}")
                appendLine("Requester: ${record.requesterName} (${record.department})")
                appendLine("Project / Site: ${record.projectName}")
                appendLine("Released Item: ${record.quantity} ${record.unit} — ${record.itemDescription}")
                appendLine("Admin Stock Check: IN STOCK (Issued from Warehouse)")
                append("Workflow Action: Request fulfilled directly from stock and marked COMPLETED. No PR or PO required (FR-30).")
            }
            applyOutputBoxStyle(
                box = llMrfOutputBox,
                titleView = tvMrfOutputTitle,
                bodyView = tvMrfOutput,
                state = OutputState.SUCCESS,
                title = "MRF Fulfilled → Issued from Stock",
                message = summary
            )
        }
    }

    // =========================================================================
    // FEATURE 2: PO AWARD COSTING, 12% VAT & 3-QUOTE CHECK (Modules M3 & M4)
    // =========================================================================

    private fun bindFeature2Views() {
        tvNextPoPreview = findViewById(R.id.tvNextPoPreview)
        etPoSupplierName = findViewById(R.id.etPoSupplierName)
        etPoItemDesc = findViewById(R.id.etPoItemDesc)
        etPoQuantity = findViewById(R.id.etPoQuantity)
        etPoUnitPrice = findViewById(R.id.etPoUnitPrice)
        etPoShippingCost = findViewById(R.id.etPoShippingCost)
        etPoQuoteCount = findViewById(R.id.etPoQuoteCount)
        etPoExceptionReason = findViewById(R.id.etPoExceptionReason)
        btnCalculatePo = findViewById(R.id.btnCalculatePo)
        btnClearPo = findViewById(R.id.btnClearPo)
        llPoOutputBox = findViewById(R.id.llPoOutputBox)
        tvPoOutputTitle = findViewById(R.id.tvPoOutputTitle)
        tvPoOutput = findViewById(R.id.tvPoOutput)
    }

    private fun setupFeature2PoVatCalculator() {
        btnCalculatePo.setOnClickListener {
            processPoAwardCalculation()
        }

        btnClearPo.setOnClickListener {
            etPoSupplierName.text.clear()
            etPoItemDesc.text.clear()
            etPoQuantity.text.clear()
            etPoUnitPrice.text.clear()
            etPoShippingCost.setText("0.00")
            etPoQuoteCount.setText("3")
            etPoExceptionReason.text.clear()

            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.NEUTRAL,
                title = "PO Costing & VAT Breakdown",
                message = "Fields cleared. Enter awarded supplier pricing and quote count above, then tap \"Compute VAT & Generate PO\"."
            )
        }
    }

    private fun processPoAwardCalculation() {
        // INPUT: Retrieve user-entered supplier, pricing, shipping, and quotation count
        val supplierName = etPoSupplierName.text.toString().trim()
        val itemDesc = etPoItemDesc.text.toString().trim()
        val qtyRaw = etPoQuantity.text.toString().trim()
        val unitPriceRaw = etPoUnitPrice.text.toString().trim()
        val shippingRaw = etPoShippingCost.text.toString().trim()
        val quoteCountRaw = etPoQuoteCount.text.toString().trim()
        val exceptionReason = etPoExceptionReason.text.toString().trim()

        // PROCESS: Validate required text & numeric inputs
        if (supplierName.isEmpty() || itemDesc.isEmpty() ||
            qtyRaw.isEmpty() || unitPriceRaw.isEmpty() || quoteCountRaw.isEmpty()
        ) {
            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.ERROR,
                title = "Validation Error (TC-V01)",
                message = "Please enter Supplier Name, Awarded Item Summary, Quantity, Unit Price, and Supplier Quotes Count."
            )
            return
        }

        val quantity = qtyRaw.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.ERROR,
                title = "Invalid Awarded Quantity",
                message = "Awarded Quantity must be a whole number greater than 0."
            )
            return
        }

        val unitPrice = unitPriceRaw.toDoubleOrNull()
        if (unitPrice == null || unitPrice <= 0.0) {
            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.ERROR,
                title = "Invalid Unit Price",
                message = "Unit Price must be a valid positive PHP amount (e.g., 1490.00)."
            )
            return
        }

        val shippingCost = if (shippingRaw.isEmpty()) 0.0 else shippingRaw.toDoubleOrNull()
        if (shippingCost == null || shippingCost < 0.0) {
            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.ERROR,
                title = "Invalid Shipping / Other Cost",
                message = "Shipping / Other Cost must be 0.00 or a positive PHP amount."
            )
            return
        }

        val quoteCount = quoteCountRaw.toIntOrNull()
        if (quoteCount == null || quoteCount <= 0) {
            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.ERROR,
                title = "Invalid Supplier Quotes Count",
                message = "At least 1 supplier quotation must be recorded to encode an award."
            )
            return
        }

        // Enforce TGFSi Three-Quotation Rule (FR-11 / TC-F05)
        if (quoteCount < 3 && exceptionReason.isEmpty()) {
            applyOutputBoxStyle(
                box = llPoOutputBox,
                titleView = tvPoOutputTitle,
                bodyView = tvPoOutput,
                state = OutputState.ERROR,
                title = "Award Blocked — 3-Quotation Rule (FR-11 / TC-F05)",
                message = "TGFSi policy requires comparing at least 3 supplier quotations before award. Only $quoteCount quote(s) recorded — enter a written Exception Reason above to proceed."
            )
            return
        }

        // Compute VAT-inclusive costing (FR-24 / TC-F06) & sequential PO number (FR-13)
        val vat = ProcureSyncCalculator.calculateVatBreakdown(
            quantity = quantity,
            unitPrice = unitPrice,
            shippingCost = shippingCost
        )
        val poCode = ProcureSyncCalculator.formatPoNumber(
            year = currentYear,
            month = currentMonth,
            monthlySequence = nextPoMonthlySequence
        )
        nextPoMonthlySequence++

        val poRecord = PoRecord(
            poNumber = poCode,
            supplierName = supplierName,
            itemDescription = itemDesc,
            quantity = quantity,
            unitPrice = unitPrice,
            shippingCost = vat.shippingCost,
            itemsSubtotal = vat.itemsSubtotal,
            grossTotal = vat.grossTotal,
            netOfVat = vat.netOfVat,
            vatAmount = vat.vatAmount,
            quoteCount = quoteCount,
            exceptionReason = exceptionReason
        )
        poRecords.add(poRecord)
        updateSequencePreviews()

        val quotePolicyStatus = if (quoteCount >= 3) {
            "COMPLIANT ($quoteCount quotations compared)"
        } else {
            "EXCEPTION LOGGED ($quoteCount quote(s) — Reason: $exceptionReason)"
        }
        val noteLine = if (quoteCount >= 3 && exceptionReason.isNotEmpty()) {
            "\nAward Note: $exceptionReason"
        } else {
            ""
        }

        // OUTPUT: Display dynamic PO & 12% VAT Costing Breakdown
        val summary = buildString {
            appendLine("Generated PO No.: ${poRecord.poNumber}")
            appendLine("Awarded Supplier: ${poRecord.supplierName}")
            appendLine("Line Item: ${poRecord.quantity} × ${ProcureSyncCalculator.formatPhp(poRecord.unitPrice)} (${poRecord.itemDescription})")
            appendLine("Items Subtotal: ${ProcureSyncCalculator.formatPhp(poRecord.itemsSubtotal)}")
            appendLine("Shipping / Other: ${ProcureSyncCalculator.formatPhp(poRecord.shippingCost)}")
            appendLine("Net of VAT: ${ProcureSyncCalculator.formatPhp(poRecord.netOfVat)}")
            appendLine("12% Philippine VAT: ${ProcureSyncCalculator.formatPhp(poRecord.vatAmount)}")
            appendLine("TOTAL PO AMOUNT: ${ProcureSyncCalculator.formatPhp(poRecord.grossTotal)}")
            append("3-Quote Policy: $quotePolicyStatus$noteLine\nNext Stage: Ready for 4-Role Parallel Mobile PO E-Signing (FR-32).")
        }

        applyOutputBoxStyle(
            box = llPoOutputBox,
            titleView = tvPoOutputTitle,
            bodyView = tvPoOutput,
            state = if (quoteCount >= 3) OutputState.SUCCESS else OutputState.WARNING,
            title = if (quoteCount >= 3) {
                "PO Generated & Costing Verified (${poRecord.poNumber})"
            } else {
                "PO Generated with Logged Quote Exception (${poRecord.poNumber})"
            },
            message = summary
        )
    }

    // =========================================================================
    // FEATURE 3: RFP PAYMENT DUE DATE & CREDIT-TERM CALCULATOR (Module M5)
    // PREPARED HOOK FOR CO-DEVELOPER HANDOFF (TURN 2)
    // =========================================================================

    private fun bindFeature3Views() {
        btnRfpAutofillPo = findViewById(R.id.btnRfpAutofillPo)
        etRfpPoNumber = findViewById(R.id.etRfpPoNumber)
        etRfpAwardDate = findViewById(R.id.etRfpAwardDate)
        etRfpSupplierStatus = findViewById(R.id.etRfpSupplierStatus)
        btnRfpSetExisting = findViewById(R.id.btnRfpSetExisting)
        btnRfpSetFirstTime = findViewById(R.id.btnRfpSetFirstTime)
        etRfpCreditDays = findViewById(R.id.etRfpCreditDays)
        etRfpPoAmount = findViewById(R.id.etRfpPoAmount)
        etRfpDownpayment = findViewById(R.id.etRfpDownpayment)
        btnCalculateRfp = findViewById(R.id.btnCalculateRfp)
        btnClearRfp = findViewById(R.id.btnClearRfp)
        llRfpOutputBox = findViewById(R.id.llRfpOutputBox)
        tvRfpOutputTitle = findViewById(R.id.tvRfpOutputTitle)
        tvRfpOutput = findViewById(R.id.tvRfpOutput)
    }

    private fun setupFeature3RfpCalculator() {
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        etRfpAwardDate.setText(dateFormat.format(Calendar.getInstance().time))

        btnRfpAutofillPo.setOnClickListener {
            val latest = latestPoRecord
            if (latest == null) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.WARNING,
                    "No PO Generated Yet",
                    "Generate a Purchase Order in Feature 2 first, or enter a PO Reference No. and Amount manually."
                )
                return@setOnClickListener
            }

            etRfpPoNumber.setText(latest.poNumber)
            etRfpPoAmount.setText(String.format(java.util.Locale.US, "%.2f", latest.grossTotal))
            applyOutputBoxStyle(
                llRfpOutputBox,
                tvRfpOutputTitle,
                tvRfpOutput,
                OutputState.NEUTRAL,
                "PO Data Copied (${latest.poNumber})",
                "Copied ${latest.poNumber} (${ProcureSyncCalculator.formatPhp(latest.grossTotal)}) from Feature 2. Complete supplier status and credit days, then tap Compute Due Date & Generate RFP."
            )
        }

        btnRfpSetExisting.setOnClickListener {
            etRfpSupplierStatus.setText("Existing Supplier")
        }

        btnRfpSetFirstTime.setOnClickListener {
            etRfpSupplierStatus.setText("First-Time Supplier")
        }

        btnCalculateRfp.setOnClickListener {
            val poNumber = etRfpPoNumber.text.toString().trim()
            val awardDate = etRfpAwardDate.text.toString().trim()
            val supplierStatus = etRfpSupplierStatus.text.toString().trim()
            val creditDaysText = etRfpCreditDays.text.toString().trim()
            val poAmountText = etRfpPoAmount.text.toString().trim()
            val downpaymentText = etRfpDownpayment.text.toString().trim()

            if (poNumber.isEmpty() || awardDate.isEmpty() || supplierStatus.isEmpty() ||
                creditDaysText.isEmpty() || poAmountText.isEmpty()
            ) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.ERROR,
                    "Incomplete RFP Details",
                    "Please fill in PO Reference No., Award Date, Supplier Status, Credit Days, and PO Total Amount."
                )
                return@setOnClickListener
            }

            if (!ProcureSyncCalculator.isValidIsoDate(awardDate)) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.ERROR,
                    "Invalid Award Date",
                    "Award / PO Date must be a valid calendar date in YYYY-MM-DD format (e.g. 2026-12-15)."
                )
                return@setOnClickListener
            }

            val requestedCreditDays = creditDaysText.toIntOrNull()
            if (requestedCreditDays == null || requestedCreditDays !in listOf(0, 15, 30)) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.ERROR,
                    "Invalid Credit Term",
                    "Supplier Credit Days must be 0, 15, or 30."
                )
                return@setOnClickListener
            }

            val poAmount = poAmountText.toDoubleOrNull()
            if (poAmount == null || poAmount <= 0.0) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.ERROR,
                    "Invalid PO Amount",
                    "PO Total Amount must be greater than 0."
                )
                return@setOnClickListener
            }

            val downpayment = if (downpaymentText.isEmpty()) 0.0 else downpaymentText.toDoubleOrNull()
            if (downpayment == null || downpayment < 0.0 || downpayment > poAmount) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.ERROR,
                    "Invalid Downpayment",
                    "Downpayment must be between 0.00 and PO Total Amount (${ProcureSyncCalculator.formatPhp(poAmount)})."
                )
                return@setOnClickListener
            }

            val normalizedStatus = supplierStatus.lowercase(java.util.Locale.US)
            val isFirstTime = normalizedStatus.contains("first") || normalizedStatus.contains("new")
            val isExisting = normalizedStatus.contains("existing")

            if (!isFirstTime && !isExisting) {
                applyOutputBoxStyle(
                    llRfpOutputBox,
                    tvRfpOutputTitle,
                    tvRfpOutput,
                    OutputState.ERROR,
                    "Unrecognized Supplier Status",
                    "Enter \"Existing Supplier\" or \"First-Time Supplier\" (or use the quick-select buttons)."
                )
                return@setOnClickListener
            }

            val result = ProcureSyncCalculator.calculateRfpSchedule(
                awardDate = awardDate,
                requestedCreditDays = requestedCreditDays,
                isFirstTimeSupplier = isFirstTime,
                poAmount = poAmount,
                downpayment = downpayment
            )

            val record = RfpRecord(
                poNumber = poNumber,
                awardDate = awardDate,
                dueDate = result.dueDate,
                supplierStatus = if (isFirstTime) "First-Time Supplier" else "Existing Supplier",
                requestedCreditDays = requestedCreditDays,
                effectiveCreditDays = result.effectiveCreditDays,
                isFirstPurchaseLockApplied = result.isFirstPurchaseLockApplied,
                poAmount = poAmount,
                downpayment = downpayment,
                netPayable = result.netPayable
            )
            rfpRecords.add(record)
            updateSequencePreviews()

            val lockNote = if (result.isFirstPurchaseLockApplied) {
                "FR-09 First-Purchase Lock Applied: 0 credit days (Payment First — Due Immediately Before Delivery)."
            } else {
                "Credit Term Applied: ${result.effectiveCreditDays} days from Award Date."
            }

            val state = if (result.isFirstPurchaseLockApplied && requestedCreditDays > 0) {
                OutputState.WARNING
            } else {
                OutputState.SUCCESS
            }

            applyOutputBoxStyle(
                llRfpOutputBox,
                tvRfpOutputTitle,
                tvRfpOutput,
                state,
                "RFP Generated · Ref $poNumber",
                "PO / RFP Reference: $poNumber\n" +
                    "Supplier Status: ${record.supplierStatus}\n" +
                    "Award Date: $awardDate\n" +
                    "Payment Due Date: ${result.dueDate}\n" +
                    "Policy: $lockNote\n" +
                    "PO Total: ${ProcureSyncCalculator.formatPhp(poAmount)}\n" +
                    "Downpayment: ${ProcureSyncCalculator.formatPhp(downpayment)}\n" +
                    "Net RFP Payable: ${ProcureSyncCalculator.formatPhp(result.netPayable)}"
            )
        }

        btnClearRfp.setOnClickListener {
            etRfpPoNumber.text.clear()
            etRfpAwardDate.setText(dateFormat.format(Calendar.getInstance().time))
            etRfpSupplierStatus.text.clear()
            etRfpCreditDays.text.clear()
            etRfpPoAmount.text.clear()
            etRfpDownpayment.setText("0.00")
            applyOutputBoxStyle(
                llRfpOutputBox,
                tvRfpOutputTitle,
                tvRfpOutput,
                OutputState.NEUTRAL,
                "RFP Payment Schedule Output",
                "Enter PO reference, award date, supplier status, credit days, and amount, then tap Compute Due Date & Generate RFP."
            )
        }
    }

    // =========================================================================
    // SHARED UI & HEADER HELPERS (Reusable across Features 1, 2, and 3)
    // =========================================================================

    enum class OutputState {
        NEUTRAL,
        SUCCESS,
        WARNING,
        ERROR
    }

    /**
     * Reusable helper to style any feature's output panel using PROCURE-SYNC DESIGN.md status tokens.
     */
    fun applyOutputBoxStyle(
        box: LinearLayout,
        titleView: TextView,
        bodyView: TextView,
        state: OutputState,
        title: String,
        message: String
    ) {
        val (bgRes, titleColorRes, bodyColorRes) = when (state) {
            OutputState.NEUTRAL -> Triple(
                R.drawable.bg_ps_output,
                R.color.ps_text,
                R.color.ps_text_muted
            )
            OutputState.SUCCESS -> Triple(
                R.drawable.bg_ps_output_success,
                R.color.ps_success_text,
                R.color.ps_text
            )
            OutputState.WARNING -> Triple(
                R.drawable.bg_ps_output_warning,
                R.color.ps_brand_orange_edge,
                R.color.ps_text
            )
            OutputState.ERROR -> Triple(
                R.drawable.bg_ps_output_error,
                R.color.ps_danger_text,
                R.color.ps_danger_text
            )
        }

        box.setBackgroundResource(bgRes)
        titleView.setTextColor(ContextCompat.getColor(this, titleColorRes))
        bodyView.setTextColor(ContextCompat.getColor(this, bodyColorRes))
        titleView.text = title
        bodyView.text = message
    }

    private fun updateSequencePreviews() {
        tvSessionStats.text = "MRFs: ${mrfRecords.size} · POs: ${poRecords.size} · RFPs: ${rfpRecords.size}"
        tvNextMrfPreview.text = "Next: ${ProcureSyncCalculator.formatMrfNumber(currentYear, nextMrfSequence)}"
        tvNextPoPreview.text = "Next: ${ProcureSyncCalculator.formatPoNumber(currentYear, currentMonth, nextPoMonthlySequence)}"
    }
}
