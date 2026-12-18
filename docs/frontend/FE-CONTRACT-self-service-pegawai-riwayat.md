# FE Contract — Perubahan BE Self-Service Pegawai & Riwayat Kepegawaian (ADR-0063)

> Ringkasan perubahan BE untuk tim FE. Latar desain: [BE Requirement](../BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md) · [ADR-0063](../adr/0063-rbac-permission-only-guard.md).

Tanggal: 2026-12-18 · Status: BE selesai (epic `kepegawaian-z2l6` CLOSED).

---

## Ringkasan

Role `USER` dengan 0 Permission sebelumnya mendapat `403` pada endpoint data pegawai dan riwayat. Sekarang BE menyediakan endpoint self-service yang hanya butuh login (`isAuthenticated()`) dan memeriksa kepemilikan data. Endpoint admin tetap memakai Permission (`PEGAWAI:READ` / `KEPEGAWAIAN:READ`) dan tidak berubah. Endpoint kuota cuti (`GET /cuti/kuota/{pegawaiId}/{tahun}/sisa`) tetap tanpa `@PreAuthorize` — cukup login (aturan global `anyRequest().authenticated()`) — tetapi kini memeriksa kepemilikan di service.

**Aturan penting:**
- Endpoint self data pegawai & riwayat tidak memakai `{id}` pegawai. Identitas diambil dari principal login. Segmen `{id}` di endpoint self ber-id adalah id data riwayat/lampiran, bukan id pegawai.
- Data milik pegawai lain pada endpoint self ber-id (riwayat, file SP, lampiran SK) → **`404`** (disamarkan, bukan `403`). Pengecualian: kuota cuti memakai `pegawaiId` di path dan membalas **`403`** untuk pegawai lain.
- Akun login tanpa data pegawai, `$id` non-numerik, atau `DEV` → **`404`** di endpoint self data pegawai, riwayat, dan lampiran SK (`PegawaiOwnershipGuard`). Pengecualian: kuota cuti memakai `CutiOwnershipService` — `DEV` dan pemegang `CUTI:APPROVE` diizinkan, `$id` non-numerik → `403`.
- `GET /account/me` tetap `200` untuk semua akun login.
- Payload respons endpoint self **sama persis** dengan endpoint admin yang digantikan (DTO tidak berubah).

---

## Daftar Endpoint Baru (Self-Service)

### Data pegawai

| Method | Endpoint baru | Guard | Respons |
|--------|---------------|-------|---------|
| GET | `/pegawai/me` | `isAuthenticated()` | `SingleResult<PegawaiResponseDetail>` |
| GET | `/pegawai/me/session` | `isAuthenticated()` | `SingleResult<PegawaiResponseSession>` |
| GET | `/pegawai/me/ringkasan` | `isAuthenticated()` | `SingleResult<PegawaiResponseRingkasan>` |

### Riwayat kepegawaian (4 jenis)

Berlaku untuk `mutasi`, `sk`, `kontrak`, `sp`:

| Method | Endpoint baru | Guard | Keterangan |
|--------|---------------|-------|------------|
| GET | `/kepegawaian/riwayat/{jenis}/self` | `isAuthenticated()` | List milik sendiri |
| GET | `/kepegawaian/riwayat/{jenis}/self/{id}` | `isAuthenticated()` | Detail milik sendiri, selain pemilik → `404` |

Dengan `{jenis}` = `mutasi` | `sk` | `kontrak` | `sp`.

### File SP

| Method | Endpoint baru | Guard | Keterangan |
|--------|---------------|-------|------------|
| GET | `/kepegawaian/riwayat/sp/self/{id}/file` | `isAuthenticated()` | File SP milik sendiri, selain pemilik → `404` |

### Lampiran SK

| Method | Endpoint baru | Guard | Keterangan |
|--------|---------------|-------|------------|
| GET | `/kepegawaian/lampiran/self/list/{ref}/{refId}` | `isAuthenticated()` | List lampiran SK milik sendiri, selain pemilik → `404` |
| GET | `/kepegawaian/lampiran/self/file/{id}` | `isAuthenticated()` | File lampiran milik sendiri, selain pemilik → `404` (tanpa segmen `{jenis}`) |

### Cuti kuota — URL tetap, perilaku berubah

| Method | Endpoint | Guard | Perilaku baru |
|--------|----------|-------|---------------|
| GET | `/cuti/kuota/{pegawaiId}/{tahun}/sisa` | Login (`anyRequest().authenticated()` di `WebSecurity`; tanpa `@PreAuthorize`) | Pemilik → `200`; pegawai lain → **`403`** (`CutiOwnershipService.assertOwns`); pemegang `CUTI:APPROVE` dan `DEV` boleh semua |

---

## Endpoint Admin (Tidak Berubah)

Masih memakai Permission (tidak berubah) dan tetap `403` untuk akun `USER`:

- `GET /pegawai/{id}` (`PEGAWAI:READ`)
- `GET /pegawai/{id}/session` (`PEGAWAI:READ`)
- `GET /pegawai/{id}/ringkasan` (`PEGAWAI:READ`)
- `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/pegawai/{id}` (`KEPEGAWAIAN:READ`)
- `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/{id}` (`KEPEGAWAIAN:READ`)
- `GET /kepegawaian/riwayat/sp/{id}/file` (`KEPEGAWAIAN:READ`)
- `GET /kepegawaian/lampiran/list/{ref}/{refId}` (`KEPEGAWAIAN:READ`)
- `GET /kepegawaian/lampiran/file/{jenis}/{id}` (`KEPEGAWAIAN:READ`)

---

## Tugas FE

- [ ] Ganti `getPegawaiSession()` dari `GET /pegawai/{id}` ke `GET /pegawai/me`; session ke `/pegawai/me/session`; ringkasan ke `/pegawai/me/ringkasan`.
- [ ] Ganti 4 tab riwayat ke `/kepegawaian/riwayat/{jenis}/self`; detail/file ke `/self/{id}`; lampiran ke `/kepegawaian/lampiran/self/...`.
- [ ] Hapus `resolveSelfFallback` di `pegawaiSession.ts` setelah endpoint BE live.
- [ ] Tangani `404` dari `/pegawai/me` sebagai "Akun ini tidak terhubung ke data pegawai" (bukan `403`).
- [ ] Endpoint kuota cuti tidak perlu ganti URL; cukup tangani `403` untuk pegawai lain.

---

## Test Penjaga BE

- `RbacGuardTest` (4 test): `noRoleGuardInPreAuthorize`, `onlyPermissionOrLoginGuard`, `guardPermissionNamesExistInEnum`, `everyEnumPermissionEnforcedInController` — semua lolos.
- `PegawaiOwnershipGuardTest` (5 test): pemilik sukses, non-pegawai, non-numerik, `DEV`, milik orang lain → `404`.
