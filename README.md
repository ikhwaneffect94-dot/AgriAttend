# AgriAttend Android v1.8.0 — SIMKOPDES Companion

AgriAttend keeps its existing AgriConnect HRIS features and replaces the experimental Lark screen with a SIMKOPDES companion workspace.

## SIMKOPDES module

- Opens the official SIMKOPDES Mobile Android application when installed, or its Google Play listing when it is not installed.
- Provides a link to the official SIMKOPDES portal.
- Helps prepare daily attendance evidence: real device timestamp, current GPS coordinates, selfie/photo, cooperative name, activity logbook, and the name of the cooperative officer who signed the logbook.
- Stores local evidence drafts encrypted with Android Keystore-backed AES-GCM encryption.
- Provides a separate backdate/correction request draft with the reported event date/time, reason, cooperative, and optional supporting evidence.
- Clearly labels local drafts as not yet submitted to SIMKOPDES. It does not change official attendance records.

## Backdate policy / evidence boundary

The 2026 Business Assistant implementation guideline (Juklak BA KDKMP No. 1 Tahun 2026, printed pages 20–21 and 32) describes daily attendance with a selfie at the assisted cooperative, geotagging for the actual location and time, and a daily logbook signed by a cooperative administrator/supervisor. Where the network is unavailable due to a blank spot, the SIMKOPDES application stores the photo, time, location, documentation, and signed manual logbook locally and synchronizes the records automatically after connectivity returns.

The guideline material reviewed does not establish a general right or public API for arbitrary manual date editing/backdating. Therefore AgriAttend only prepares a local correction request for genuinely missed/incorrect records. It does not submit a false punch, edit the device capture timestamp, spoof GPS, or mark a draft as an official SIMKOPDES attendance.

## Login and API boundary

- Login is performed in the official SIMKOPDES Mobile app or official portal. AgriAttend does not collect or store SIMKOPDES credentials.
- Existing `SimkopdesPublicApi.java` remains a read-only client for public/cooperative Verval data; its Bearer token integration is not assumed to authorize attendance writes.
- Direct attendance posting is not activated because no tenant-approved attendance write API/schema or official correction/backdate procedure has been confirmed.
- To submit official attendance, open SIMKOPDES Mobile and complete its supported workflow. To correct a missed record, use the officially approved administrator/Dinas procedure with the supporting evidence.

## Build

- Version: 1.8.0
- Package: existing AgriAttend Android package
- CI: JavaScript syntax validation and Android debug APK build.
