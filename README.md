# CabShare V2 — Open Community Cab Sharing & Fare Splitting

CabShare V2 transforms CabShare from a single-campus tool into a general-purpose, India-first cab-sharing Android app built on a **\$0 / zero-credit-card architecture** (Firebase Spark + Firebase Realtime Database + Cloudflare Workers Free + LocationIQ Free).

---

## Architecture Highlights (V2 Base Repo)

- **Detached App ID:** `in.cabshare.app` (completely detached from v1 `cabshare-dev` and MSAL).
- **Authentication:** Firebase Authentication (Google Sign-In via Credential Manager + Email/Password), keyed by immutable `uid`.
- **Locations & Matching:** Custom 1-to-1 `PlaceLocation` (with `waypoints` and `encodedPolyline` seeded for Phase 2 multi-stop routing), powered by LocationIQ Free Autocomplete (5,000 req/day) + GPS + Geohash bounding queries.
- **Hybrid Discovery & Rooms:** Open Nearby Rides + Public Community Rooms + Passcode-Protected Private Rooms (`roomSecrets` validated server-side via Firestore Rules `get()`).
- **Unified Rides & Query-Time History:** Single `rides` collection (`dateTime >= now` vs `< now`) replaces client-side `RideCleanupWorker` and `rideHistory` duplication.
- **Low-Cost Chat:** Firebase Realtime Database (`/rideChats/{rideId}/messages`) connected **only** inside `ChatScreen` (`goOnline`/`goOffline`) to respect Spark's 100 concurrent connection cap.
- **Background Push Notifications (\$0):** [`cloudflare-worker/`](cloudflare-worker/README.md) dispatches FCM HTTP v1 pushes (100k req/day free, no credit card).
- **Fare Splitting:** In-ride Splitwise expenses & debt simplification in `INR` paise + UPI `upi://pay` deep-link settlements.

---

## Local Setup (For All 3 Teammates)

1. **Clone & Check Out `develop`:**
   ```powershell
   git clone https://github.com/arbitcoper/CabShare.git
   cd CabShare
   git checkout develop
   ```
2. **Add Firebase Config (`app/google-services.json`, gitignored):**
   - Ask the project lead to add your debug SHA-1 & SHA-256 to the Firebase Console project:
     ```powershell
     keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
     ```
   - Download `google-services.json` from Firebase Console and place it at `app/google-services.json` (template at [`app/google-services.json.template`](app/google-services.json.template)).
3. **Configure `local.properties`:**
   - Copy values from [`local.properties.example`](local.properties.example) into `local.properties` (`LOCATIONIQ_API_KEY`, `PUSH_WORKER_URL`, `GOOGLE_WEB_CLIENT_ID`).
4. **Update `.firebaserc` (Lead only):**
   - Replace `REPLACE_WITH_YOUR_FIREBASE_PROJECT_ID` in [`.firebaserc`](.firebaserc) with the new Firebase project ID.
5. **Sync & Run:** Open in Android Studio, sync Gradle (uses Gradle `8.11.1` + JDK 17), and run.

---

## Git Workflow & Team of 3 Individual Scopes

- **`main`**: Protected milestone branch (PRs only from `develop`).
- **`develop`**: Active integration branch.
- **Feature branches**: Each teammate creates short-lived branches off `develop` (`feat/dev1-...`, `feat/dev2-...`, `feat/dev3-...`) and opens PRs into `develop` every 2–4 days.

### Developer 1 (Lead — Auth, RTDB Chat, Split Engine & Notifications)
- **Phase 1 (`feat/dev1-auth-fcm`):** Complete Google Credential Manager + Email/Password in `AuthService` / `AuthRepository`, revamp `LoginScreen` & `UserProfileScreen` (remove `rollNumber`, add private `upiId`), add `POST_NOTIFICATIONS` runtime prompt + `CabShareFirebaseMessagingService` `uid` token sync.
- **Phase 2 (`feat/dev1-rtdb-chat`):** Implement `V2ChatRepository` over RTDB (`/rideChats/{rideId}/messages`, `.limitToLast(50)`, `goOnline`/`goOffline` lifecycle) + `Alerts` screen (`users/{uid}/notifications`).
- **Phase 3 (`feat/dev1-splitwise`):** Implement `ExpenseRepository` + Add Expense UI + `DebtSimplifier` balances + `upi://pay` deep link & settlement confirmation.

### Developer 2 (Backend — Repositories, Security Rules, Cloudflare Worker & QA)
- **Phase 1 (`feat/dev2-rides-firestore`):** Implement `V2RideRepository` (unified `rides`, `participantUids`, `joinRequests` subcollection, Firestore Transactions for accept/leave) and test [`firestore.rules`](firestore.rules) + [`firestore.indexes.json`](firestore.indexes.json) in Firebase Emulator Suite.
- **Phase 2 (`feat/dev2-rooms-worker`):** Implement `RoomRepository` (public/private rooms, salted SHA-256 `roomSecrets`, join by code/passcode), deploy [`cloudflare-worker/`](cloudflare-worker/README.md) with `FIREBASE_SERVICE_ACCOUNT_JSON` secret, and deploy [`database.rules.json`](database.rules.json).
- **Phase 3 (`feat/dev2-appcheck-qa`):** Verify Firebase App Check (Play Integrity + debug tokens), write Firestore/RTDB rule emulator tests, and audit session read counts (<40 reads/session).

### Developer 3 (UI/UX — Location Search, Explore, Rooms & Navigation Shell)
- **Phase 1 (`feat/dev3-explore-rides-ui`):** Implement `LocationSearchRepository` (LocationIQ Autocomplete + 400ms debounce + LRU cache + `FusedLocationProvider` + `GeohashUtil`), build 4-tab bottom navigation shell (`Explore`, `Rooms`, `My Rides`, `Alerts`), revamp **Create Ride** (1-to-1 custom origin/dest + optional Train/Flight tag), **Explore** nearby rides, and **My Rides** (Upcoming | Past).
- **Phase 2 (`feat/dev3-rooms-ui`):** Build **Rooms** tab (Nearby Public Rooms by geohash, Joined Rooms, Create Room modal, Join by Code + Passcode dialog, Room Rides feed).
- **Phase 3 (`feat/dev3-polish-deeplinks`):** Add shareable deep links for Rooms/Rides, dark mode & empty/error states, and verify R8 (`minifyEnabled true`) release builds.
