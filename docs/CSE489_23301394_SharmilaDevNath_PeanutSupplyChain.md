# CSE489: Project Report
## PEANUT – AGRICULTURAL SUPPLY CHAIN MANAGEMENT APPLICATION (PHASE 2)

- **Student Name:** Sharmila Dev Nath
- **Student ID:** 23301394
- **Email:** sharmila.dev.nath@g.bracu.ac.bd
- **Course:** CSE489

---

## 1. Executive Summary
The Peanut Supply Chain Management Application is an end-to-end enterprise solution connecting farmers, factory staff, transportation drivers, and administrators. Phase 2 extends the foundational Phase 1 architecture by implementing robust modules for **Driver Management**, **Transportation Tracking**, **Weighbridge Delivery Intake**, **Many-to-Many Multi-Field Linking**, **Quality Inspection Management**, **Per-Delivery Payment Settlements**, and **SAP Enterprise Integration Readiness**.

---

## 2. System Architecture & Tech Stack

- **Android Client:** Kotlin, Material Design 3, XML layouts, Retrofit2 for REST networking, OkHttp logging interceptors, Local Session Management.
- **Backend:** PHP 8+ REST API architecture, PDO prepared statements, role-based authorization middleware, JSON responses.
- **Database:** MySQL (XAMPP), InnoDB engine with strict foreign key referential integrity, decimal precision for currency/quantities, and automated schema migration patching.

---

## 3. Core Phase 2 Features Implemented

### 3.1 Driver Fleet Management
- Admin registration and management of driver accounts.
- Storage of driver licenses, contact info, status (`active`, `inactive`), and assigned fleet trucks (`vehicles` table tracking plate number, model, and cargo capacity).
- Dedicated driver dashboard displaying assigned transportation jobs and vehicle profile.

### 3.2 Transportation & Logistics Workflow
- Workflow: **Pending $\rightarrow$ Approved $\rightarrow$ Assigned $\rightarrow$ Picked Up $\rightarrow$ In Transit $\rightarrow$ Delivered** (plus Rejected & Cancelled).
- Farmers and factory staff create transport bookings specifying pickup location, destination factory, expected quantity (kg), and requested pickup date.
- Admins approve requests and assign drivers/vehicles. Drivers confirm pickup and delivery timestamps.

### 3.3 Delivery Management & Multi-Field Linking
- Weighbridge delivery intake recording (`Gross Weight - Tare Weight = Net Weight`) linked to transport requests with unique constraint protection against duplicate confirmations.
- **Many-to-Many Field Linking**: Links a single delivery load across multiple agricultural fields (`delivery_fields` table). Enforces validation that the sum of field-linked quantities equals total delivery net weight.

### 3.4 Quality Inspection Management
- Factory quality testing recording moisture %, aflatoxin (ppb), defect rate %, accepted/rejected quantities, quality grade (`A`, `B`, `C`, `REJECTED`), and inspection notes.
- Automatically transitions delivery status to `inspected`.

### 3.5 Financial Settlements & Payments
- Per-delivery payment tracking supporting gross amount, deductions (seed advances), bonus/penalty adjustments, payment methods, and transaction audit trails (`payment_transactions`) for partial payments.

### 3.6 SAP Synchronization Readiness
- Queue logging table (`sap_sync_logs`) tracking offline and online batch export events for SAP enterprise RFC/REST integration.

---

## 4. Testing & Verification
- **Gradle Build**: Compiled successfully (`app:assembleDebug` passed).
- **API Integration**: Tested all PHP endpoints under XAMPP MySQL. End-to-end workflows verified from farmer transport request to factory delivery, quality testing, and financial payment.

---
*Submitted by Sharmila Dev Nath (ID: 23301394) for CSE489.*
