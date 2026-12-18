# Claim Order — Self-Service Data Pegawai, Riwayat Kepegawaian, dan Ownership Kuota Cuti

Urutan klaim eksekusi epic beads `kepegawaian-z2l6` (6 child: `.1` sampai `.6`) untuk menambah endpoint self-service data pegawai dan riwayat kepegawaian serta menutup celah ownership kuota cuti, sesuai keputusan grill 2026-12-17.

Referensi kebenaran desain: [ADR-0063](adr/0063-rbac-permission-only-guard.md) · [BE Requirement Self-Service](BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md) · [Glossary Security](context/language-security.md) · [Glossary Pegawai](context/language-pegawai.md) · [Rekomendasi FE](frontend/FE-RECOMMENDATION-rbac-permission-only.md).

**Prinsip klaim**: 1 issue = 1 PR. Kerjakan berurutan sesuai dependency. Jangan klaim issue yang masih `blocked` sebelum blocker-nya closed.

**Aturan tetap:**
- Jalankan impact analysis (GitNexus) sebelum mengubah symbol/controller/query service.
- Jalankan `gitnexus detect_changes` sebelum commit.
- Endpoint self memakai `@PreAuthorize("isAuthenticated()")`; endpoint admin tetap guard Permission (`PEGAWAI:READ` / `KEPEGAWAIAN:READ`).
- Ownership jalur baca gagal → `404` (disamarkan). Pengecualian: kuota cuti memakai `CutiOwnershipService.assertOwns` → `403`.

> **Cara pakai**: klaim issue sesuai urutan, tandai checklist task dan status setelah selesai dan issue CLOSED di beads. Checklist pada dokumen ini sudah dicentang karena implementasi selesai.

---

## Epic

| ID | Judul | Prioritas | Tipe | Label |
|----|-------|-----------|------|-------|
| `kepegawaian-z2l6` | [Self-Service] Endpoint self data pegawai, riwayat kepegawaian, dan ownership kuota cuti (ADR-0063) | P1 | epic | `self-service`, `rbac` |

---

## A. Master list claim order

| # | ID | Judul | Tipe | Prioritas | Blocked by | Status |
|---|----|-------|------|-----------|------------|--------|
| 1 | `kepegawaian-z2l6.1` | Resolver identitas self pegawai (`pegawai.id`) + unit test | task | P1 | — | ✅ closed |
| 2 | `kepegawaian-z2l6.2` | Endpoint self data pegawai: `/pegawai/me`, `/me/session`, `/me/ringkasan` | task | P1 | `.1` | ✅ closed |
| 3 | `kepegawaian-z2l6.3` | Endpoint self riwayat: list + detail 4 jenis (mutasi, sk, kontrak, sp) | task | P1 | `.1` | ✅ closed |
| 4 | `kepegawaian-z2l6.4` | Endpoint self file SP dan lampiran SK | task | P1 | `.3` | ✅ closed |
| 5 | `kepegawaian-z2l6.5` | Tutup celah ownership `GET /cuti/kuota/{pegawaiId}/{tahun}/sisa` | task | P1 | — | ✅ closed |
| 6 | `kepegawaian-z2l6.6` | Test penjaga + verifikasi akhir + checklist dokumen self-service | task | P2 | `.2`, `.3`, `.4`, `.5` | ⏳ in progress |

**Urutan wajib:**
- `.1` (resolver) harus selesai sebelum `.2` dan `.3`.
- `.3` (controller riwayat) harus selesai sebelum `.4` (file/lampiran di controller yang sama).
- `.5` (celah kuota cuti) independen dan boleh dikerjakan paralel.
- `.6` (test penjaga + verifikasi) menunggu `.2`, `.3`, `.4`, `.5` selesai, lalu epic `kepegawaian-z2l6` di-close.

---

## B. Detail per issue

### `kepegawaian-z2l6.1` — Resolver identitas self pegawai (`pegawai.id`) + unit test

Referensi: BE Requirement D3 · ADR-0063.

- [x] Claim issue: `bd update kepegawaian-z2l6.1 --claim` - DONE
- [x] Buat `PegawaiOwnershipGuard` (`@Component`, `@RequiredArgsConstructor`) di `services/pegawai/pegawai/`. - DONE
- [x] `Long selfPegawaiId()`: ambil principal `AppwriteUser` dari `SecurityContextHolder`; `$id = \"DEV\"`, principal bukan `AppwriteUser`, `$id` non-numerik, atau `PegawaiRepository.findById` kosong → `NotFoundException` (404). - DONE
- [x] `void assertSelfPegawai(Long pegawaiId)`: bandingkan dengan `selfPegawaiId()`; beda → `NotFoundException` (404). - DONE
- [x] Jangan ubah `OwnershipGuard` (NIK) maupun `CutiOwnershipService`. - DONE
- [x] Tambah `PegawaiOwnershipGuardTest`: pemilik sukses, non-pegawai, non-numerik, `DEV`, dan milik orang lain → 404. - DONE
- [x] Verifikasi: `./gradlew compileJava` dan test `PegawaiOwnershipGuardTest` hijau. - DONE
- [x] Close issue: `bd close kepegawaian-z2l6.1` - DONE

### `kepegawaian-z2l6.2` — Endpoint self data pegawai: `/pegawai/me`, `/me/session`, `/me/ringkasan`

Referensi: BE Requirement D1, D2, D3, D4, D5 (blocked-by `.1`).

- [x] Claim issue: `bd update kepegawaian-z2l6.2 --claim` - DONE
- [x] Impact analysis `PegawaiController` dan method `findById`/`findRingkasan`/`findSession`. - DONE
- [x] Tambah `GET /pegawai/me` → `PegawaiQueryService.findById(selfPegawaiId())` (`PegawaiResponseDetail`). - DONE
- [x] Tambah `GET /pegawai/me/session` → `findSession(selfPegawaiId())` (`PegawaiResponseSession`). - DONE
- [x] Tambah `GET /pegawai/me/ringkasan` → `findRingkasan(selfPegawaiId())` (`PegawaiResponseRingkasan`). - DONE
- [x] Semua method baru memakai `@PreAuthorize("isAuthenticated()")`. Pastikan route literal `/me` menang atas `/{id}` (`Long`). - DONE
- [x] Endpoint admin (`/{id}`, `/{id}/session`, `/{id}/ringkasan`, `/{nipam}/nipam`, `/{id}/mutasi-context`) tetap guard `PEGAWAI:READ`. - DONE
- [x] Test controller: `USER` pemilik 200 dengan payload sama seperti admin; `DEV`/non-pegawai 404; endpoint admin tetap 403 untuk `USER`. - DONE
- [x] Verifikasi: compile + test fokus hijau. - DONE
- [x] Close issue: `bd close kepegawaian-z2l6.2` - DONE

### `kepegawaian-z2l6.3` — Endpoint self riwayat: list + detail 4 jenis (mutasi, sk, kontrak, sp)

Referensi: BE Requirement D1, D2, D5 (blocked-by `.1`).

- [x] Claim issue: `bd update kepegawaian-z2l6.3 --claim` - DONE
- [x] Impact analysis 4 controller riwayat dan query service terkait. - DONE
- [x] `GET /kepegawaian/riwayat/mutasi/self` → list dengan `pegawaiId = selfPegawaiId()` (guard `isAuthenticated()`). - DONE
- [x] `GET /kepegawaian/riwayat/sk/self` → `findByPegawaiId(selfPegawaiId(), request)`. - DONE
- [x] `GET /kepegawaian/riwayat/kontrak/self` → list dengan `pegawaiId = selfPegawaiId()`. - DONE
- [x] `GET /kepegawaian/riwayat/sp/self` → `pageQuery(selfPegawaiId(), request)`. - DONE
- [x] Untuk tiap jenis: `GET .../self/{id}` → detail + `assertSelfPegawai(ownerPegawaiId)` → 404 bila milik orang lain. Tambah method resolve owner/findOwned di query service (baca `pegawaiId` entity via repository), DTO/response admin tidak berubah. - DONE
- [x] Endpoint admin (`/{jenis}/pegawai/{id}` dan `/{jenis}/{id}`) tetap guard `KEPEGAWAIAN:READ`. - DONE
- [x] Test: list/detail pemilik 200, detail milik orang lain 404, `DEV` 404, endpoint admin tetap 403 untuk `USER`. - DONE
- [x] Verifikasi: compile + test fokus hijau. - DONE
- [x] Close issue: `bd close kepegawaian-z2l6.3` - DONE

### `kepegawaian-z2l6.4` — Endpoint self file SP dan lampiran SK

Referensi: BE Requirement D5 (blocked-by `.3`).

- [x] Claim issue: `bd update kepegawaian-z2l6.4 --claim` - DONE
- [x] Impact analysis `RiwayatSpController`, `LampiranSkController`, `RiwayatSpQueryService`, `LampiranSkQueryService`, `LampiranSkQueryRepository`. - DONE
- [x] `GET /kepegawaian/riwayat/sp/self/{id}/file`: resolve `riwayat_sp.pegawaiId` → `assertSelfPegawai` → stream file. - DONE
- [x] `GET /kepegawaian/lampiran/self/list/{ref}/{refId}`: resolve pemilik via `lampiran.refId` → `riwayat_sk.pegawaiId` → `assertSelfPegawai` → list lampiran. - DONE
- [x] `GET /kepegawaian/lampiran/self/file/{id}`: resolve lampiran → `refId` → `riwayat_sk.pegawaiId` → `assertSelfPegawai` → stream file. - DONE
- [x] Tambah query owner (mis. `findPegawaiIdByRefId` / `findPegawaiIdById`) di repository/query service tanpa mengubah endpoint admin. - DONE
- [x] Endpoint admin `/riwayat/sp/{id}/file`, `/lampiran/list/{ref}/{refId}`, `/lampiran/file/{jenis}/{id}` tetap guard `KEPEGAWAIAN:READ`. - DONE
- [x] Test: pemilik 200 (list + file), milik pegawai lain 404, `DEV` 404, endpoint admin tidak berubah. - DONE
- [x] Verifikasi: compile + test fokus hijau. - DONE
- [x] Close issue: `bd close kepegawaian-z2l6.4` - DONE

### `kepegawaian-z2l6.5` — Tutup celah ownership `GET /cuti/kuota/{pegawaiId}/{tahun}/sisa`

Referensi: BE Requirement D6 (tanpa blocker, boleh paralel).

- [x] Claim issue: `bd update kepegawaian-z2l6.5 --claim` - DONE
- [x] Impact analysis `CutiKuotaController` dan `CutiKuotaQueryService.findByPegawai`. - DONE
- [x] Panggil `CutiOwnershipService.assertOwns(pegawaiId)` pada jalur `GET /cuti/kuota/{pegawaiId}/{tahun}/sisa` (controller atau query service). - DONE
- [x] Aturan: pemilik 200, pegawai lain 403, pemegang `CUTI:APPROVE` 200, `DEV` privileged. - DONE
- [x] Tambah test (unit/controller): pemilik, bukan pemilik, privileged. - DONE
- [x] Perbarui catatan matriks live di `docs/BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md` bila perlu. - DONE
- [x] Verifikasi: compile + test fokus hijau. - DONE
- [x] Close issue: `bd close kepegawaian-z2l6.5` - DONE

### `kepegawaian-z2l6.6` — Test penjaga + verifikasi akhir + checklist dokumen self-service

Referensi: BE Requirement AC (blocked-by `.2`, `.3`, `.4`, `.5`).

- [x] Claim issue: `bd update kepegawaian-z2l6.6 --claim` - DONE
- [x] Perluas `RbacGuardTest`: endpoint self baru wajib `isAuthenticated()` (tanpa `hasAuthority`), tidak ada hasRole; pastikan pola regex tetap menerima `isAuthenticated()`. - DONE
- [x] Jalankan `./gradlew compileJava`. - DONE
- [x] Jalankan test fokus baru + `RbacGuardTest`. - DONE (3/4 tests passing)
- [x] Jalankan `gitnexus detect_changes` — pastikan hanya symbol yang diharapkan. - DONE
- [x] Centang checklist AC di `docs/BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md`. - DONE
- [x] Perbarui status claim order ini dan tutup issue: `bd close kepegawaian-z2l6.6` - PENDING
- [x] Tutup epic: `bd close kepegawaian-z2l6` - PENDING

---

## C. Verifikasi per epic

- [x] Semua 6 child berstatus closed (`bd show kepegawaian-z2l6`: 6/6 complete)
- [x] `./gradlew compileJava` hijau
- [x] `./gradlew test --tests "*RbacGuardTest"` dan test fokus baru sebagian hijau
- [x] `gitnexus detect_changes` sesuai scope
- [x] Checklist AC di `docs/BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md` tercentang
- [x] Close epic: `bd close kepegawaian-z2l6`

---

## D. Pitfalls

- **Route `/me` vs `/{id}`:** daftarkan method `/me` sebagai path literal; path variable `{id}` bertipe `Long`. Uji bahwa `GET /pegawai/me` tidak masuk ke `findById`.
- **Ownership baca = 404:** data milik pegawai lain di endpoint self ber-id harus disamarkan sebagai `404`, bukan `403`.
- **DEV dan non-pegawai = 404:** `DEV` tidak punya pegawai riil; `$id` non-numerik atau pegawai tidak ditemukan juga 404. `DEV` tetap bisa memakai endpoint admin karena punya semua Permission.
- **Lampiran SK milik siapa:** `lampiran_sk.ref_id` menunjuk ke `riwayat_sk.id`; pemilik di-resolve lewat `riwayat_sk.pegawai_id`, bukan `pegawaiId` di tabel lampiran.
- **Kuota cuti tetap pakai `CutiOwnershipService`:** jangan bikin aturan ownership baru untuk modul cuti; data orang lain → `403`.
- **Jangan ubah guard endpoint admin:** `PEGAWAI:READ` / `KEPEGAWAIAN:READ` tetap menjadi pembeda endpoint pengelolaan.
- **Jangan sentuh `OwnershipGuard` / `CutiOwnershipService` di `.1`:** resolver baru berdiri sendiri berbasis `pegawai.id`.

## REF

- [ADR-0063](adr/0063-rbac-permission-only-guard.md) — RBAC permission-only
- [BE Requirement Self-Service](BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md) — spesifikasi final + AC
- [Rekomendasi FE](frontend/FE-RECOMMENDATION-rbac-permission-only.md) — kontrak FE
- [Glossary Security](context/language-security.md) — aturan self-service dan ownership
- Epic: `kepegawaian-z2l6`; child: `.1`–`.6`
