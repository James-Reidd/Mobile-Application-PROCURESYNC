# PROCURE-SYNC Mobile Prototype — Documentation Draft (DIT 3-7)

> Use this draft to compile `GroupXX_ProcureSync_Documentation.pdf` after capturing the 9 required screenshots on the Android Emulator or physical Android device.

---

## 1. Cover Page Details
- **Subject:** Final Examination in Mobile Application Development
- **Approved Capstone System:** PROCURE-SYNC: Materials Requisition and Procurement Workflow Management System for Team Global Facility Solutions, Inc. (TGFSi)
- **Section:** DIT 3-7
- **Group Number:** `Group XX` *(fill in)*
- **Members:** *(fill in)*
- **Instructor:** *(fill in)*

---

## 2. Application Overview
**PROCURE-SYNC Mobile** is a single-screen Android prototype built in **Kotlin** and **XML** (`LinearLayout`, `TextView`, `EditText`, `Button`) following the **Input–Process–Output (IPO)** model. It translates three core procurement workflow modules of TGFSi's approved Capstone System—Material Requisition (M2), Award Costing & Purchase Order Generation (M3/M4), and Request for Payment Scheduling (M5)—into functional mobile components.

**Intended Users:** TGFSi Requesters, Procurement Officers, and Finance/Accounting Staff.

---

## 3. Implemented Functional Features

1. **Feature 1 — Material Request (MRF) & Stock Screening (Module M2)**
   - **Capstone Alignment:** `FR-29`, `FR-30`, `FR-31`, `TC-F01`, `TC-F02`, `TC-V01`
   - **Relevance:** Digitizes material requisition intake, validates quantity > 0, generates sequential `MRF-YYYY-NNNN` numbers, and automatically routes `Out of Stock` items to a linked `PR-YYYY-NNNN` Purchase Request.

2. **Feature 2 — Award Costing, 12% VAT & PO Generator (Modules M3 & M4)**
   - **Capstone Alignment:** `FR-11`, `FR-13`, `FR-24`, `TC-F03`, `TC-F04`, `TC-F05`, `TC-F06`
   - **Relevance:** Enforces TGFSi's Three-Quotation Rule (`quoteCount >= 3`, or requires an exception reason), computes exact `BigDecimal` 12% VAT decomposition (`Gross / 1.12` and `Gross - Net`), and generates sequential `PYYYY-MMNN` Purchase Order numbers.

3. **Feature 3 — RFP Payment Due Date & Credit-Term Calculator (Module M5)**
   - **Capstone Alignment:** `PP-13`, `FR-09`, `FR-15`, `TC-F07`
   - **Relevance:** Computes Request for Payment (RFP) due dates from supplier credit terms (`0`, `15`, or `30` days), enforces the First-Purchase Payment-First Lock (`0` days for First-Time Suppliers), and calculates `Net RFP Payable = PO Total - Downpayment`.

---

## 4. Input–Process–Output (IPO) Table

| Feature | Input | Process | Output |
| :--- | :--- | :--- | :--- |
| **1. MRF Intake & Stock Screening** | Requester Name, Department, Project/Site, Item Description, Quantity, Unit, Stock Status (`Out of Stock` / `In Stock`) | Validate non-empty fields and `quantity > 0`; generate `MRF-YYYY-NNNN`; if `Out of Stock`, generate linked `PR-YYYY-NNNN` and route to 3-Quote Sourcing; else route to Warehouse Issue | Dynamic status-tinted MRF summary card + updated `MRFs` counter |
| **2. PO Award Costing & 12% VAT** | Supplier Name, Item Summary, Quantity, VAT-Inclusive Unit Price, Shipping Cost, Quotes Count, Exception Reason | Enforce 3-Quote Rule (`quoteCount < 3` requires exception reason); compute `Items Subtotal`, `Gross Total`, `Net of VAT = Gross / 1.12`, `12% VAT = Gross - Net`; generate `PYYYY-MMNN` | Dynamic PO & VAT breakdown card + updated `POs` counter + `latestPoRecord` |
| **3. RFP Due Date & Credit-Term** | PO/RFP Reference No., Award Date (`YYYY-MM-DD`), Supplier Status (`Existing` / `First-Time`), Credit Days (`0`/`15`/`30`), PO Total, Downpayment | Validate ISO date, credit days, and `0 <= downpayment <= PO Total`; lock First-Time Suppliers to `0` credit days (`FR-09`); add effective credit days to Award Date; compute `Net Payable = PO Total - Downpayment` | Dynamic RFP schedule card with Payment Due Date, Policy Note, and Net Payable + updated `RFPs` counter |

---

## 5. 9-Screenshot Capture Guide (For Turn 3)
Capture 3 screenshots per feature (**Initial UI**, **Actual Input**, **Generated Output**):
- **Feature 1 Sample:** Requester `Juan Dela Cruz`, Dept `Operations`, Site `Makati Tower`, Item `LED Panel 40W`, Qty `25`, Unit `pcs`, Status `Out of Stock`.
- **Feature 2 Sample:** Supplier `ABC Electrical`, Item `LED Panel 40W`, Qty `1`, Unit Price `38375.00`, Shipping `0.00`, Quotes `3`.
- **Feature 3 Sample:** Tap `Autofill from Latest Generated PO`, Status `Existing Supplier`, Credit Days `30`, Downpayment `8375.00` (shows `Net RFP Payable: PHP 30,000.00`).

---

## 6. Individual Member Contributions
- **Developer 1:** Project setup, PROCURE-SYNC XML theme/drawables, Feature 1 (MRF), Feature 2 (PO & 12% VAT), initial unit tests.
- **Developer 2 (Mark):** Feature 3 (RFP Payment Due Date & Credit-Term Calculator) XML/Kotlin/unit tests, `DOCUMENTATION_DRAFT.md`, Turn 3 handoff.

---

## 7. References and Acknowledgments
- Approved TGFSi PROCURE-SYNC Capstone Manuscript (`FR-09`, `FR-11`, `FR-13`, `FR-15`, `FR-24`, `FR-29`–`FR-31`, `PP-13`, `TC-F01`–`TC-F07`).
- Android Developers Documentation (`LinearLayout`, `EditText`, `Button`, `TextView`, `SimpleDateFormat`, `Calendar`).
