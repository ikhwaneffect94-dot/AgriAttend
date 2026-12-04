# SIMKOPDES attendance and correction workflow — AgriAttend 1.8.0

## Officially documented daily presensi

The 2026 Petunjuk Pelaksanaan Business Assistant KDKMP, Nomor 1 Tahun 2026, printed pages 20–21 states:
- BA performs attendance every working day through SIMKOPDES.
- Upload a selfie taken during assistance at the cooperative or a clear photo at the assisted cooperative showing cooperative attributes.
- The selfie is accompanied by geotagging according to the location and time in the application.
- Maintain a daily assistance logbook signed by the cooperative administrator/supervisor.
- In a geographical blank spot, capture the geotagged selfie with the app and upload through SIMKOPDES when internet access is available. Attendance photo, time, location, supporting documentation, and manual signed logbook are stored locally and synchronize automatically once the device reconnects.

References:
- Juklak BA KDKMP No. 1 Tahun 2026, printed pages 20–21 and 32: https://updesa.com/wp-content/uploads/2026/03/Juklak-BA-2026.pdf
- Official SIMKOPDES services page: https://simkopdes.go.id/layanan
- Official Google Play listing: https://play.google.com/store/apps/details?id=id.kop.merahputih.kdmp_mobile_app
- SIMKOPDES terms: https://simkopdes.go.id/syarat-dan-ketentuan

## What has not been verified

The public guideline does not establish:
- A manual arbitrary backdate feature for employees.
- An employee-facing backdate or correction API endpoint.
- An approved third-party API for creating attendance records.
- Whether a local draft created by a third-party companion app can be imported into SIMKOPDES.

The existing AgriAttend `SimkopdesPublicApi.java` is explicitly read-only for public cooperative/Verval data; it is not an attendance-write integration. The separately saved facilitator bearer token is used only by that Verval data lookup and must not be assumed to authorize attendance creation.

## AgriAttend 1.8.0 user journey

### Login
1. Open the SIMKOPDES module in AgriAttend.
2. Select **Login di SIMKOPDES Mobile**. If SIMKOPDES Mobile is installed, Android launches it; otherwise it opens the official Google Play listing.
3. Sign in inside the official SIMKOPDES app with the account issued by the program administrator.
4. Return to AgriAttend for evidence drafts. AgriAttend does not read or copy the official app's login session.

### Daily attendance evidence
1. Confirm the real assisted cooperative.
2. Capture current device time and actual GPS location.
3. Take a real selfie/photo at the cooperative, showing cooperative attributes.
4. Enter the actual assistance activity.
5. Enter the name of the cooperative administrator/supervisor who signed the logbook and confirm that the logbook is genuinely signed.
6. Save a local encrypted evidence draft.
7. Open SIMKOPDES Mobile and perform the official presensi workflow there. The draft is not shown as submitted/recorded.

### Blank spot / delayed synchronization
For official offline attendance, use SIMKOPDES Mobile's documented offline capture and sync behavior. AgriAttend's local evidence draft is a companion record only; it does not claim to sync into the SIMKOPDES server.

### Missed attendance / correction request (backdate)
1. Select the actual event date and time as reported, not the current capture timestamp.
2. Select the cooperative and explain the real reason the record is missing (for example, blank spot, application failure, or other verified technical issue).
3. Attach available contemporaneous supporting evidence (geotagged photo, signed logbook, activity documentation, or outage evidence).
4. Add the name of the cooperative official who can confirm the activity.
5. Save a local encrypted correction-request draft.
6. Submit it through the correction process officially instructed by the SIMKOPDES administrator or relevant Dinas. Approval/record adjustment is not automated by AgriAttend.

The app stores two distinct dates for a correction request:
- `createdAt`: actual time the correction draft was created on the device.
- `eventDateTime`: the past activity date/time being requested, which is a claim to be verified and is never used as the device capture timestamp.

## Technical storage

- Drafts are encrypted with an Android Keystore AES-GCM key and saved to app-private storage.
- Photos are compressed before storage and size-limited.
- Drafts can be deleted by the user from the SIMKOPDES module.
- No SIMKOPDES password, OTP, session cookie, or private token is collected.
