# Samyuktha Yoga Studio — Android App

*Realign, transform and thrive*

Native Android studio management application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Cloud Firestore**.

## Core Capabilities

- **Instant Studio Workspace & Role Switching:** Direct studio entry with real-time workspace switching between `ADMIN`, `MANAGER`, and `MEMBER` views.
- **Dashboard & Analytics:** Active member count, upcoming renewals, daily check-in trends, lead pipeline funnel, and estimated recurring revenue.
- **Attendance Tracking:** Manual and past-date member/visitor check-ins, daily attendance logs, and milestone streak tracking.
- **Membership Management:** Member directory with search/status filters, tile/grid/list views, direct camera photo capture + gallery picker, renewal workflows, pause/resume controls, and trial lead conversion.
- **Trial Booking & Pass Generation:** Multi-step Whitefield studio trial booking (`₹199` adjustable toward membership), batch & mat selection, QR trial pass generation, lead status pipeline, and timestamped follow-up notes.
- **Packages, Classes & Schedule:** Studio plan management, class capacities, weekly timetables, and studio settings synced in real time via Cloud Firestore.

## Cloud Architecture & Security

- **Database:** Named Cloud Firestore instance configured in `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`).
- **Schema & Rules:** Studio data is scoped under `/studios/samyuktha_studio_default` and protected by Firestore Security Rules (`firestore.rules`) enforcing workspace path scoping, immutable audit timestamps, and strict field/type validation.
- **Local Testing:**
  - Tier 1 Rules Tests: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
  - Tier 2 Robolectric Emulator Tests: `gradle :app:testDebugUnitTest --tests '*Rule*'`
  - Build APK: `gradle assembleDebug`