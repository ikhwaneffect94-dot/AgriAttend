# SIMKOPDES attendance and correction workflow — AgriAttend 1.8.6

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
- SIMKOPDES terms: https://simkopdes.go.id/syarat-dan-ketentuan

## What has not been verified

The public guideline does not establish:
- A manual arbitrary backdate feature for employees.
- An employee-facing backdate or correction API endpoint.
- An approved third-party API for creating attendance records.
- Whether a local draft created by a third-party companion app can be imported into SIMKOPDES.

The existing AgriAttend `SimkopdesPublicApi.java` is explicitly read-only for public cooperative/Verval data; it is not an attendance-write integration. The separately saved facilitator bearer token is used only by that Verval data lookup and must not be assumed to authorize attendance creation.

## AgriAttend 1.8.0 user journey

### Login Manajer KDKMP (v1.8.2)
1. Open the SIMKOPDES module in AgriAttend.
2. Select **Login Manajer SIMKOPDES**. AgriAttend opens the official `https://simkopdes.go.id/masuk` page in a dedicated Android WebView Activity.
3. Enter the Manajer KDKMP account credentials directly on the official SIMKOPDES page. The activity has no AgriAttend JavaScript bridge, so the remote portal cannot call the app's private native functions.
4. **Absen SIMKOPDES** opens the official Manager attendance page in the same isolated WebView as login, sharing the official portal session.
5. **Bukti / Backdate** returns to the local AgriAttend SIMKOPDES companion page and scrolls directly to the offline/correction form. Drafts remain encrypted locally and are not posted as historical server attendance.
6. **Beranda SIMKOPDES** remains available as a separate external browser link.

### Daily attendance evidence
1. Confirm the real assisted cooperative.
2. Capture current device time and actual GPS location.
3. Take a real selfie/photo at the cooperative, showing cooperative attributes.
4. Enter the actual assistance activity.
5. Enter the name of the cooperative administrator/supervisor who signed the logbook and confirm that the logbook is genuinely signed.
6. Save a local encrypted evidence draft.
7. Complete the official presensi through the supported SIMKOPDES web portal workflow. The AgriAttend draft is not shown as submitted/recorded.

### Blank spot / delayed synchronization
The Juklak describes local capture and delayed synchronization for blank-spot conditions. AgriAttend adds a local evidence queue that reads original JPEG EXIF date/GPS and separates event time from request creation time. Since the web portal's actual queued-offline/write contract has not yet been validated, the AgriAttend queue is still a companion evidence record and does not claim to sync automatically into the SIMKOPDES server.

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


## Penelusuran lanjutan akun Manajer KDKMP (4 Desember 2026)

Halaman yang diperiksa pada sesi akun Manajer:
- `https://simkopdes.go.id/pendamping/program-pendamping/absensi`
- Halaman menampilkan menu Absensi, Check In, ringkasan bulanan, riwayat dan ekspor Excel.

Petunjuk teknis tambahan ditemukan pada implementasi pihak ketiga yang dipublikasikan di:
- `https://github.com/vannudin/agrinas-hub/blob/b61b56e3be9438b8996f06eba9593b33252ef631/app/Services/SimkopdesAbsensi.php`
- `https://github.com/vannudin/agrinas-hub/blob/b61b56e3be9438b8996f06eba9593b33252ef631/resources/views/agri/presensi.blade.php`

Implementasi tersebut memetakan rute berikut untuk akun regional facilitator/Manajer:
- `GET /regional-facilitator-attendances/by-facilitator-id/{facilitator_id}?page_size=100&page={page}` untuk menarik riwayat.
- `POST /regional-facilitator-attendances` dengan unggahan multipart `start_photo` untuk check-in. Field data yang terlihat antara lain `regional_facilitator_id`, `regional_facilitator_period_id`, `latitude`, `longitude`, `activity`, `note`, dan `cooperative_id`.
- `POST /regional-facilitator-attendances` dengan unggahan multipart `end_photo` untuk check-out pada baris hari yang sudah ada.

Catatan pada implementasi pihak ketiga itu menyatakan:
- Check-out memperbarui baris yang sudah ada melalui `end_photo`; bukan membuat baris absensi baru.
- Endpoint ubah/hapus per ID dengan GET/PUT/PATCH/DELETE dilaporkan diuji dan menghasilkan 404.
- Absensi yang sudah diterima dianggap permanen dan tidak dapat dibatalkan.
- Login API otomatis pernah dibatasi/ditolak; implementasi tersebut mengandalkan autentikasi milik akun Manajer masing-masing, bukan token global.
- Base URL dan relay pada sumber tersebut dikonfigurasi lewat environment dan contoh URL di source yang dipublikasikan disamarkan sebagai placeholder. Karena itu daftar rute dan hasil uji di atas adalah petunjuk dari implementasi pihak ketiga, bukan kontrak API resmi; harus divalidasi dengan request sah milik akun Manajer sebelum integrasi produksi.

### Kesimpulan koreksi/backdate
Belum ditemukan route atau fungsi koreksi/backdate yang dapat mengubah tanggal presensi yang sudah tercatat. Payload check-in yang terlihat pada implementasi pihak ketiga tidak mengirim field tanggal/waktu kejadian manual; server diperlakukan sebagai pencatat waktu, dan baris yang sudah diterima tidak dapat diedit/dihapus. Maka AgriAttend tidak boleh mencoba membuat backdate dengan menambahkan field tanggal yang belum terbukti diterima.

Jalur yang aman:
1. Jika presensi gagal karena blank spot, manfaatkan prosedur offline/sinkronisasi resmi SIMKOPDES jika tersedia pada akun Manajer; pengguna mengonfirmasi bahwa panduan operasional BA yang sama menjadi acuan presensi Manajer KDKMP mereka.
2. Jika hari sudah lewat dan catatan memang hilang, siapkan permohonan koreksi berisi tanggal/jam kejadian yang sebenarnya, alasan, foto/bukti kontemporer, logbook/dokumen pendukung, dan pihak yang dapat mengesahkan.
3. Ajukan kepada admin SIMKOPDES atau Dinas/HR yang berwenang. Koreksi hanya dianggap berhasil setelah ada persetujuan dan perubahan terlihat pada riwayat resmi.
4. Di AgriAttend, simpan permohonan sebagai draf dengan `createdAt` (waktu pengajuan sebenarnya) dan `eventDateTime` (waktu kejadian yang dimohonkan) terpisah. Jangan menyamakan keduanya.

### Pengubahan pemilihan foto
Input foto untuk bukti presensi di AgriAttend memakai pemilih file biasa tanpa atribut `capture`; pengguna dapat memilih foto dari galeri/berkas perangkat. Kompresi, preview foto, GPS aktual, dan penyimpanan draf terenkripsi tetap dipertahankan. Foto yang diunggah tetap harus merupakan bukti asli kegiatan, dan GPS yang diambil saat menyimpan draf dicatat terpisah sebagai lokasi perangkat saat itu.


## Presensi tertunda / koreksi — penjabaran Juklak (4 Desember 2026)

Teks Juklak BA KDKMP No. 1 Tahun 2026, Bab III bagian mekanisme pelaksanaan asistensi (halaman cetak 20), menyebut:
- presensi dilakukan setiap hari kerja melalui SIMKOPDES;
- foto diri pada saat pendampingan dengan geotagging sesuai lokasi dan waktu aplikasi serta logbook yang ditandatangani pengurus/pengawas;
- ketika tidak dapat mengakses internet karena blank spot geografis, presensi tetap dilakukan; foto/geotag, waktu, titik lokasi dan dokumentasi kegiatan disimpan lokal; logbook manual ditandatangani; data tersebut disinkronkan/diunggah otomatis setelah perangkat kembali mendapat jaringan.
Rujukan teks: https://updesa.com/wp-content/uploads/2026/03/Juklak-BA-2026.pdf (halaman cetak 20; cuplikan daring baris 382–390 dan lampiran halaman cetak 32).

Ketentuan ini mendukung **presensi offline yang dibuat pada waktu kegiatan lalu diunggah tertunda**. Ketentuan tersebut tidak secara eksplisit memberikan izin mengubah timestamp setelah kejadian atau mengedit baris yang sudah tersimpan. Oleh karena itu AgriAttend membedakan:
1. **Presensi offline tertunda**: bukti asli dengan waktu kejadian dan koordinat lokasi yang terbaca dari metadata foto (EXIF), tanggal/jam pengajuan lokal dicatat terpisah. Ini adalah draf bukti dan belum otomatis diakui server SIMKOPDES.
2. **Koreksi manual**: apabila metadata waktu/GPS tidak ada, tidak cocok, atau catatan yang dimohonkan bukan hasil sinkronisasi offline, draf disimpan untuk verifikasi admin SIMKOPDES/Dinas. Tidak boleh ditandai sebagai presensi resmi sebelum pihak berwenang menyetujui dan catatan resmi berubah.

### Batas integrasi API
Implementasi pihak ketiga yang ditelusuri memetakan `POST /regional-facilitator-attendances` dengan `start_photo` dan field fasilitator/periode/koordinat/kegiatan/koperasi, serta check-out melalui `end_photo`. Request tersebut pada source yang tersedia tidak menunjukkan field waktu kejadian lampau. Source itu juga melaporkan tidak ada endpoint edit/hapus per ID (GET/PUT/PATCH/DELETE menghasilkan 404). Karena itu AgriAttend belum mengaktifkan auto-POST untuk tanggal lampau: parameter waktu belum dibuktikan diterima server. Auto-sync baru boleh diaktifkan setelah request milik akun Manajer yang sah divalidasi dan respons riwayat resmi menunjukkan waktu kejadian yang benar.

### Implementasi AgriAttend
- Foto dipilih dari galeri/berkas, bukan memaksa kamera.
- Parser EXIF JPEG membaca DateTimeOriginal/DateTimeDigitized dan GPS latitude/longitude sebelum kompresi gambar.
- Jika metadata waktu dan GPS cocok dengan tanggal/jam pada formulir, draf diklasifikasikan sebagai `offline`; jika tidak lengkap/tidak cocok, diklasifikasikan sebagai `correction`.
- `createdAt` selalu menyimpan waktu pengajuan saat ini; `eventDateTime` menyimpan waktu kejadian yang dimohonkan.
- Foto, koordinat EXIF, metadata waktu, alasan, koperasi, dan nama pengesah logbook tersimpan terenkripsi di Android Keystore.
- Pengunggahan server masih menunggu endpoint waktu/retensi offline terverifikasi; label aplikasi tidak mengklaim draf lokal sebagai presensi resmi.


## Direct sidebar access (v1.8.6)

The main sidebar contains direct shortcuts for **Login SIMKOPDES**, **Absen SIMKOPDES**, and **Bukti / Backdate** in addition to the SIMKOPDES workspace page. Login and attendance use the isolated SIMKOPDES WebView. Backdate opens the encrypted local evidence/correction panel.

## Mobile navigation (v1.8.6)

On phones, the bottom navigation shows direct entries for **Login SIMKOPDES**, **Absen SIMKOPDES**, and **Bukti / Backdate**. These same actions are available in the desktop sidebar.


## Click-handler correction and UI refresh (v1.8.6)

The route and SIMKOPDES active-state updates use collection selectors before calling `forEach`. A wiring validation script verifies the desktop/mobile menus, JavaScript actions, native activity launch methods, and isolated remote SIMKOPDES WebView. The main dashboard also displays direct SIMKOPDES quick actions.


The service-worker cache name is advanced to `agriattend-shell-v1.8.6` and calls `skipWaiting()` and `clients.claim()` so the updated JavaScript and styles are not shadowed by an older cached shell.
