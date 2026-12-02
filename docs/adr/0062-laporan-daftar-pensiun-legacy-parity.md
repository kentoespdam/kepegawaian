# 0062: Laporan Daftar Pensiun — Legacy Parity & Pola Lepas Tanggungan Anak

- **Status**: Accepted
- **Context**:
  Migrasi endpoint legacy `/report/daftarpensiun/bms` ke endpoint baru di `/laporan/kepegawaian/daftar_pensiun`. Di codebase saat ini sudah ada `/kepegawaian/riwayat/terminasi/calon-pensiun` (UI Terminasi) dan `PegawaiMapper` yang menyetel `tmtPensiun = tanggalLahir.plusYears(56)` pada tanggal 1 bulan yang sama, sedangkan legacy memfilter ulang tahun ke-56 di bulan target dan menghitung `TMT Pensiun = tanggalLahir + 673 bulan` (tanggal 1 bulan berikutnya) serta menyertakan status `DIRUMAHKAN`.

- **Decision**:
  1. **Pola Endpoint & Ekspor**: Mengikuti pola `lepas_tanggungan_anak` (`/laporan/kepegawaian/daftar_pensiun` dengan `GET ""`, `GET "/count"`, `GET "/excel"`), memakai parameter `EFilterLta` (`BULAN_INI`, `GTE_1`, `GTE_2`), dan ekspor sinkron jOOQ + Apache POI `.xlsx` (`template_daftar_pensiun.xlsx`, nama file `lap_daftar_pensiun.xlsx`, judul bulan dinamis mengikuti bulan target).
  2. **Kriteria & Kalkulasi Legacy**: Filter `statusPegawai = PEGAWAI`, `statusKerja IN (KARYAWAN_AKTIF, DIRUMAHKAN)`, dan `tanggalLahir + 56 tahun` jatuh pada bulan target; kolom `TMT PENSIUN` dihitung `tanggalLahir + 673 bulan` (tanggal 1 bulan berikutnya); `mkg` dan `mk` dihitung terhadap tanggal 1 bulan target.
  3. **Keamanan Join**: `JOIN` ke `JABATAN` dan `GOLONGAN`, sedangkan ke `PENDIDIKAN` (`is_latest = true`, `is_deleted = false`) + `JENJANG_PENDIDIKAN` menggunakan `LEFT JOIN` agar calon pensiun tanpa data pendidikan terakhir tidak hilang dari laporan.
  4. **Struktur Kolom & Urutan**: Mempertahankan 16 kolom legacy, format tanggal `dd.MM.yyyy`, dan urutan `JABATAN.LEVEL ASC, BIODATA.TANGGAL_LAHIR ASC`.

- **Consequences**:
  - Positif: Hasil laporan konsisten dengan aturan bisnis PDAM di legacy; API seragam dengan `lepas_tanggungan_anak`; aman dari hilangnya data jika pendidikan belum diisi.
  - Negatif / Mitigasi: `PegawaiMapper` dan `CalonPensiunQueryRepository` masih memakai `PEGAWAI.TMT_PENSIUN` (+56 tahun bulan yang sama) — perbedaan ini didokumentasikan dan dapat diselaraskan di task terpisah jika diperlukan.
