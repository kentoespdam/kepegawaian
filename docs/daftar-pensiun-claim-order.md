# Claim Order — Laporan Daftar Pegawai yang Akan Mendapatkan Hak Pensiun

Urutan claim `bd` untuk implementasi endpoint laporan daftar pensiun (`/laporan/kepegawaian/daftar_pensiun`, migrasi legacy `/report/daftarpensiun/bms`) mengikuti pola `lepas_tanggungan_anak` + aturan legacy.
Referensi: [ADR-0062](adr/0062-laporan-daftar-pensiun-legacy-parity.md) dan [Domain Glossary Pegawai](context/language-pegawai.md).
Hormati dependency. Claim satu-per-satu: `bd update <id> --claim` → kerjakan → `bd close <id>`.

**Aturan tetap:**
- Run impact analysis sebelum modifikasi kode.
- Target ukuran file modular: 150–250 LOC (Hard ceiling max 300 LOC).
- CQRS-lite: jOOQ `DSLContext` read-only (`@Transactional(readOnly = true)`) dengan Java `record` DTO.
- Run `detect_changes`, `make format`, `make lint`, dan `./gradlew test` sebelum commit.

---

## Epic
- **kepegawaian-n6b1** (P2) — [Daftar Pensiun] Laporan Daftar Pegawai yang Akan Mendapatkan Hak Pensiun (ADR-0062)

---

## Fase 1 — DTO, Mapper & CQRS jOOQ Repository
- [x] **kepegawaian-n6b1.1** (P2) — [Daftar Pensiun] DTO (`DaftarPensiunResponse`, `DaftarPensiunCountResponse`) & `DaftarPensiunRecordMapper`
  - Reuse `EFilterLta` (`BULAN_INI`, `GTE_1`, `GTE_2`) di `id.perumdamts.kepegawaian.dto.laporan.kepegawaian`.
  - Buat Java record `DaftarPensiunResponse` (16 kolom legacy + metadata sesuai ADR-0062) dan `DaftarPensiunCountResponse`.
  - Buat `DaftarPensiunRecordMapper` di `id.perumdamts.kepegawaian.mapper.laporan.kepegawaian`.
- [x] **kepegawaian-n6b1.2** (P2) — [Daftar Pensiun] `DaftarPensiunRepository` (jOOQ query + count, legacy parity) *(blocked-by kepegawaian-n6b1.1)*
  - Filter `PEGAWAI.STATUS_PEGAWAI = 2` (`PEGAWAI`), `PEGAWAI.STATUS_KERJA IN (1, 2)` (`DIRUMAHKAN`, `KARYAWAN_AKTIF`), `PEGAWAI.IS_DELETED = false`, dan `BIODATA.TANGGAL_LAHIR + 56 YEAR` jatuh pada bulan target.
  - `JOIN` `BIODATA`, `JABATAN`, `GOLONGAN`; `LEFT JOIN` `PENDIDIKAN` (`is_latest = true AND is_deleted = false`) + `JENJANG_PENDIDIKAN`.
  - Urutkan `JABATAN.LEVEL ASC, BIODATA.TANGGAL_LAHIR ASC`.
  - Hitung `tmtPensiun = tanggalLahir.plusMonths(673).withDayOfMonth(1)`, `mkg` (dari `tmtGolongan` ke tanggal 1 bulan target), dan `mk` (dari `tmtKerja` ke tanggal 1 bulan target).

## Fase 2 — Excel Template & Service
- [x] **kepegawaian-n6b1.3** (P2) — [Daftar Pensiun] Excel Template (`template_daftar_pensiun.xlsx`) & `DaftarPensiunService` *(blocked-by kepegawaian-n6b1.2)*
  - Buat `src/main/resources/templates/laporan/template_daftar_pensiun.xlsx` (16 kolom sesuai legacy `bms_daftar_pensiun` / `xls_bms`, A4 landscape).
  - Implementasi `DaftarPensiunService` (`@Transactional(readOnly = true)`: `fetch`, `count`, `exportExcel` dengan judul bulan target dinamis & format tanggal `dd.MM.yyyy`).

## Fase 3 — Controller Endpoint & Verification
- [x] **kepegawaian-n6b1.4** (P2) — [Daftar Pensiun] `LaporanDaftarPensiunController` (`/laporan/kepegawaian/daftar_pensiun`) *(blocked-by kepegawaian-n6b1.3)*
  - Buat controller di `id.perumdamts.kepegawaian.controllers.laporan.kepegawaian` dengan endpoint `GET ""`, `GET "/count"`, dan `GET "/excel"` (nama file `lap_daftar_pensiun.xlsx`).
  - Terapkan `@PreAuthorize("hasRole('ADMIN') or hasAuthority('" + AppPermission.Authority.LAPORAN_READ + "')")` dan parameter `EFilterLta` default `BULAN_INI`.
- [x] **kepegawaian-n6b1.5** (P2) — [Daftar Pensiun] Unit & Controller Tests + Quality Gates *(blocked-by kepegawaian-n6b1.4)*
  - Buat `DaftarPensiunServiceTest` dan `LaporanDaftarPensiunControllerTest`.
  - Jalankan quality gates: `make format`, `make lint`, `./gradlew test`, `./gradlew compileJava`.
