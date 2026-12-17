# Plan: RBAC Permission-Only

**ADR**: [ADR-0063](../adr/0063-rbac-permission-only-guard.md)
**Keputusan sesi grill**: 2026-12-17
**Konteks**: [language-security.md](../context/language-security.md), [CONTEXT.md](../../CONTEXT.md)

---

## Ringkasan

Role = shortcut/template pengelompokan Permission. Permission = satu-satunya guard endpoint/aksi/fitur. Self-service = login + ownership check tanpa Permission. Katalog 20 Permission per fungsi pengelolaan.

---

## Urutan Pengerjaan (claim order)

Urutan ini sengaja: katalog dan seed harus ada sebelum guard role dihapus, supaya tidak ada role yang kehilangan akses saat rilis.

Catatan: sebelum mengubah symbol, jalankan impact upstream (AGENTS.md); sebelum commit, jalankan `gitnexus detect_changes`.

### Step 1 — Katalog Permission (`AppPermission`)
- [ ] Hapus `PROFIL_UPDATE` dan `CUTI_CREATE` dari `AppPermission`.
- [ ] Hapus `MASTER_READ`, `CUTI_CREATE`, `PROFIL_UPDATE` dari `AppPermission.Authority`; pastikan 20 constant `Authority` cocok persis dengan 20 enum:
  `MASTER_WRITE`, `MASTER_DELETE`, `PEGAWAI_READ/WRITE/DELETE`, `KEPEGAWAIAN_READ/WRITE/DELETE`, `PROFIL_READ`, `PROFIL_APPROVE`, `CUTI_READ`, `CUTI_APPROVE`, `CUTI_WRITE`, `PENGGAJIAN_READ/WRITE/DELETE/PROCESS`, `LAPORAN_READ`, `SYSTEM_MANAGE_USER`, `SYSTEM_MANAGE_ROLE`.
- [ ] Cek tidak ada controller yang masih memakai constant yang dihapus (akan ditangani di Step 4–5).
- [ ] Jangan ubah `JwtAuthFilter`: penginjeksian `ROLE_*` tetap ada karena dipakai `/account/me`; hanya guard yang berhenti memakainya.

### Step 2 — Migrasi V45
File: `src/main/resources/db/migration/V45__rbac_permission_only_cleanup.sql`

- [ ] Hapus baris usang untuk Permission yang dihapus dari enum.
- [ ] Kosongkan Permission role `USER` (role tetap ada).
- [ ] Tambah ke role `ADMIN` semua 20 Permission yang belum ada.
- [ ] Tambah `SYSTEM_MANAGE_USER`, `SYSTEM_MANAGE_ROLE` ke role `SYSTEM`.
- [ ] Role `HRD` dan role lain: tidak diubah selain penghapusan baris usang.
- [ ] Verifikasi: apply di MariaDB scratch, cek matrix hasil (ADMIN=20, HRD=15, SYSTEM=2, USER=0, PENGGAJIAN=0) dan tidak ada duplikat.

**Draf SQL (idempoten, MariaDB):**

```sql
-- V45__rbac_permission_only_cleanup.sql
-- ADR-0063: katalog 20 Permission; nama di DB = nama konstanta enum AppPermission.

-- 1. Hapus Permission yang dihapus dari enum (termasuk sisa lama).
DELETE FROM pref_role_permission
WHERE perm_name IN ('PROFIL_UPDATE', 'CUTI_CREATE', 'MASTER_READ');

-- 2. Role USER = template kosong (hanya login + self-service, tanpa Permission).
DELETE FROM pref_role_permission
WHERE role_id = 'USER';

-- 3. Daftar 20 nama enum Permission.
DROP TEMPORARY TABLE IF EXISTS tmp_permission_catalog;
CREATE TEMPORARY TABLE tmp_permission_catalog (
  perm_name VARCHAR(50) NOT NULL PRIMARY KEY
);
INSERT INTO tmp_permission_catalog (perm_name) VALUES
  ('MASTER_WRITE'), ('MASTER_DELETE'),
  ('PEGAWAI_READ'), ('PEGAWAI_WRITE'), ('PEGAWAI_DELETE'),
  ('KEPEGAWAIAN_READ'), ('KEPEGAWAIAN_WRITE'), ('KEPEGAWAIAN_DELETE'),
  ('PROFIL_READ'), ('PROFIL_APPROVE'),
  ('CUTI_READ'), ('CUTI_APPROVE'), ('CUTI_WRITE'),
  ('PENGGAJIAN_READ'), ('PENGGAJIAN_WRITE'), ('PENGGAJIAN_DELETE'), ('PENGGAJIAN_PROCESS'),
  ('LAPORAN_READ'),
  ('SYSTEM_MANAGE_USER'), ('SYSTEM_MANAGE_ROLE');

-- 4. ADMIN mendapat semua 20 Permission yang belum dimiliki (idempoten).
INSERT INTO pref_role_permission (role_id, perm_name)
SELECT r.id, c.perm_name
FROM pref_role r
CROSS JOIN tmp_permission_catalog c
WHERE r.id = 'ADMIN'
  AND NOT EXISTS (
    SELECT 1 FROM pref_role_permission rp
    WHERE rp.role_id = r.id AND rp.perm_name = c.perm_name
  );

-- 5. SYSTEM mendapat dua Permission manajemen (idempoten).
INSERT INTO pref_role_permission (role_id, perm_name)
SELECT r.id, c.perm_name
FROM pref_role r
JOIN tmp_permission_catalog c
    ON c.perm_name IN ('SYSTEM_MANAGE_USER', 'SYSTEM_MANAGE_ROLE')
WHERE r.id = 'SYSTEM'
  AND NOT EXISTS (
    SELECT 1 FROM pref_role_permission rp
    WHERE rp.role_id = r.id AND rp.perm_name = c.perm_name
  );

DROP TEMPORARY TABLE IF EXISTS tmp_permission_catalog;
```

Catatan:
- `JOIN pref_role` memastikan insert tidak melanggar FK `role_id` bila role `ADMIN`/`SYSTEM` belum ada (tidak insert apa pun, tidak error).
- `NOT EXISTS` + primary key `(role_id, perm_name)` mencegah duplikat walau migrasi dijalankan ulang.
- Hanya role `ADMIN`, `SYSTEM`, `USER` yang disentuh. `HRD`, `PENGGAJIAN`, dan role kustom hanya kehilangan baris usang di langkah 1.

**Cek setelah migrasi (jalankan manual di scratch DB):**

```sql
-- Harus 0 baris (tidak ada duplikat).
SELECT role_id, perm_name, COUNT(*)
FROM pref_role_permission
GROUP BY role_id, perm_name
HAVING COUNT(*) > 1;

-- Harus 0 baris (tidak ada nama di luar 20 enum).
SELECT DISTINCT perm_name
FROM pref_role_permission
WHERE perm_name NOT IN (
  'MASTER_WRITE','MASTER_DELETE',
  'PEGAWAI_READ','PEGAWAI_WRITE','PEGAWAI_DELETE',
  'KEPEGAWAIAN_READ','KEPEGAWAIAN_WRITE','KEPEGAWAIAN_DELETE',
  'PROFIL_READ','PROFIL_APPROVE',
  'CUTI_READ','CUTI_APPROVE','CUTI_WRITE',
  'PENGGAJIAN_READ','PENGGAJIAN_WRITE','PENGGAJIAN_DELETE','PENGGAJIAN_PROCESS',
  'LAPORAN_READ','SYSTEM_MANAGE_USER','SYSTEM_MANAGE_ROLE'
);

-- Jumlah per role: ADMIN=20, HRD=15, SYSTEM=2, USER=0 (PENGGAJIAN=0).
SELECT role_id, COUNT(*) AS total
FROM pref_role_permission
GROUP BY role_id
ORDER BY role_id;
```

### Step 3 — DEV mode
- [ ] `DevAuthFilter`: Permission diambil dari `AppPermission.values()`, bukan daftar hardcode.
- [ ] Hapus `security.dev.roles`; tambah `security.dev.permissions` (env `SECURITY_DEV_PERMISSIONS`; default kosong = semua Permission; berisi daftar dipisah koma = hanya itu). Nilai `none` → tanpa Permission.
- [ ] DEV tidak diisi role (`Prefs.roles` kosong); `$id = DEV` tetap.
- [ ] Update `docs/context/language-security.md` (aturan DEV).

### Step 4 — Guard endpoint: hapus semua `hasRole`
- [ ] Ganti semua `@PreAuthorize("hasRole('ADMIN') or hasAuthority('...')")` → `@PreAuthorize("hasAuthority('...')")` (312 guard, termasuk anotasi di level class controller admin/laporan).
- [ ] Ganti semua `@PreAuthorize("hasRole('SYSTEM') or hasAuthority('...')")` → `@PreAuthorize("hasAuthority('...')")` (13 guard).
- [ ] Pastikan semua guard memakai `AppPermission.Authority.*`, bukan string literal.
- [ ] Guard `GajiBatchMasterController.{id}/slip-gaji` ditangani di Step 6.

### Step 5 — Aksi istimewa: Role → Permission
- [ ] `CutiOwnershipService.isPrivileged`: baca `Authentication.getAuthorities()`, cek `CUTI:APPROVE` (hapus `ROLE_ADMIN`/`ROLE_HRD`; bypass `DEV` tetap).
- [ ] `ChangedStatusResolver`: hapus method `requiresApproval()` (tidak ada pemanggil di kode utama maupun test); `currentUserId()` tetap.
- [ ] `PrefRoleService.PROTECTED_ROLES` tetap `SYSTEM`, `ADMIN`; perbarui komentar (bukan lagi alasan dual-mode).
- [ ] Update unit test terkait (`OwnershipGuardTest`, test layanan cuti/profil).

### Step 6 — Pemisahan endpoint self vs pengelolaan
**Profil (baca & tulis)**
- [ ] Baca pengelolaan pindah ke `/admin/profil/...` dengan guard `PROFIL:READ`. Tambah method GET di controller admin yang sudah ada (method-level `@PreAuthorize` menimpa class-level `PROFIL:APPROVE`); untuk Biodata dan Lampiran tambah controller admin baca baru.
  Controller terdampak: `BiodataController`, `KartuIdentitasController`, `KeahlianController`, `PelatihanController`, `ProfilKeluargaController`, `PengalamanKerjaController`, `PendidikanController`, `LampiranProfilController`.
- [ ] Self-service `/profil/...` (baca dan tulis): guard `isAuthenticated()` + ownership check. `SelfProfilController` (`PATCH /profil`) tetap login + ownership.
- [ ] `OwnershipGuard.readScopeNik`: cukup hapus cabang `ROLE_ADMIN`; cek `PROFIL:READ` tetap. Pemegang `PROFIL:READ` membaca semua data; user lain selalu dibatasi ke NIK sendiri. Query service dipakai bersama oleh endpoint self dan admin, jadi tidak perlu method query baru.
- [ ] Admin tulis `/admin/profil/...` tetap guard `PROFIL:APPROVE`.

**Cuti**
- [ ] `GET /cuti/pengajuan` (index semua): guard `CUTI:READ`.
- [ ] Endpoint self cuti (`GET /cuti/pengajuan/{pegawaiId}/pegawai`, `GET /cuti/pengajuan/{id}`, create/update/klaim/batal): tetap login-only + `CutiOwnershipService`.

**Slip gaji**
- [ ] `GET /penggajian/batch/master/{id}/slip-gaji`: guard `isAuthenticated()`, cek kepemilikan di `assertSlipAccess` (hapus cek role/Permission; DEV tetap boleh).
- [ ] Tambah `GET /penggajian/batch/master/admin/{id}/slip-gaji`: guard `hasAuthority('PENGGAJIAN:READ')`, tanpa cek kepemilikan.
- [ ] Hapus `PENGGAJIAN_SLIP_READ` dan `or isAuthenticated()` dari guard lama.
- [ ] `/penggajian/batch/master/self` tetap login-only.

### Step 7 — Test penjaga
- [ ] Tambah ArchUnit test (di `ArchUnitTest` atau kelas baru `RbacGuardTest`):
  - tidak ada `@PreAuthorize` yang memuat `hasRole`;
  - semua string `hasAuthority('...')` ada di `AppPermission.Authority`;
  - setiap `AppPermission` di-enforce ≥1 controller.
- [ ] Tambah test JUnit biasa: daftar 20 nama di V45 sama persis dengan `AppPermission.values()`. Jangan memindai migrasi lama V31/V33 (masih memuat nama lama).
- [ ] Update test yang masih memakai `ROLE_ADMIN` untuk lolos guard: `GajiBatchMasterControllerSlipGajiTest`, `GajiKpiControllerTest`, `LaporanDaftarPensiunControllerTest` (assert `hasRole` di anotasi), `OwnershipGuardTest` (ganti ekspektasi `ROLE_ADMIN` → `PROFIL:READ`).
- [ ] Tambah test: `DevAuthFilter` dengan `SECURITY_DEV_PERMISSIONS` terbatas → 403 pada endpoint di luar daftar.

### Step 8 — Dokumentasi & kontrak FE
- [ ] `docs/frontend/FE-GUIDE-dual-mode-rbac.md`: ganti menjadi panduan permission-only; Fe gating dari `permissions` saja; daftar endpoint baru `/admin/profil/...` dan `/admin/{id}/slip-gaji`.
- [ ] `docs/frontend/FE-CONTRACT-profil-update-approval-rbac.md`: update tabel guard (hapus `hasRole('ADMIN')`), endpoint baca admin, dan catatan role `USER` tanpa Permission.
- [ ] `docs/plans/rbac-permission-per-role.md`: beri catatan "digantikan ADR-0063" + link.
- [ ] `CLAUDE.md`, `CODING_RULES.md`, `knowledge.md`: contoh `@PreAuthorize` menjadi `hasAuthority('...')` saja.

### Step 9 — Verifikasi
- [ ] `./gradlew compileJava` — nol error.
- [ ] `./gradlew test --tests "*ArchUnitTest" --tests "*RbacGuardTest"` — lulus.
- [ ] Test fokus: inflation permission, DEV override, ownership cuti/profil, slip gaji, guard controller yang diubah.
- [ ] `gitnexus detect_changes` — hanya symbol yang diharapkan.
- [ ] Smoke dev: tanpa Bearer → DEV semua Permission; `SECURITY_DEV_PERMISSIONS=PEGAWAI:READ` → 403 di endpoint lain; Bearer user `USER` → hanya self-service; bearer HRD → `/admin/profil/...` 200.

---

## Risiko & Catatan Rilis

- **Rilis harus bersamaan dengan Flyway V45.** V45 berjalan saat startup sebelum request dilayani. Pastikan role `ADMIN`/`SYSTEM` di DB kustom sudah punya Permission; jika admin user menghapus Permission `SYSTEM:MANAGE_*` dari semua role, tidak ada jalur pemulihan lewat API (perlu koreksi DB manual). Ini konsekuensi model permission-only dan sudah dicatat di ADR.
- **Breaking FE**: URL baca admin profil dan slip admin berubah; role `ADMIN` tidak lagi otomatis lolos tanpa Permission.
- **Menyempit**: role `USER` hanya self-service; pegawai tidak bisa lagi membaca data pegawai/slip orang lain.
- **Role tidak lagi dilindungi dari lockout lewat nama**: role `ADMIN`/`SYSTEM` tetap tidak bisa dihapus, tetapi Permission-nya bisa dicabut lewat API manajemen role.
