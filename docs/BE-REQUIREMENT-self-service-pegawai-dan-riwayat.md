# BE-REQUIREMENT — Self-Service Data Pegawai & Riwayat Kepegawaian (Pasca RBAC Permission-Only)

> Spesifikasi final hasil sesi grill **2026-12-17** atas temuan uji live FE pasca migrasi RBAC
> Permission-Only (BE ADR-0063 / FE ADR-0050). Menggantikan usulan awal (Opsi A URL bersama).

| Item | Nilai |
|------|-------|
| Tanggal | 2026-12-17 |
| Referensi | [ADR-0063](adr/0063-rbac-permission-only-guard.md) · [FE-RECOMMENDATION-rbac-permission-only.md](frontend/FE-RECOMMENDATION-rbac-permission-only.md) · [Glossary Security](context/language-security.md) |
| Modul | `pegawai` · `kepegawaian` · `cuti` · `account` |
| Status | OPEN |

---

## Ringkasan Temuan & Matriks Uji Live

Pasca rilis RBAC Permission-Only, role `USER` memiliki **0 Permission** (`roles: ["USER"], permissions: []`).
Sesuai prinsip BE ADR-0063 ("Self-service tidak memakai Permission — cukup login + ownership check"), beberapa endpoint yang dikonsumsi halaman umum pegawai masih membalas **`403 Forbidden`** saat diakses akun `USER`.

**Subjek uji live:** akun NIPAM `871000329` (`id: "16"`, `roles: ["USER"]`, `permissions: []`).

| Kategori | Endpoint | Status Live (`USER`) | Catatan |
|----------|----------|----------------------|---------|
| Account & Profil | `GET /account/me` | `200 OK` | `{ id, name, roles, permissions }` — tidak berubah |
| Account & Profil | `GET /profil/biodata` | `200 OK` | 1 record biodata milik sendiri |
| Account & Profil | `GET /profil/biodata/{nik}/dashboard` | `200 OK` | biodata dashboard milik sendiri |
| Account & Profil | `GET /profil/{keluarga,pendidikan,pengalaman-kerja,keahlian,pelatihan}?biodataId={nik}` | `200 OK` | 5 tab data pendukung self-service |
| Penggajian Self | `GET /penggajian/batch/master/self` | `200 OK` | Riwayat gaji self-service |
| Cuti Self | `GET /cuti/pengajuan/{id}/pegawai` | `200 OK` | Daftar pengajuan cuti sendiri |
| Cuti Self | `GET /cuti/kuota/{id}/{tahun}/sisa` | `200 OK` | **Celah:** tanpa ownership check — lihat D6 |
| Cuti Self | `GET /cuti/jenis/list` | `200 OK` | Referensi jenis cuti |
| **Data Pegawai (GAP)** | `GET /pegawai/{id}` | **`403 Forbidden`** | Dibutuhkan `getPegawaiSession()` Dashboard & Cuti |
| **Data Pegawai (GAP)** | `GET /pegawai/{id}/session` | **`403 Forbidden`** | Identity bridge + `statusPegawai` untuk layout riwayat |
| **Data Pegawai (GAP)** | `GET /pegawai/{id}/ringkasan` | **`403 Forbidden`** | Ringkasan data pegawai |
| **Riwayat Kepegawaian (GAP)** | `GET /kepegawaian/riwayat/mutasi/pegawai/{id}` | **`403 Forbidden`** | Tab Mutasi Dashboard |
| **Riwayat Kepegawaian (GAP)** | `GET /kepegawaian/riwayat/sk/pegawai/{id}` | **`403 Forbidden`** | Tab SK Dashboard |
| **Riwayat Kepegawaian (GAP)** | `GET /kepegawaian/riwayat/kontrak/pegawai/{id}` | **`403 Forbidden`** | Tab Kontrak Dashboard |
| **Riwayat Kepegawaian (GAP)** | `GET /kepegawaian/riwayat/sp/pegawai/{id}` | **`403 Forbidden`** | Tab Surat Peringatan Dashboard |

---

## Keputusan Grill

### D1 — Endpoint self dipisah, tanpa `{id}` (mengikuti ADR-0063 keputusan 5)

Opsi A (URL lama dibuat login-only + cek Permission/ownership di service) **ditolak** karena mengulang pola "endpoint baca bersama" yang sudah ditolak ADR-0063. Pola yang dipakai: endpoint self tanpa parameter id, identitas diambil dari principal; endpoint admin tetap memakai guard Permission.

### D2 — Error ownership jalur baca = `404`

Data milik pegawai lain pada endpoint self ber-id → **`404 Not Found`** (disamarkan), sama seperti `/profil/...`. `403` hanya dari guard Permission di endpoint admin.

### D3 — Satu resolver identitas pegawai (`pegawai.id`)

Principal `$id` (Appwrite) di-parse ke `Long` → cari `Pegawai`. Gagal, non-numerik, atau `DEV` → `404`. Untuk endpoint self ber-id (`/self/{id}`, file), bandingkan `pegawaiId` entity dengan id principal → beda = `404`. `OwnershipGuard` (berbasis NIK) tetap dipakai `/profil/...`; `CutiOwnershipService` tetap dipakai modul cuti.

### D4 — Non-pegawai

`GET /account/me` tetap `200` (identitas login). `GET /pegawai/me*` dan seluruh endpoint self riwayat → `404`. Akun non-pegawai yang memegang `PEGAWAI:READ` tetap bisa memakai endpoint admin.

### D5 — Kontrak `/pegawai/me` dan riwayat self

Endpoint self menjadi **pengganti** pemanggilan FE ke endpoint admin. DTO dan bentuk respons tidak berubah.

| Kebutuhan | Endpoint admin (tetap, guard Permission) | Endpoint self baru (`isAuthenticated()`) | Ownership |
|---|---|---|---|
| Data pegawai lengkap (Dashboard, Pengajuan Cuti) | `GET /pegawai/{id}` (`PEGAWAI:READ`) | `GET /pegawai/me` → `PegawaiResponseDetail` | Tanpa `{id}` |
| Session (layout, `statusPegawai`) | `GET /pegawai/{id}/session` | `GET /pegawai/me/session` → `PegawaiResponseSession` | Tanpa `{id}` |
| Ringkasan | `GET /pegawai/{id}/ringkasan` | `GET /pegawai/me/ringkasan` → `PegawaiResponseRingkasan` | Tanpa `{id}` |
| List riwayat | `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/pegawai/{id}` (`KEPEGAWAIAN:READ`) | `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self` | Tanpa `{id}` |
| Detail riwayat | `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/{id}` | `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self/{id}` | `riwayat.pegawaiId == principal` → selain itu `404` |
| File SP | `GET /kepegawaian/riwayat/sp/{id}/file` | `GET /kepegawaian/riwayat/sp/self/{id}/file` | idem → `404` |
| List lampiran SK | `GET /kepegawaian/lampiran/list/{ref}/{refId}` | `GET /kepegawaian/lampiran/self/list/{ref}/{refId}` | `riwayat_sk(refId).pegawaiId == principal` → `404` |
| File lampiran SK | `GET /kepegawaian/lampiran/file/{jenis}/{id}` | `GET /kepegawaian/lampiran/self/file/{id}` | lampiran → `refId` → `riwayat_sk.pegawaiId` → `404` |

Catatan:
- `{jenis}` pada endpoint file lampiran saat ini tidak dipakai query (hanya `id`); endpoint self cukup memakai `id`.
- `RiwayatTerminasi` tidak termasuk 10 accordion Dashboard → tetap admin-only (bisa ditambah nanti bila halaman self membutuhkannya).
- Endpoint admin lain (`/pegawai/{nipam}/nipam`, `/{id}/mutasi-context`, `/pegawai/list`, `/pegawai/batch-by-ids`, `/penggajian/batch/master/pegawai/{pegawaiId}`, `/penggajian/batch/master/{id}`) tidak berubah, tetap butuh Permission.

### D6 — Celah kuota cuti ditutup di perubahan ini

`GET /cuti/kuota/{pegawaiId}/{tahun}/sisa` saat ini login-only tanpa ownership check: semua user login bisa membaca sisa kuota cuti pegawai lain. Perbaikan: panggil `CutiOwnershipService.assertOwns(pegawaiId)` (data orang lain → **`403`**, sesuai aturan modul cuti; pemegang `CUTI:APPROVE` dan `DEV` privileged). Tambahkan test.

### D7 — Urutan rilis & tugas FE

1. BE merilis endpoint self + perbaikan kuota cuti.
2. FE memindahkan pemanggilan ke endpoint self (`/pegawai/me*`, `/kepegawaian/riwayat/*/self*`, `/kepegawaian/lampiran/self/*`).
3. Setelah live, FE menghapus workaround `resolveSelfFallback` di `pegawaiSession.ts`.
4. URL kuota cuti tidak berubah (`/cuti/kuota/{pegawaiId}/{tahun}/sisa`), sekarang dibatasi owner.

---

## Acceptance Criteria (BE)

- [x]  `GET /pegawai/me`, `/pegawai/me/session`, `/pegawai/me/ringkasan` → `200 OK` untuk akun `USER` (`871000329` / `id=16`) dengan payload sama seperti endpoint admin.
- [x]  Akun `USER` tanpa data pegawai, akun `$id` non-numerik, dan `DEV` → `404` di ketiga endpoint.
- [x]  `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self` → `200 OK` untuk pemilik.
- [x]  `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self/{id}` dan `/sp/self/{id}/file` → `200 OK` untuk pemilik, `404` untuk milik pegawai lain.
- [x]  `GET /kepegawaian/lampiran/self/list/{ref}/{refId}` dan `/lampiran/self/file/{id}` → `200 OK` untuk pemilik, `404` untuk milik pegawai lain.
- [x]  Akun `USER` memanggil endpoint admin (`/pegawai/{id}`, `/kepegawaian/riwayat/*/pegawai/{id}`) → tetap `403`.
- [x]  Akun `PEGAWAI:READ` / `KEPEGAWAIAN:READ` (`ADMIN`/`HRD`) tetap bisa membaca semua data di endpoint admin.
- [x]  `GET /cuti/kuota/{pegawaiId}/{tahun}/sisa`: pemilik `200`, pegawai lain `403`, pemegang `CUTI:APPROVE` boleh semua.
- [x]  Test penjaga: endpoint self baru memakai `isAuthenticated()` (bukan Permission), tidak ada kebocoran lintas pemilik, DEV/non-pegawai `404`.

## Tugas FE

- [x]  Ganti `getPegawaiSession()` dari `GET /pegawai/{id}` ke `GET /pegawai/me`; session ke `/pegawai/me/session`; ringkasan ke `/pegawai/me/ringkasan`.
- [x]  Ganti 4 tab riwayat ke `/kepegawaian/riwayat/{jenis}/self`; detail/file ke `/self/{id}`; lampiran ke `/kepegawaian/lampiran/self/...`.
- [x]  Hapus `resolveSelfFallback` setelah endpoint BE live.
- [x]  Tangani `404` dari `/pegawai/me` sebagai "Akun ini tidak terhubung ke data pegawai" (bukan `403`).
