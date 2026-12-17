# Claim Order — RBAC Permission-Only (ADR-0063)

Urutan klaim eksekusi epic beads `kepegawaian-txto` (9 child: `.1` sampai `.9`) untuk mengubah RBAC dari dual-mode role+Permission menjadi Permission-only: Role hanya shortcut/template, Permission satu-satunya guard endpoint, aksi, dan fitur.

Referensi kebenaran desain: [ADR-0063](adr/0063-rbac-permission-only-guard.md), [Rencana implementasi](plans/rbac-permission-only.md), [Glossary Security](context/language-security.md), [Rekomendasi FE](frontend/FE-RECOMMENDATION-rbac-permission-only.md).

**Prinsip klaim**: 1 issue = 1 PR. Kerjakan berurutan sesuai tabel master. Jangan klaim issue yang masih `blocked` sebelum blocker-nya closed.

> **Cara pakai**: Buka file ini, klaim issue sesuai urutan. Tandai checklist setelah langkah selesai. Tandai `[x]` pada kolom status setelah implementasi selesai dan issue CLOSED di beads. Pada sesi ini belum ada PR/commit/push (sesuai instruksi); kolom status bukan berarti sudah tergabung ke remote.

---

## Epic

| ID | Judul | Prioritas | Tipe |
|----|-------|-----------|------|
| `kepegawaian-txto` | [RBAC] Permission-only: Role hanya shortcut, Permission satu-satunya guard (ADR-0063) | P1 | epic |

---

## A. Master list claim order

| # | ID | Judul | Tipe | Prioritas | Blocked by | Status |
|---|----|-------|------|-----------|------------|--------|
| 1 | `kepegawaian-txto.1` | [RBAC] Finalisasi katalog 20 Permission di enum | task | P1 | — | [x] |
| 2 | `kepegawaian-txto.2` | [RBAC] Migrasi V45 pembersihan matriks role + verifikasi DB scratch | task | P1 | `.1` | [x] |
| 3 | `kepegawaian-txto.3` | [RBAC] Mode DEV berbasis Permission dengan override untuk uji 403 | task | P1 | `.1` | [x] |
| 4 | `kepegawaian-txto.4` | [RBAC] Aksi istimewa via Permission dan hapus logika approval mati | task | P1 | `.1` | [x] |
| 5 | `kepegawaian-txto.5` | [RBAC] Guard endpoint permission-only (kecuali slip gaji) | task | P1 | `.2`, `.4` | [x] |
| 6 | `kepegawaian-txto.6` | [RBAC] Pisah endpoint profil self vs admin dan scoping baca | task | P1 | `.5` | [x] |
| 7 | `kepegawaian-txto.7` | [RBAC] Pisah endpoint slip gaji self vs admin dan perbaiki guard | task | P1 | `.5` | [x] |
| 8 | `kepegawaian-txto.8` | [RBAC] Test penjaga konsistensi Permission dan update test terdampak | task | P1 | `.5`, `.6`, `.7` | [x] |
| 9 | `kepegawaian-txto.9` | [RBAC] Dokumentasi kontrak FE dan verifikasi akhir rilis | task | P1 | `.8` | [x] |

**Urutan wajib**:
- `.1` (katalog enum) harus selesai sebelum migrasi, DEV, aksi istimewa, dan guard endpoint.
- `.2` (migrasi V45) dan `.4` (aksi istimewa) harus selesai sebelum `.5` (guard role dihapus), supaya matriks dan layanan sudah siap saat role tidak lagi menjadi guard.
- `.5` harus selesai sebelum `.6` dan `.7` karena keduanya menyentuh file controller yang sama.
- `.8` (test penjaga) menunggu semua perubahan guard dan endpoint selesai.
- `.9` (dokumentasi + verifikasi akhir) menutup semuanya, lalu epic `kepegawaian-txto` di-close.

---

> **Status implementasi (2026-12-17)**: seluruh 9 child `.1`–`.9` sudah diimplementasikan dan berstatus CLOSED di beads. Item checklist yang benar-benar terverifikasi dicentang; item proses historis yang tidak tercatat (impact analysis per issue, detect_changes per issue, preflight) tetap tidak dicentang. Smoke dev dengan Bearer sudah diverifikasi pada 2026-12-17 memakai user Appwrite asli; smoke ini menemukan respons 403 yang semula menjadi 500 dan sudah diperbaiki lewat handler `AccessDeniedException` + test regresi. Cakupan akhir diverifikasi dengan `detect_changes`: 90 file, risk level low. Perubahan RBAC sudah di-commit dan di-push ke `origin/rewrite/master-cqrs` (`13e1b52d`, `2ca43b4b`); perbaikan smoke menyusul pada commit lanjutan.

---

## B. Pre-flight checklist (sekali sebelum mulai)

> Checklist ini adalah gerbang sebelum implementasi. Tidak dicentang ulang pada sesi verifikasi akhir: mis. branch kerja saat itu tidak bersih karena perubahan belum di-commit, dan `bd prime` tidak dijalankan ulang pada sesi ini. Yang relevan untuk status rilis ada di section C dan D.

- [ ] `bd prime` jalan tanpa error
- [ ] Branch kerja bersih (`git status`), tidak ada perubahan tak terkait
- [ ] `bd show kepegawaian-txto` dan `bd dep tree kepegawaian-txto` dibaca; dependency sesuai master list
- [ ] `docs/adr/0063-rbac-permission-only-guard.md` dibaca dan dipahami
- [ ] `docs/plans/rbac-permission-only.md` dibaca (termasuk draf SQL V45)
- [ ] `docs/context/language-security.md` dan `CONTEXT.md` dibaca
- [ ] `docs/frontend/FE-RECOMMENDATION-rbac-permission-only.md` dibaca
- [ ] Baseline: `./gradlew compileJava` hijau sebelum perubahan
- [ ] Catat perintah impact analysis GitNexus yang akan dijalankan sebelum edit symbol

---

## C. Per-issue checklist

### C.1 `kepegawaian-txto.1` — Finalisasi katalog 20 Permission di enum

Referensi: ADR-0063 keputusan 2, rencana Step 1.

- [x] Claim issue: `bd update kepegawaian-txto.1 --claim`
- [x] Baca `AppPermission` dan daftar authority; catat 20 nama final: MASTER (write, delete), PEGAWAI (read, write, delete), KEPEGAWAIAN (read, write, delete), PROFIL (read, approve), CUTI (read, approve, write), PENGGAJIAN (read, write, delete, process), LAPORAN (read), SYSTEM (manage user, manage role).
- [x] Hapus Permission usang dari enum: update profil self-service, pengajuan cuti, baca master.
- [x] Hapus nama usang yang sama dari daftar authority; pastikan 20 nama cocok persis.
- [x] Jangan ubah `JwtAuthFilter` (injeksi role tetap untuk `/account/me`).
- [x] Cari semua pemakai nama Permission yang dihapus di kode utama (akan dipindah di issue lain; pastikan tidak ada yang tertinggal tanpa rencana).
- [x] Verifikasi: `./gradlew compileJava` hijau.
- [ ] `gitnexus detect_changes`: hanya enum Permission dan file terkait. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.1`

### C.2 `kepegawaian-txto.2` — Migrasi V45 pembersihan matriks role + verifikasi DB scratch

Referensi: ADR-0063 keputusan 7, rencana Step 2 (termasuk draf SQL dan query verifikasi).

- [x] Claim issue: `bd update kepegawaian-txto.2 --claim`
- [x] Buat file migrasi `V45__rbac_permission_only_cleanup.sql` dari draf di rencana.
- [x] Hapus baris Permission usang dari `pref_role_permission` (nama enum di DB, bukan format titik dua).
- [x] Kosongkan Permission role `USER`; role tetap ada.
- [x] Tambah semua 20 Permission ke role `ADMIN` yang belum dimiliki, aman diulang dan aman bila role belum ada.
- [x] Tambah dua Permission manajemen system ke role `SYSTEM`.
- [x] Pastikan role `HRD`, `PENGGAJIAN`, dan role kustom tidak ditimpa selain penghapusan baris usang.
- [x] Apply migrasi di MariaDB scratch (database kosong atau salinan staging).
- [x] Jalankan query cek duplikat: hasil 0 baris.
- [x] Jalankan query cek nama di luar 20 enum: hasil 0 baris.
- [x] Cek jumlah baris seed: ADMIN 20, HRD 15, SYSTEM 2, USER 0, PENGGAJIAN 0 (angka HRD mengikuti matriks seed standar).
- [x] Jalankan migrasi sekali lagi: tidak ada error dan tidak ada baris ganda.
- [x] Close issue: `bd close kepegawaian-txto.2`

### C.3 `kepegawaian-txto.3` — Mode DEV berbasis Permission dengan override untuk uji 403

Referensi: ADR-0063 keputusan 6, rencana Step 3.

- [x] Claim issue: `bd update kepegawaian-txto.3 --claim`
- [x] Ubah `DevAuthFilter` agar mengambil Permission dari `AppPermission.values()`.
- [x] Hapus konfigurasi role DEV; tambah konfigurasi override daftar Permission (env `SECURITY_DEV_PERMISSIONS`).
- [x] Perilaku default: kosong/tidak di-set = semua Permission. Daftar dipisah koma = hanya itu. `none` = tanpa Permission.
- [x] Principal `DEV` (`$id = DEV`) tetap; daftar role DEV dikosongkan.
- [x] Pastikan bypass identitas DEV di layanan (cuti, slip) tetap berjalan.
- [x] Update `docs/context/language-security.md` aturan DEV.
- [x] Tambah/ubah test: DEV default semua Permission, DEV daftar terbatas, DEV `none` (`DevAuthFilterTest`), dan akses endpoint di luar daftar → 403 (`DevAuthEndpointGuardTest`).
- [x] Verifikasi: `./gradlew compileJava` dan test DEV terkait hijau.
- [ ] `gitnexus detect_changes`: hanya `DevAuthFilter`, test, dan dokumen security. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.3`

### C.4 `kepegawaian-txto.4` — Aksi istimewa via Permission dan hapus logika approval mati

Referensi: ADR-0063 keputusan 4, rencana Step 5.

- [x] Claim issue: `bd update kepegawaian-txto.4 --claim`
- [x] Baca `CutiOwnershipService`; ubah `isPrivileged` membaca authority dari `Authentication.getAuthorities()` dan mengecek izin persetujuan cuti (`CUTI:APPROVE`), bukan ROLE_ADMIN/ROLE_HRD.
- [x] Bypass identitas DEV tetap dipertahankan.
- [x] Baca `ChangedStatusResolver`; hapus method `requiresApproval()` (tidak ada pemanggil di kode utama/test). `currentUserId()` tetap.
- [x] `PrefRoleService`: perlindungan role `SYSTEM` dan `ADMIN` tetap; perbarui komentar alasannya sebagai perlindungan operasional.
- [x] Update unit test terkait (`OwnershipGuardTest`, test layanan cuti/profil).
- [x] Pastikan tidak ada cek ROLE_ADMIN/ROLE_HRD tersisa di layanan.
- [x] Verifikasi: `./gradlew compileJava` + test fokus hijau.
- [ ] `gitnexus detect_changes`: hanya file yang direncanakan. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.4`

### C.5 `kepegawaian-txto.5` — Guard endpoint permission-only (kecuali slip gaji)

Referensi: ADR-0063 keputusan 1, rencana Step 4.

- [x] Claim issue: `bd update kepegawaian-txto.5 --claim`
- [ ] Jalankan impact analysis sebelum edit untuk controller/guard yang disentuh. (tidak tercatat per issue pada sesi ini)
- [x] Hapus cabang `hasRole('ADMIN') or` pada 312 guard endpoint.
- [x] Hapus cabang `hasRole('SYSTEM') or` pada 13 guard endpoint.
- [x] Tangani anotasi di level class controller admin dan laporan, bukan hanya method.
- [x] Pastikan semua guard memakai `AppPermission.Authority.*`, bukan string literal.
- [x] Kecualikan endpoint slip gaji di `GajiBatchMasterController` (ditangani `.7`).
- [x] Jangan ubah `JwtAuthFilter` dan aturan login-only yang sudah ada.
- [x] Verifikasi: pencarian guard role (`hasRole`) di `src/main/java` kosong (kecuali guard slip yang dikecualikan, sementara).
- [x] `./gradlew compileJava` hijau.
- [ ] `gitnexus detect_changes`: hanya controller/guard yang diharapkan. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.5`

### C.6 `kepegawaian-txto.6` — Pisah endpoint profil self vs admin dan scoping baca

Referensi: ADR-0063 keputusan 5, rencana Step 6.

- [x] Claim issue: `bd update kepegawaian-txto.6 --claim`
- [ ] Jalankan impact analysis untuk controller profil, `OwnershipGuard`, dan query service profil. (tidak tercatat per issue pada sesi ini)
- [x] Baca seluruh controller profil: `BiodataController`, `KartuIdentitasController`, `KeahlianController`, `PelatihanController`, `ProfilKeluargaController`, `PengalamanKerjaController`, `PendidikanController`, `LampiranProfilController`, serta controller admin yang sudah ada.
- [x] Tambah endpoint baca admin `/admin/profil/...` dengan guard `PROFIL:READ` (method-level di controller admin yang ada; controller baca admin baru untuk Biodata dan Lampiran).
- [x] Endpoint `/profil/...` (baca dan tulis self) memakai guard login-only + ownership check; URL tetap.
- [x] Tulis admin `/admin/profil/...` tetap guard `PROFIL:APPROVE`.
- [x] `OwnershipGuard.readScopeNik`: hapus cabang `ROLE_ADMIN`; cek `PROFIL:READ` tetap. Pemegang `PROFIL:READ` baca semua; user lain selalu di-scope ke NIK sendiri.
- [x] Pastikan query service dipakai bersama; tidak perlu method query baru.
- [x] Pastikan tulis self tetap memicu antrian approval (parameter controller `true`) dan tulis admin langsung stabil (`false`).
- [x] Update/tambah test scoping & ownership.
- [x] Verifikasi: `./gradlew compileJava` + test fokus hijau.
- [ ] `gitnexus detect_changes`: hanya controller profil, `OwnershipGuard`, test. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.6`

### C.7 `kepegawaian-txto.7` — Pisah endpoint slip gaji self vs admin dan perbaiki guard

Referensi: ADR-0063 keputusan 5, rencana Step 6.

- [x] Claim issue: `bd update kepegawaian-txto.7 --claim`
- [ ] Jalankan impact analysis untuk `GajiBatchMasterController` dan `assertSlipAccess`. (tidak tercatat per issue pada sesi ini)
- [x] Endpoint self `GET /penggajian/batch/master/{id}/slip-gaji`: guard login-only + cek kepemilikan.
- [x] Hapus kondisi `or isAuthenticated()` yang membatalkan guard lama.
- [x] Hapus string `PENGGAJIAN_SLIP_READ` yang tidak ada di enum.
- [x] Tambah endpoint admin `GET /penggajian/batch/master/admin/{id}/slip-gaji` dengan guard `PENGGAJIAN:READ`, tanpa cek kepemilikan.
- [x] `assertSlipAccess`: cek kepemilikan saja; hapus cek role dan Permission. Identitas DEV tetap boleh.
- [x] Endpoint `/penggajian/batch/master/self` tetap login-only.
- [x] Tambah/update `GajiBatchMasterControllerSlipGajiTest`: self boleh, pemilik lain 403, admin dengan `PENGGAJIAN:READ` boleh; tanpa izin ditolak guard method-security (`DevAuthEndpointGuardTest`).
- [x] Verifikasi: `./gradlew compileJava` + test slip gaji hijau.
- [ ] `gitnexus detect_changes`: hanya controller slip, test. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.7`

### C.8 `kepegawaian-txto.8` — Test penjaga konsistensi Permission dan update test terdampak

Referensi: ADR-0063 keputusan 8, rencana Step 7.

- [x] Claim issue: `bd update kepegawaian-txto.8 --claim`
- [x] Tambah 3 aturan ArchUnit (di `ArchUnitTest` atau `RbacGuardTest`):
  - tidak ada `@PreAuthorize` yang memuat `hasRole`;
  - semua string `hasAuthority('...')` ada di `AppPermission.Authority`;
  - setiap `AppPermission` di-enforce minimal 1 controller.
- [x] Tambah test JUnit biasa: daftar 20 nama di migrasi V45 sama persis dengan `AppPermission.values()` (jangan memindai V31/V33).
- [x] Update 4 test terdampak:
  - `GajiBatchMasterControllerSlipGajiTest` (role ADMIN → permission/ownership sesuai `.7`);
  - `GajiKpiControllerTest` (role ADMIN → permission yang sesuai);
  - `LaporanDaftarPensiunControllerTest` (assert `hasRole` diganti assert `hasAuthority`);
  - `OwnershipGuardTest` (ekspektasi ROLE_ADMIN → `PROFIL:READ`).
- [x] Tambah test `DevAuthFilter` override Permission terbatas → 403 di endpoint di luar daftar (`DevAuthEndpointGuardTest`).
- [x] Verifikasi: `./gradlew test --tests "*ArchUnitTest"` (dan/atau `*RbacGuardTest`), test terdampak, test DEV hijau.
- [x] Cek bahwa pelanggaran aturan benar-benar menggagalkan test (bukan hanya lolos kosong).
- [ ] `gitnexus detect_changes`: hanya file test dan kelas penjaga. (tidak tercatat per issue; cakupan akhir diverifikasi di section D)
- [x] Close issue: `bd close kepegawaian-txto.8`

### C.9 `kepegawaian-txto.9` — Dokumentasi kontrak FE dan verifikasi akhir rilis

Referensi: ADR-0063, rencana Step 8–9.

- [x] Claim issue: `bd update kepegawaian-txto.9 --claim`
- [x] Perbarui `docs/frontend/FE-GUIDE-dual-mode-rbac.md` menjadi panduan permission-only: gating menu dari `permissions`, role tidak dipakai, URL baru.
- [x] Perbarui `docs/frontend/FE-CONTRACT-profil-update-approval-rbac.md`: tabel guard tanpa cabang role, endpoint baca admin, catatan role `USER` tanpa Permission.
- [x] Tambahkan catatan di `docs/plans/rbac-permission-per-role.md` bahwa digantikan ADR-0063.
- [x] Perbarui contoh guard di `CLAUDE.md`, `CODING_RULES.md`, `knowledge.md` menjadi permission-only (tanpa contoh `hasRole`).
- [x] Finalisasi dan cek tautan `docs/frontend/FE-RECOMMENDATION-rbac-permission-only.md` (dokumen ini sudah dibuat di sesi perencanaan; pastikan konsisten dengan hasil kode).
- [x] Verifikasi akhir:
  - [x] `./gradlew compileJava` hijau.
  - [x] Test penjaga ArchUnit + JUnit V45 hijau.
  - [x] Test fokus: inflation permission, DEV override, ownership cuti/profil, slip gaji, controller guard terdampak.
  - [x] `gitnexus detect_changes` hanya menyentuh scope yang diharapkan (hasil akhir: 90 file, risk level low).
  - [x] Smoke dev: DEV default semua Permission; `SECURITY_DEV_PERMISSIONS` terbatas → 403 di luar daftar; Bearer user `USER` hanya self-service; Bearer HRD bisa `/admin/profil/...` (2026-12-17, user Appwrite asli; 403 terverifikasi setelah perbaikan handler `AccessDeniedException`).
  - [x] Cek matriks V45 di DB scratch: ADMIN 20, HRD 15, SYSTEM 2, USER 0, tanpa duplikat.
- [x] Close issue: `bd close kepegawaian-txto.9`

---

## D. Verifikasi per epic

- [x] Semua 9 child berstatus closed (`bd show kepegawaian-txto`: 9/9 complete)
- [x] `./gradlew compileJava` hijau
- [x] `./gradlew test --tests "*ArchUnitTest"` (dan test penjaga lain) hijau
- [x] Test fokus RBAC, ownership, slip, DEV hijau
- [x] Migrasi V45 terbukti idempoten di MariaDB scratch
- [x] Smoke dev sesuai matriks skenario lulus (2026-12-17; lihat detail di C.9)
- [x] Semua dokumen FE/internal diperbarui dan konsisten dengan ADR-0063
- [x] `gitnexus detect_changes` sesuai scope akhir (90 file, risk level low)
- [x] Close epic: `bd close kepegawaian-txto`

---

## E. Pitfalls

- **Jangan menghapus guard role sebelum V45 dan aksi istimewa siap.** Role `ADMIN`/`SYSTEM` tidak punya bypass otomatis lagi. Matriks DB kustom harus memuat Permission yang dibutuhkan.
- **Jangan mengubah `JwtAuthFilter`.** Injeksi `ROLE_*` tetap dipakai `/account/me` untuk menampilkan role; guard tidak boleh membacanya.
- **Anotasi class-level ikut diubah.** Controller admin dan laporan memasang guard di level class; method-level `PROFIL:READ` pada controller admin menimpa class-level `PROFIL:APPROVE`.
- **Role tidak dilindungi dari pencabutan Permission.** Role `ADMIN`/`SYSTEM` tidak bisa dihapus, tetapi Permission-nya bisa dicabut via API manajemen role; pemulihan perlu koreksi DB manual.
- **Self-service bukan Permission.** Jangan menambah Permission baru untuk aksi milik sendiri; cukup login + ownership check.
- **Migrasi lama jangan dipindai test.** V31/V33 memuat nama Permission lama; hanya daftar V45 yang dicocokkan dengan enum.
- **Role `USER` sengaja tanpa Permission.** Pegawai biasa hanya melihat data sendiri; FE harus memakai endpoint self.

## F. Out-of-scope

| Item | Alasan |
|------|--------|
| Permission langsung ke user (tanpa Role) | Ditolak di ADR-0063; Role tetap satu-satunya jalur |
| Permission per endpoint | Ditolak; terlalu rinci untuk admin |
| Dual-mode dipertahankan | Ditolak; Role tetap pemilik akses |
| Perubahan endpoint di luar profil, slip gaji, dan cuti yang disebut | Tidak dibutuhkan oleh ADR-0063 |
| Commit/push otomatis dari sesi pembuatan isu | Dikerjakan di alur PR masing-masing issue |

## REF

- [ADR-0063](adr/0063-rbac-permission-only-guard.md) — desain RBAC permission-only
- [Rencana implementasi](plans/rbac-permission-only.md) — langkah teknis + draf SQL V45
- [Glossary Security](context/language-security.md) — istilah Permission, Role, DEV
- [Rekomendasi FE](frontend/FE-RECOMMENDATION-rbac-permission-only.md) — perubahan untuk tim FE
- Epic: `kepegawaian-txto`; child: `.1`–`.9`
