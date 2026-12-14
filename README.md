# PROCURE-SYNC Mobile Prototype (Android · Kotlin + XML)

Android Studio mobile application prototype for **PROCURE-SYNC: Materials Requisition and Procurement Workflow Management System for Team Global Facility Solutions, Inc. (TGFSi)** — **DIT 3-7**.

---

## Quick Start (Co-Developer Setup)

1. **Clone the repository:**
   ```bash
   git clone https://github.com/James-Reidd/Mobile-Application-PROCURESYNC.git
   ```
2. **Open in Android Studio:**
   - Launch Android Studio → **File → Open** → select the cloned `Mobile-Application-PROCURESYNC` folder.
   - Wait for Gradle Sync to finish (`local.properties` will be generated automatically by Android Studio).
3. **Read [`HANDOFF.md`](./HANDOFF.md) before making changes!**
   - Contains all Final Exam rules (`LinearLayout`, `findViewById()`, `setOnClickListener` — no ViewBinding/Compose/REST/DB), the official PROCURE-SYNC `DESIGN.md` drawables/colors, and the full **Turn 2 (Feature 3: RFP Payment Due Date & Credit-Term Calculator)** specification.

---

## Development Progress

- [x] **Turn 1 (Allen):** Project setup (`AGP 9.4.0`, `Gradle 9.6.0`, `minSdk 24`, `compileSdk 37`), official PROCURE-SYNC Web UI theme & logo, **Feature 1 (MRF Intake & Stock Screening)**, **Feature 2 (PO Award Costing, 12% VAT & 3-Quote Rule)**, JUnit tests, and [`HANDOFF.md`](./HANDOFF.md).
- [ ] **Turn 2 (Co-Developer):** Implement **Feature 3 (RFP Payment Due Date & Credit-Term Calculator)** inside `llFeature3Card` (`activity_main.xml`, `ProcurementModels.kt`, `MainActivity.kt`, and `ProcurementLogicTest.kt`) and update `HANDOFF.md`.
- [ ] **Turn 3 (Final Polish & Submission):** End-to-end emulator/device testing, 9 required screenshots, final `GroupXX_AppName_Project.zip`, and `GroupXX_AppName_Documentation.pdf`.
