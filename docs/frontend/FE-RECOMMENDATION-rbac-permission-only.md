# Rekomendasi FE — RBAC Permission-Only (ADR-0063)

| Item | Nilai |
|------|-------|
| Untuk | Tim Frontend (`kepegawaian-fe`) |
| Tanggal | 2026-12-17 |
| Status | Rekomendasi perubahan — dikirim sebelum rilis backend RBAC permission-only |
| Referensi utama | [ADR-0063](../adr/0063-rbac-permission-only-guard.md) |
| Referensi pendukung | [Rencana implementasi](../plans/rbac-permission-only.md), [Glossary Security](../context/language-security.md), [Claim Order](../rbac-permission-only-claim-order.md) |
| Issue epic | `kepegawaian-txto` |

---

## 1. Ringkasan perubahan model akses

- **Permission adalah satu-satunya guard.** Endpoint, fitur, dan aksi hanya lolos bila user punya Permission yang dibutuhkan.
- **Role hanya shortcut/template.** Satu Role berisi kumpulan Permission. Admin memakai Role agar tidak memberi Permission satu per satu ke user.
- **Role `ADMIN` dan `SYSTEM` tidak lagi lolos otomatis.** User dengan Role `ADMIN` yang Permission-nya kosong akan ditolak (403).
- **Self-service tidak memakai Permission.** Aksi milik sendiri (profil sendiri, cuti sendiri, slip gaji sendiri) cukup login + ownership check.
- **Permission hanya lewat Role.** Tidak ada Permission langsung ke user.

---

## 2. Perubahan yang dirasakan FE

### 2.1 Gating menu wajib dari Permission

- Ambil daftar akses dari `GET /account/me`. Respons tetap berisi `roles` dan `permissions`.
- **Gunakan `permissions` saja untuk show/hide menu dan tombol.** Jangan cek `roles.includes('ADMIN')` atau role lain sebagai syarat akses.
- Jangan hardcode matriks Role → Permission di FE. Matriks bisa diubah admin kapan saja.
- FE tetap tidak perlu mengirim role, Permission, atau header khusus. Cukup Bearer token.

### 2.2 Matriks seed awal (bisa berubah oleh admin)

| Role | Permission |
|------|-----------|
| `ADMIN` | 20 Permission (semua) |
| `HRD` | 15 Permission operasional |
| `USER` | 0 Permission (hanya login + self-service) |
| `SYSTEM` | 2 Permission manajemen system |

Daftar 20 Permission:

| Domain | Permission |
|--------|-----------|
| MASTER | `MASTER:WRITE`, `MASTER:DELETE` |
| PEGAWAI | `PEGAWAI:READ`, `PEGAWAI:WRITE`, `PEGAWAI:DELETE` |
| KEPEGAWAIAN | `KEPEGAWAIAN:READ`, `KEPEGAWAIAN:WRITE`, `KEPEGAWAIAN:DELETE` |
| PROFIL | `PROFIL:READ`, `PROFIL:APPROVE` |
| CUTI | `CUTI:READ`, `CUTI:APPROVE`, `CUTI:WRITE` |
| PENGGAJIAN | `PENGGAJIAN:READ`, `PENGGAJIAN:WRITE`, `PENGGAJIAN:DELETE`, `PENGGAJIAN:PROCESS` |
| LAPORAN | `LAPORAN:READ` |
| SYSTEM | `SYSTEM:MANAGE_USER`, `SYSTEM:MANAGE_ROLE` |

Arti penting:
- `PROFIL:READ` = baca profil **semua pegawai**.
- `CUTI:READ` = baca cuti **semua pegawai**.
- `PENGGAJIAN:READ` = baca data penggajian dan slip **semua pegawai**.

---

## 3. Perubahan endpoint

### 3.1 Profil

| Fungsi | URL baru / URL lama | Guard |
|--------|---------------------|-------|
| Baca profil pengelolaan (Biodata, Kartu Identitas, Keahlian, Pelatihan, Keluarga, Pengalaman Kerja, Pendidikan, Lampiran) | **Pindah ke `/admin/profil/...`** (path domain sama seperti endpoint admin tulis yang sudah ada) | `PROFIL:READ` |
| Baca profil self-service | Tetap `/profil/...` | Login + ownership check (hanya data sendiri) |
| Tulis profil self-service | Tetap `/profil/...` | Login + ownership check; selalu masuk antrian approval |
| Tulis profil admin | Tetap `/admin/profil/...` | `PROFIL:APPROVE`; langsung stabil tanpa antrian |

Daftar domain baca yang pindah ke `/admin/profil/...`:
- `/admin/profil/biodata` (list, list semua, detail, dashboard, foto profil)
- `/admin/profil/kartu-identitas`
- `/admin/profil/keahlian`
- `/admin/profil/pelatihan`
- `/admin/profil/keluarga`
- `/admin/profil/pengalaman-kerja`
- `/admin/profil/pendidikan`
- `/admin/profil/lampiran` (file lampiran)

Catatan:
- Pemegang `PROFIL:READ` boleh membaca data semua pegawai.
- User tanpa `PROFIL:READ` (misalnya role `USER`) hanya bisa membaca data sendiri lewat `/profil/...`, walaupun memakai URL self.
- Halaman admin/HRD harus memakai URL `/admin/profil/...`.

### 3.2 Cuti

| Fungsi | URL | Guard |
|--------|-----|-------|
| Daftar semua cuti (index HRD/ADMIN) | Tetap `GET /cuti/pengajuan` | `CUTI:READ` |
| Baca cuti milik sendiri | Tetap endpoint self yang ada (mis. `GET /cuti/pengajuan/{pegawaiId}/pegawai`, `GET /cuti/pengajuan/{id}`) | Login + ownership check |
| Ajukan/ubah/klaim/batal cuti sendiri | Tetap endpoint self yang ada | Login + ownership check |
| Approve/reject cuti | Tetap endpoint approval yang ada | `CUTI:APPROVE` |

### 3.3 Slip gaji

| Fungsi | URL | Guard |
|--------|-----|-------|
| Unduh slip milik sendiri | Tetap `GET /penggajian/batch/master/{id}/slip-gaji` | Login + ownership check |
| Unduh slip semua pegawai | **Baru:** `GET /penggajian/batch/master/admin/{id}/slip-gaji` | `PENGGAJIAN:READ` |
| Riwayat penggajian milik sendiri | Tetap `GET /penggajian/batch/master/self` | Login-only |

Catatan: halaman admin/HRD yang mengunduh slip pegawai lain harus memakai URL `/admin/{id}/slip-gaji`. URL lama tetap ada untuk slip sendiri.

### 3.4 Data master dan referensi

- Baca data master tetap **login-only** (tanpa Permission).
- Tulis/hapus master tetap memakai `MASTER:WRITE` / `MASTER:DELETE`.

### 3.5 Data pegawai dan riwayat self-service

Endpoint self dipisah dari endpoint pengelolaan (ADR-0063). Endpoint self tidak memakai `{id}` untuk list; identitas diambil dari principal.

| Fungsi | URL self (login-only) | URL admin (guard Permission) |
|--------|----------------------|------------------------------|
| Data pegawai lengkap (Dashboard, Pengajuan Cuti) | `GET /pegawai/me` | `GET /pegawai/{id}` (`PEGAWAI:READ`) |
| Session (layout, `statusPegawai`) | `GET /pegawai/me/session` | `GET /pegawai/{id}/session` |
| Ringkasan | `GET /pegawai/me/ringkasan` | `GET /pegawai/{id}/ringkasan` |
| List riwayat | `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self` | `GET /kepegawaian/riwayat/{jenis}/pegawai/{id}` (`KEPEGAWAIAN:READ`) |
| Detail riwayat | `GET /kepegawaian/riwayat/{jenis}/self/{id}` | `GET /kepegawaian/riwayat/{jenis}/{id}` |
| File SP | `GET /kepegawaian/riwayat/sp/self/{id}/file` | `GET /kepegawaian/riwayat/sp/{id}/file` |
| List lampiran SK | `GET /kepegawaian/lampiran/self/list/{ref}/{refId}` | `GET /kepegawaian/lampiran/list/{ref}/{refId}` |
| File lampiran SK | `GET /kepegawaian/lampiran/self/file/{id}` | `GET /kepegawaian/lampiran/file/{jenis}/{id}` |

Catatan:
- `GET /account/me` tetap sumber identitas login (`id` = `pegawai.id`) dan tidak berubah.
- `/pegawai/me*` membalas `404` bila akun tidak terhubung ke data pegawai, akun `DEV`, atau `$id` non-numerik. Tampilkan "Akun ini tidak terhubung ke data pegawai" dari `404` ini, bukan dari `403`.
- Endpoint self ber-id (`.../self/{id}`, file) membalas `404` untuk data milik pegawai lain.
- Setelah endpoint self live, hapus workaround `resolveSelfFallback` di FE.
- Detail lengkap: [BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md](../BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md).

---

## 4. Permission yang dihapus atau tidak berlaku

| Nama lama | Status | Pengganti |
|-----------|--------|-----------|
| `PROFIL:UPDATE` | Dihapus dari katalog | Tulis profil sendiri cukup login + ownership check |
| `CUTI:CREATE` | Dihapus dari katalog | Pengajuan cuti sendiri cukup login + ownership check |
| `MASTER:READ` | Dihapus dari katalog | Baca master cukup login |
| `PENGGAJIAN_SLIP_READ` | Tidak pernah ada di enum resmi | Slip sendiri login + ownership; slip semua pegawai pakai `PENGGAJIAN:READ` |

Jangan menampilkan menu berdasarkan nama Permission yang sudah dihapus. Jika FE menyimpan daftar Permission konstan, perbarui daftarnya.

---

## 5. Perilaku error

| Kode | Arti |
|------|------|
| 401 | Belum login atau token tidak valid/kedaluwarsa |
| 403 | Sudah login tetapi tidak punya Permission yang dibutuhkan, atau mencoba menulis data pegawai lain (ownership) |
| 404 | Data tidak ada, atau sengaja disamarkan karena milik pegawai lain pada jalur baca ownership |

Jangan menyimpulkan "boleh akses" dari 404. Pada jalur ownership, 404 bisa berarti data milik orang lain.

---

## 6. Checklist aksi FE

- [ ] Ubah helper akses agar gating menu/tombol hanya memakai daftar `permissions` dari `GET /account/me`.
- [ ] Hapus ketergantungan pada `roles` untuk show/hide (termasuk asumsi "ADMIN selalu boleh").
- [ ] Ubah URL baca profil halaman admin/HRD ke `/admin/profil/...`.
- [ ] Ubah URL unduh slip halaman admin/HRD ke `/penggajian/batch/master/admin/{id}/slip-gaji`.
- [ ] Pastikan halaman self-service tetap tampil untuk semua user yang login.
- [ ] Pindahkan data pegawai sendiri ke `/pegawai/me*`; riwayat sendiri ke `/kepegawaian/riwayat/{jenis}/self*`; lampiran SK ke `/kepegawaian/lampiran/self/*`; hapus `resolveSelfFallback` setelah BE live.
- [ ] Hapus penggunaan Permission `PROFIL:UPDATE`, `CUTI:CREATE`, `MASTER:READ`, `PENGGAJIAN_SLIP_READ`.
- [ ] Sesuaikan menu HRD dengan 15 Permission seed (master write/delete, pegawai write/delete, kepegawaian write/delete, profil approve, cuti approve/write, penggajian read, laporan read).
- [ ] Uji skenario:
  - `USER` (tanpa Permission): hanya self-service; halaman admin/approval 403.
  - `HRD`: fitur operasional sesuai 15 Permission; manajemen system 403.
  - `ADMIN`: semua fitur sesuai 20 Permission; tetap butuh Permission (bukan role).
  - `DEV`: default semua Permission; dengan override Permission terbatas, endpoint di luar daftar 403.
- [ ] Jangan hardcode matriks Role → Permission; ambil Permission dari `/account/me`.
- [ ] Jangan mengirim role/Permission/header khusus dari FE ke backend.

---

## 7. Catatan rilis

- Rilis backend beserta migrasi V45 lebih dulu. Setelah itu FE memakai kontrak baru.
- Perubahan yang menyempit (sengaja): role `USER` tidak lagi punya Permission baca. Pegawai biasa hanya melihat data dan slip milik sendiri. Pastikan halaman pegawai memakai endpoint self.
- Role `ADMIN` tidak lagi otomatis lolos. Jika admin mencabut Permission dari role, menu dan akses ikut berubah.
- Kontrak `GET /account/me` tidak berubah bentuk: tetap mengembalikan daftar role dan daftar Permission. Yang berubah hanya cara FE memakainya: gating dari Permission, bukan role.
- Untuk detail desain, baca ADR-0063; untuk urutan pengerjaan backend, baca claim order `docs/rbac-permission-only-claim-order.md`.
