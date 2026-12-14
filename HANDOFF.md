# PROCURE-SYNC Android Prototype — Co-Developer Handoff Guide

**Approved Capstone System:** PROCURE-SYNC: Materials Requisition and Procurement Workflow Management System for Team Global Facility Solutions, Inc. (TGFSi)  
**Section:** DIT 3-7  
**Project Folder:** `ProcureSyncMobile`  
**Package Name:** `com.tgfsi.procuresync`

---

## 1. Exam Rules & Guardrails (Read Before Editing!)

We are implementing **Option A (Strict Final Exam PDF Scope)**. To score **100/100** on the rubric and avoid unnecessary complexity during the 10-minute defense, strictly follow these rules:

- **REQUIRED by Rubric:**
  - Single-screen XML layout using **`LinearLayout`**, **`TextView`**, **`EditText`**, **`Button`** (and optional `ImageView` already used for the official logo).
  - Meaningful camelCase **Component IDs** (`et...`, `btn...`, `tv...`, `ll...`).
  - Explicit **`findViewById()`** in `MainActivity.kt` (do **NOT** enable ViewBinding or Jetpack Compose).
  - Explicit **`setOnClickListener { ... }`** on all buttons.
  - Real **Input → Process → Output (IPO)** Kotlin logic (never display hardcoded outputs).
- **NOT Required (Do NOT Add):**
  - No REST API / Retrofit / HTTP calls, no Room/SQLite/Firebase, no multi-Activity navigation or Fragments.
- **`minSdk = 24` Compatibility Tip:**
  - Use `java.util.Calendar` and `java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)` (with `isLenient = false`) for date parsing/addition instead of `java.time.LocalDate` (which requires API 26+).

---

## 2. What Was Accomplished in Turn 1 (Developer 1)

### A. Project Scaffolding & Official Web Branding
- Created the Android Studio project (`AGP 9.4.0`, `Gradle 9.6.0`, `compileSdk 37`, `minSdk 24`, `targetSdk 37`).
- Ported the exact **PROCURE-SYNC Web Design System (`DESIGN.md`)** into Android XML:
  - `app/src/main/res/values/colors.xml`: Official tokens (`#FE7F01` brand orange, `#D96C00` button edge, `#F5F5F3` warm stone ground, `#FFFFFF` card surface, `#FAFAF9` sunken output box, `#E3E3E0` / `#C9C9C5` hairline borders, `#141414` text, plus green/orange/red status fills).
  - `app/src/main/res/drawable/`:
    - `@drawable/procuresync_logo` & `@drawable/procuresync_icon` (official assets from the web repo)
    - `@drawable/bg_ps_panel` (`8dp` white card with `1dp` `#E3E3E0` border)
    - `@drawable/bg_ps_input` (`6dp` white input with `#C9C9C5` border & `#036BBC` focus border)
    - `@drawable/bg_ps_btn_primary` (`6dp` `#FE7F01` orange fill, `#D96C00` border, black bold text)
    - `@drawable/bg_ps_btn_secondary` (`6dp` `#FFFFFF` fill, `#C9C9C5` border)
    - `@drawable/bg_ps_output`, `bg_ps_output_success`, `bg_ps_output_warning`, `bg_ps_output_error`
    - `@drawable/bg_ps_pill_orange`, `bg_ps_pill_neutral`, `bg_ps_pill_yellow`
- Built the sticky top brand header in `activity_main.xml` with the official PROCURE-SYNC logo, live session record counter (`tvSessionStats`), and workflow stepper (`MRF → PR → Quotes & PO → RFP → Delivered`).

### B. Feature 1 Completed: Material Request (MRF) & Stock Screening (Module M2)
- **Capstone Alignment:** `FR-29`, `FR-30`, `FR-31`, `TC-F01`, `TC-F02`, `TC-V01`.
- **Inputs:** Requester Name, Department, Project/Site, Item Description, Quantity, Unit, and Admin Stock Verification Result (`Out of Stock` / `In Stock`, typed or quick-selected via buttons).
- **Processing:** Validates non-empty inputs & `quantity > 0`; generates sequential `MRF-YYYY-NNNN` codes; if `Out of Stock`, auto-generates linked `PR-YYYY-NNNN` and routes to Employee PR E-Signing & 3-Quote Sourcing; if `In Stock`, routes to Warehouse Issue / Request Closed.
- **Output:** Dynamic status-tinted MRF summary card + live session counter update.

### C. Feature 2 Completed: Award Costing, 12% VAT & PO Generator (Modules M3 & M4)
- **Capstone Alignment:** `FR-11`, `FR-13`, `FR-24`, `TC-F03`, `TC-F04`, `TC-F05`, `TC-F06`.
- **Inputs:** Awarded Supplier Name, Awarded Item Summary, Quantity, VAT-Inclusive Unit Price (PHP), Shipping/Other Cost (PHP), Supplier Quotes Count, and Award Note / Exception Reason.
- **Processing:**
  - Enforces TGFSi's **Three-Quotation Rule (`FR-11` / `TC-F05`)**: blocks award if `quoteCount < 3` without an exception reason; logs exception if reason is provided.
  - Computes exact `BigDecimal` 12% VAT decomposition matching **Manuscript Figure 10** (`Items Subtotal`, `Gross Total`, `Net of VAT = Gross / 1.12`, `12% VAT = Gross - Net`).
  - Generates sequential `PYYYY-MMNN` PO numbers (e.g., `P2026-1201`) and exposes `latestPoRecord` in `MainActivity.kt`.
- **Unit Tests:** Added `app/src/test/java/com/tgfsi/procuresync/ProcurementLogicTest.kt` verifying MRF/PR/PO numbering and exact centavo VAT math.

---

## 3. Turn 2 Assignment (Co-Developer): Implement Feature 3

Your task in Turn 2 is to implement **Feature 3: RFP Payment Due Date & Credit-Term Calculator** inside the prepared Card 3 slot (`llFeature3Card`).

### A. Capstone Business Rules to Implement (`PP-13`, `FR-09`, `FR-15`, `TC-F07`)
1. **Pain Point `PP-13` & `FR-15`:** In TGFSi, Request for Payment (RFP) carries the PO number as its reference and computes its payment due date from the supplier's credit term (`0`, `15`, or `30` days added to the PO/Award Date).
2. **First-Purchase Payment-First Lock (`FR-09` / `BN-06`):** Every **first-time / new supplier** purchase is locked to **Payment First (`0` credit days — Due Immediately Before Delivery)** regardless of requested credit days!
3. **Balance Payable Calculation:** `Net RFP Payable = PO Total Amount - Downpayment` (rejects downpayment `< 0` or `> PO Total Amount`).

### B. Recommended Input–Process–Output (IPO) & Component IDs

Replace `llFeature3HandoffBanner` inside `llFeature3Card` in `app/src/main/res/layout/activity_main.xml` with:

| Component | Recommended ID | Purpose | Style Drawable |
| :--- | :--- | :--- | :--- |
| `Button` *(optional helper)* | `btnRfpAutofillPo` | Copies `poNumber` & `grossTotal` from `latestPoRecord` (if a PO was generated in Feature 2) | `@drawable/bg_ps_btn_secondary` |
| `EditText` | `etRfpPoNumber` | PO / RFP Reference No. (e.g., `P2026-1201`) | `@drawable/bg_ps_input` |
| `EditText` | `etRfpAwardDate` | PO / Award Start Date in `YYYY-MM-DD` (default to today's date) | `@drawable/bg_ps_input` |
| `EditText` | `etRfpCreditDays` | Supplier Credit Term Days (`0`, `15`, or `30`) | `@drawable/bg_ps_input` |
| `EditText` | `etRfpSupplierStatus` | `"Existing Supplier"` or `"First-Time Supplier"` (plus quick-select buttons `btnRfpSetExisting` & `btnRfpSetFirstTime` like Feature 1!) | `@drawable/bg_ps_input` |
| `EditText` | `etRfpPoAmount` | PO Total Amount in PHP (`inputType="numberDecimal"`) | `@drawable/bg_ps_input` |
| `EditText` | `etRfpDownpayment` | Downpayment / Partial Paid in PHP (default `"0.00"`) | `@drawable/bg_ps_input` |
| `Button` | `btnCalculateRfp` | Primary action: `"Compute Due Date & Generate RFP"` | `@drawable/bg_ps_btn_primary` |
| `Button` | `btnClearRfp` | Secondary action: `"Clear"` | `@drawable/bg_ps_btn_secondary` |
| `LinearLayout` | `llRfpOutputBox` | Output container | `@drawable/bg_ps_output` |
| `TextView` | `tvRfpOutputTitle` | Bold output title | — |
| `TextView` | `tvRfpOutput` | Dynamic RFP summary text | — |

### C. Exact Files for Co-Developer to Edit
1. **`app/src/main/res/layout/activity_main.xml`**
   - Locate `llFeature3Card` (around the `TODO (Co-Developer - Turn 2 XML Implementation)` comment) and replace `llFeature3HandoffBanner` with the inputs, buttons, and output box above.
   - Change the yellow pill badge text in Card 3 from `"MODULE M5 · CO-DEV HANDOFF"` to `"MODULE M5 · FR-09 / FR-15"` using `@drawable/bg_ps_pill_orange`.
2. **`app/src/main/java/com/tgfsi/procuresync/ProcurementModels.kt`**
   - Add `data class RfpRecord(...)` and pure helper functions in `ProcureSyncCalculator` for strict `YYYY-MM-DD` date validation and adding credit days via `Calendar.add(Calendar.DAY_OF_MONTH, effectiveDays)`.
3. **`app/src/main/java/com/tgfsi/procuresync/MainActivity.kt`**
   - Add `private val rfpRecords = mutableListOf<RfpRecord>()`.
   - Implement `bindFeature3Views()` and `setupFeature3RfpCalculator()`.
   - Reuse `applyOutputBoxStyle(...)` and `ProcureSyncCalculator.formatPhp(...)` already provided in `MainActivity.kt`!
   - Update `updateSequencePreviews()` so `tvSessionStats` displays `"MRFs: ${mrfRecords.size} · POs: ${poRecords.size} · RFPs: ${rfpRecords.size}"`.
4. **`app/src/test/java/com/tgfsi/procuresync/ProcurementLogicTest.kt`**
   - Add a unit test verifying `TC-F07` (30-day supplier due date addition) and `FR-09` (first-time supplier locked to 0 days / Payment First).

---

## 4. Quick Prompt (If Co-Developer Uses an AI Coding Assistant)

> *"Read `HANDOFF.md`, `app/src/main/res/layout/activity_main.xml`, `app/src/main/java/com/tgfsi/procuresync/MainActivity.kt`, and `ProcurementModels.kt`. Implement Turn 2 (Feature 3: RFP Payment Due Date & Credit-Term Calculator) following every exam rule, drawable style, component ID, and `minSdk = 24` guideline in `HANDOFF.md`, then run `./gradlew assembleDebug testDebugUnitTest` and update `HANDOFF.md` with Turn 2 accomplishments for Turn 3."*

---

## 5. Turn 2 Accomplishments (Co-Developer)
- **Feature 3 Implemented (`activity_main.xml`, `ProcurementModels.kt`, `MainActivity.kt`):**
  - Replaced `llFeature3HandoffBanner` inside `llFeature3Card` with the full **RFP Payment Due Date & Credit-Term Calculator** UI (`btnRfpAutofillPo`, `etRfpPoNumber`, `etRfpAwardDate`, `etRfpSupplierStatus`, `btnRfpSetExisting`, `btnRfpSetFirstTime`, `etRfpCreditDays`, `etRfpPoAmount`, `etRfpDownpayment`, `btnCalculateRfp`, `btnClearRfp`, `llRfpOutputBox`, `tvRfpOutputTitle`, `tvRfpOutput`) and updated the Card 3 pill badge to `"MODULE M5 · FR-09 / FR-15"` (`@drawable/bg_ps_pill_orange`).
  - Added `RfpRecord`, `RfpCalculationResult`, `isValidIsoDate`, `addDaysToIsoDate`, and `calculateRfpSchedule` in `ProcureSyncCalculator` using `minSdk 24`-compatible `SimpleDateFormat` and `Calendar`.
  - Wired `bindFeature3Views()` and `setupFeature3RfpCalculator()` in `MainActivity.kt`, enforcing `FR-09` First-Purchase Payment-First Lock (`0` credit days for First-Time Suppliers), `TC-F07` credit-term due date addition (`0`, `15`, or `30` days), and `Net RFP Payable = PO Total - Downpayment`, plus `tvSessionStats` (`MRFs / POs / RFPs`).
  - Added unit tests in `ProcurementLogicTest.kt` for `TC-F07` (30-day supplier due date) and `FR-09` (first-time supplier Payment-First lock).

## 6. Turn 3 Checklist & Production Handoff (Completed!)
- [x] **Open in Android Studio & Configure SDK:** Verified `AGP 9.4.0`, `Gradle 9.6.0`, `compileSdk 37`, `minSdk 24`.
- [x] **Verify Build & Unit Tests:** `./gradlew assembleDebug testDebugUnitTest` passed (`BUILD SUCCESSFUL`, all 5 JUnit tests passing).
- [x] **End-to-End Physical Device Run:** Tested Features 1, 2, and 3 on physical Android device (`RMX3241`) including 1-tap PO autofill from Feature 2 → Feature 3.
- [x] **Capture 9 Required Screenshots:** Captured Initial UI, Actual Input, and Generated Output for Features 1, 2, and 3.
- [x] **Package Deliverables:**
  - `Group04_ProcureSync_Project.zip` (complete Android Studio project)
  - `Group04_ProcureSync_Documentation.pdf` (complete final documentation with Cover Page, Overview, 3 Features, IPO Table, 9 Device Screenshots, Test Results, Member Contributions, References, and Source Code Appendix)

### Ready-to-Paste AI Prompt for Turn 3 (Co-Developer / Teammate)
> *"Read `HANDOFF.md` and `DOCUMENTATION_DRAFT.md`. Turns 1 and 2 are complete (Features 1, 2, and 3 are implemented and unit-tested). Help me verify `./gradlew assembleDebug testDebugUnitTest` in Android Studio, run through the 3 features on the emulator/device to capture the 9 required screenshots, and finalize `GroupXX_ProcureSync_Project.zip` and `GroupXX_ProcureSync_Documentation.pdf`."*
