# AgriAttend Android v1.8.6 — SIMKOPDES Companion

AgriAttend keeps its existing AgriConnect HRIS features and replaces the experimental Lark screen with a SIMKOPDES companion workspace.

## SIMKOPDES module

- Provides a direct link to the official SIMKOPDES web portal. The module does not depend on the cooperative-member Android app.
- Helps prepare daily attendance evidence: real device timestamp, current GPS coordinates, selfie/photo, cooperative name, activity logbook, and the name of the cooperative officer who signed the logbook.
- Stores local evidence drafts encrypted with Android Keystore-backed AES-GCM encryption.
- Provides a delayed offline-evidence / manual-correction flow. JPEG EXIF date and GPS are read before image compression; matching evidence is classified as an offline draft, while incomplete or manually changed metadata is classified as a manual correction draft.
- Clearly labels local drafts as not yet submitted to SIMKOPDES. It does not change official attendance records.

## Backdate policy / evidence boundary

The Juklak BA KDKMP No. 1 Tahun 2026, printed page 20 (and its sample logbook on printed page 32), specifies attendance with a photo at the assisted cooperative, geotagging for the actual location/time, and a daily logbook signed by a cooperative administrator/supervisor. For a geographical blank spot, it describes storing the photo, time, location, supporting documentation, and signed manual logbook locally, then synchronizing after connectivity returns. The user has confirmed that this operating guidance is also the basis for their Manajer KDKMP attendance workflow.

This supports delayed upload of evidence genuinely captured during the activity; it does not itself document an arbitrary edit to a previously submitted server record. AgriAttend therefore separates event time from request creation time, reads original JPEG EXIF date/GPS before compression, and never presents a local draft as an official server record. A manual correction with missing or inconsistent metadata remains a request for authorized review.

## Login and API boundary

- Login is performed through the official SIMKOPDES web portal. AgriAttend does not collect or store SIMKOPDES credentials.
- Existing `SimkopdesPublicApi.java` remains a read-only client for public/cooperative Verval data; its Bearer token integration is not assumed to authorize attendance writes.
- Direct attendance posting is not activated because no tenant-approved attendance write API/schema or official correction/backdate procedure has been confirmed.
- The AgriAttend evidence queue is local-only pending validation of the portal's attendance-write request and accepted event-time fields. The official attendance is considered submitted only after the SIMKOPDES portal/riwayat confirms it. Manual corrections with incomplete EXIF evidence must be reviewed by the authorized SIMKOPDES administrator or Dinas.

## Build

- Version: 1.8.6
- Package: existing AgriAttend Android package
- CI: JavaScript syntax validation and Android debug APK build.


## SIMKOPDES manager sign-in (v1.8.6)

The SIMKOPDES module now has a dedicated **Login Manajer SIMKOPDES** action. It opens the official `https://simkopdes.go.id/masuk` sign-in page in a separate Android WebView Activity that does not expose AgriAttend's JavaScript bridge to the remote portal. Credentials are entered only on the official SIMKOPDES page and are not read or stored by AgriAttend. Use the device Back button to return to the companion app. The official login session is not yet used as an attendance API credential by AgriAttend.


## SIMKOPDES workspace (v1.8.6)

The SIMKOPDES module now offers **Masuk**, **Absen**, and **Bukti / Backdate** navigation. Login and official attendance open in one isolated SIMKOPDES WebView and share its portal session. The remote site has no AgriAttend JavaScript bridge. The **Bukti / Backdate** action returns to the encrypted local evidence and correction forms and scrolls to the backdate section. Official attendance remains submitted through SIMKOPDES itself; a local backdate draft is not represented as a server attendance record.


## Dedicated SIMKOPDES sidebar menu (v1.8.6)

The sidebar exposes three direct entries: **Login SIMKOPDES**, **Absen SIMKOPDES**, and **Bukti / Backdate**. Users no longer need to enter the SIMKOPDES workspace page first to reach these actions.


## Direct mobile SIMKOPDES navigation (v1.8.6)

The bottom navigation includes dedicated **Login SIMKOPDES**, **Absen SIMKOPDES**, and **Bukti / Backdate** shortcuts. These remain visible when the desktop sidebar is hidden on phones.


## UI refresh and SIMKOPDES action fix (v1.8.6)

Fixed collection selectors in route and SIMKOPDES menu active-state updates to prevent a runtime `.forEach is not a function` error. Added a wiring validation step for the three SIMKOPDES actions and refreshed desktop, mobile, dashboard, forms, cards, buttons, and SIMKOPDES workspace styling. The dashboard now displays three SIMKOPDES quick actions.


The v1.8.6 service-worker cache is versioned and takes control immediately after the new app shell is installed, preventing old cached JavaScript and styles from masking the navigation fix.
