# Peanut Supply Chain Tracker

A complete coursework project connecting peanut farmers, factory admins, factory staff, and drivers through contracts, fields, season records, transport requests, load intakes, and payment tracking.

## Tech Stack
- **Backend**: Kotlin + Ktor, Exposed ORM, PostgreSQL (with H2 fallback), JWT Authentication, bcrypt password hashing.
- **Android App**: Jetpack Compose, Material 3, MVVM, Hilt, Retrofit + kotlinx.serialization, Coil, DataStore, Firebase Cloud Messaging.

---

## Setup & Running Instructions

### 1. Backend (`:backend`)
1. Ensure Java 17 or 21 is installed.
2. Run PostgreSQL via Docker Compose (optional, H2 fallback is available out-of-the-box):
   ```bash
   cd backend
   docker-compose up -d
   ```
3. Run the Ktor backend server:
   ```bash
   ./gradlew :backend:run
   ```
   The backend server starts at `http://localhost:8080/`.

### 2. Android App (`:app`)
1. Open the project in Android Studio (Hedgehog or newer).
2. Configure Firebase in the app (`google-services.json` placed in `app/`).
3. Run the app on an Android Emulator. The Retrofit base URL is pre-configured to `http://10.0.2.2:8080/` to target the host machine's backend server.

---

## Manual Test Cases Per Role

### 1. Farmer (`FARMER`)
- **Sign Up / Login**: Register as a new Farmer.
- **Contracts**: View active contracts, accept/decline pending invitations, request renewal when expiring soon, find new available contracts and request to join.
- **Fields**: Add a new field with GPS location (current location or manual coordinates) and a photo. Toggle active state and view fields in Google Maps. Claim available unassigned fields.
- **Records**: Select a field and log **Planting**, **Chemical**, and **Water** records. View season summary totals.
- **Transport**: Submit transport requests for fields and track status updates (`PENDING` -> `APPROVED` -> `INCOMING` -> `COMPLETED`).
- **Payments**: View payments received (with status "Received") and submit money requests (`CHEMICAL` or `WATER`).

### 2. Factory Admin (`ADMIN`)
- **Contracts**: Create new contracts, view farmer counts, inspect farmers, invite farmers (multi-select), approve/decline join and renewal requests.
- **Farmers**: Inspect accepted contract farmers, view their fields and season records, and **Export CSV Report**.
- **Staff**: Manage staff join requests (Accept/Decline) and view staff profiles and entered loads.
- **Transport**: Filter transport requests by status, approve requests by picking an available driver, or reject requests.
- **Payments & Ratings**: Create payments for farmers, staff, or drivers; approve/reject money requests; and rate users (1-5 stars) updating their rating averages.

### 3. Factory Staff (`STAFF`)
- **Factory**: View current factory membership, request to join available factories, and leave factory.
- **Loads**: View incoming deliveries to receive, request more load transport, and record load intakes (`weight`, `moisture`, `grade A/B/C`, linked fields).

### 4. Driver (`DRIVER`)
- **Transport**: View assigned delivery tasks, **Accept** or **Decline** (which returns request to pending), and mark deliveries as **Delivered** (`COMPLETED`).
- **Payment**: View payment and earnings history.

---

## Known Limitations
1. Payments are records tracking status only; no real financial transactions occur.
2. Offline persistence is excluded; active network connectivity to the backend is required.
3. Push notifications require Firebase Cloud Messaging credentials (`google-services.json`) configured on a physical device or Google Play Services enabled emulator.
