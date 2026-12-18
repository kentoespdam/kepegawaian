# FE Guide — RBAC Permission-Only (ADR-0063)

> Dokumen **pembelajaran** untuk tim **Frontend**: menjelaskan model RBAC permission-only yang berlaku setelah ADR-0063, dan apa dampaknya pada cara FE membangun UI berbasis akses.

| Item | Nilai |
|------|-------|
| Branch | `rewrite/master-cqrs` |
| Tanggal | 2026-12-17 |
| Status | ✅ **Permission-only** — Role bukan guard; Permission satu-satunya guard |
| ADR | [ADR-0063](../adr/0063-rbac-permission-only-guard.md) (menggantikan pola dual-mode ADR-0037) |
| Dokumen terkait | [FE-CONTRACT-profil-update-approval-rbac.md](./FE-CONTRACT-profil-update-approval-rbac.md) (kontrak API), [FE-RECOMMENDATION-rbac-permission-only.md](./FE-RECOMMENDATION-rbac-permission-only.md), [Plan RBAC](../plans/rbac-permission-per-role.md) |
| Issue epic | `kepegawaian-txto` |

---

## 1. Latar Belakang — Dari Dual Mode ke Permission-Only

Sebelumnya backend memakai **dual-mode**: guard berbentuk `hasRole('ADMIN') or hasAuthority('...')`, sehingga Role `ADMIN` dan `SYSTEM` selalu lolos otomatis.

ADR-0063 menghapus pola itu:

- **Permission adalah satu-satunya guard.** Controller hanya memakai `hasAuthority('DOMAIN:ACTION')`; tidak ada lagi cabang `hasRole` di `@PreAuthorize`.
- **Role tidak memberi akses langsung.** Role hanya **shortcut/template** kumpulan Permission. Role `ADMIN` dan `SYSTEM` tidak punya bypass otomatis — kalau Permission-nya kosong, akses ditolak (403).
- **Self-service tidak memakai Permission.** Aksi milik sendiri (profil sendiri, cuti sendiri, slip gaji sendiri) cukup **login + ownership check**.

---

## 2. Konsep Inti: Role vs Permission

| Istilah | Sumber | Contoh | Ciri |
|---------|--------|--------|------|
| **Role** | Appwrite (`prefs.roles`) | `ADMIN`, `HRD`, `USER`, `SYSTEM` | Template pengelompokan Permission; **bukan guard** |
| **Permission** | MariaDB (`pref_permission` + `pref_role_permission`) | `CUTI:APPROVE`, `MASTER:WRITE` | Satu-satunya guard endpoint/aksi |

**Aturan union**: Permission user = **gabungan (union)** semua Permission dari semua Role-nya. Role tanpa Permission di matriks → user tetap login, tetapi tidak mendapat Permission apa pun dari Role itu.

### Bagaimana server memutuskan akses (di luar kendali FE)

```
Request JWT masuk
  └── JwtAuthFilter
        ├── validasi token Appwrite → identitas user
        ├── baca roles dari prefs.roles  (["ADMIN", "HRD"])
        ├── query Permission dari MariaDB untuk role-role tsb
        └── inject ke Spring: CUTI:APPROVE, MASTER:WRITE, ...  (+ ROLE_xxx untuk info)

Controller
  └── @PreAuthorize("hasAuthority('CUTI:APPROVE')")
        → lolos hanya bila authority tersebut ada
```

> ⚠️ **Poin kunci untuk FE**: proses ini **sepenuhnya di server**. FE **tidak perlu dan tidak boleh** mengirim Permission, Role, atau header khusus (mis. `X-Role`) ke backend. Satu-satunya yang FE kirim adalah token. Backend yang memutuskan 200/401/403.

---

## 3. Pola Guard yang Dipakai Backend

Sekarang hanya ada dua pola:

```java
// 1. Permission-only — semua endpoint pengelolaan/bisnis
@PreAuthorize("hasAuthority('CUTI:APPROVE')")
@PreAuthorize("hasAuthority('PROFIL:READ')")
@PreAuthorize("hasAuthority('SYSTEM:MANAGE_ROLE')")

// 2. Login-only — tanpa guard Permission, cukup sesi aktif
//    Contoh: baca data referensi master, self-service cuti
//    (WebSecurity anyRequest().authenticated() + ownership check di service)
```

Contoh nyata di kode:

| File / area | Guard |
|-------------|-------|
| `CutiApprovalController.java` | `hasAuthority('CUTI:APPROVE')` |
| `GajiBatchRootController.java` (proses gaji) | `hasAuthority('PENGGAJIAN:PROCESS')` |
| `LaporanDnpController.java` | `hasAuthority('LAPORAN:READ')` |
| `PrefRoleController.java` (manajemen role) | `hasAuthority('SYSTEM:MANAGE_ROLE')` |
| `AdminBiodataController.java` (baca pengelolaan profil) | `hasAuthority('PROFIL:READ')` |
| `AdminPendidikanController.java` (tulis admin profil) | `hasAuthority('PROFIL:APPROVE')` |

### Status per modul (semua ✅ permission-only)

| Modul | Permission yang di-enforce |
|-------|----------------------------|
| master | `MASTER:WRITE`, `MASTER:DELETE` (baca = login-only) |
| pegawai | `PEGAWAI:READ`, `PEGAWAI:WRITE`, `PEGAWAI:DELETE` |
| kepegawaian | `KEPEGAWAIAN:READ`, `KEPEGAWAIAN:WRITE`, `KEPEGAWAIAN:DELETE` |
| profil | `PROFIL:READ` (baca admin), `PROFIL:APPROVE` (tulis admin); self-service login + ownership |
| cuti | `CUTI:READ`, `CUTI:WRITE`, `CUTI:APPROVE`; pengajuan/ubah/klaim/batal sendiri login + ownership |
| penggajian | `PENGGAJIAN:READ`, `PENGGAJIAN:WRITE`, `PENGGAJIAN:DELETE`, `PENGGAJIAN:PROCESS`; slip sendiri login + ownership |
| laporan | `LAPORAN:READ` |
| system | `SYSTEM:MANAGE_USER`, `SYSTEM:MANAGE_ROLE` |

---

## 4. Tiga Kelompok Akses — Penting untuk UX FE

### Kelompok 1 — Permission-only (pengelolaan data & aksi bisnis)

Akses = **memegang Permission** yang disebut guard (mis. `CUTI:READ`, `PROFIL:APPROVE`).

- Role `ADMIN` tidak otomatis lolos; user harus punya Permission lewat Role-nya.
- Role lain (mis. `HRD`) juga lolos sesuai Permission yang ter-seed di Role-nya.
- **Implikasi FE**: gate menu/tombol hanya dari daftar `permissions` di `GET /account/me`. Jangan cek role apa pun.

### Kelompok 2 — Login-only (cukup sesi aktif, TANPA Permission)

| Jalur | Contoh endpoint |
|-------|-----------------|
| Baca data master (referensi) | `GET /master/*` (jabatan, organisasi, golongan, jenis-*, dll.) — `MASTER:READ` dihapus |
| Cuti self-service (create/update/klaim/batal) | `POST/PUT/DELETE /cuti/pengajuan/...` — `CUTI:CREATE` dihapus; **plus ownership check** |
| Baca cuti milik sendiri | `GET /cuti/pengajuan/{pegawaiId}/pegawai`, `GET /cuti/pengajuan/{id}` |
| Profil self-service (baca/tulis) | `/profil/...` — baca login-only, tulis login + ownership, selalu masuk antrian approval |
| Slip gaji milik sendiri | `GET /penggajian/batch/master/{id}/slip-gaji` — login + ownership |
| Riwayat penggajian sendiri | `GET /penggajian/batch/master/self` — login-only |
| Referensi lintas modul | `GET /cuti/jenis*`, `GET /penggajian/tunjangan`, `GET /cuti/pengajuan/{tgl}/{tgl}/total-hari-kerja` |
| Data pegawai milik sendiri | `GET /pegawai/me`, `GET /pegawai/me/session`, `GET /pegawai/me/ringkasan` — login + identitas principal (`404` bila bukan pegawai/`DEV`) |
| Riwayat kepegawaian milik sendiri | `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self`, `.../self/{id}`, `/sp/self/{id}/file`, `GET /kepegawaian/lampiran/self/list/{ref}/{refId}`, `/lampiran/self/file/{id}` — login + ownership (`404`) |

**Implikasi FE**:
- Dropdown data referensi boleh ditampilkan untuk **semua user yang login** — jangan gate dengan Permission.
- Form pengajuan cuti dan halaman profil self boleh tampil untuk semua pegawai yang login; server tetap menegakkan ownership check.
- Halaman pengelolaan profil memakai `/admin/profil/...` (`PROFIL:READ` untuk baca, `PROFIL:APPROVE` untuk tulis).
- Halaman pengelolaan slip memakai `/penggajian/batch/master/admin/{id}/slip-gaji` (`PENGGAJIAN:READ`).

### Kelompok 3 — Login + ownership check (self-service)

Baca/tulis data sendiri tetap bisa diakses semua user login, tetapi server membatasi ke data milik principal:

- Baca profil sendiri via `/profil/...`; target milik orang lain → 404 (disamarkan).
- Tulis profil sendiri via `/profil/...`; target milik orang lain → 403, dan perubahan selalu masuk antrian approval.
- Baca cuti sendiri dan unduh slip sendiri; target milik orang lain → 403/404 sesuai jalur.
- Baca data pegawai & riwayat sendiri lewat endpoint self tanpa `{id}` (`/pegawai/me*`, `/kepegawaian/riwayat/*/self*`); `404` di `/pegawai/me` berarti akun tidak terhubung ke data pegawai.

---

## 5. Katalog Permission & Matriks Seed

Katalog final: **20 Permission**, semuanya di-enforce ≥1 controller (0 zombie).

| Permission | Arti |
|------------|------|
| `MASTER:WRITE`, `MASTER:DELETE` | Kelola data master (baca = login-only) |
| `PEGAWAI:READ` | Baca data pegawai |
| `PEGAWAI:WRITE`, `PEGAWAI:DELETE` | Kelola data pegawai |
| `KEPEGAWAIAN:READ` | Baca SK, mutasi, kontrak, SP |
| `KEPEGAWAIAN:WRITE`, `KEPEGAWAIAN:DELETE` | Kelola SK, mutasi, kontrak, SP |
| `PROFIL:READ` | Baca profil semua pegawai (lewat `/admin/profil/...`) |
| `PROFIL:APPROVE` | Tulis langsung/approve perubahan profil |
| `CUTI:READ` | Baca data cuti semua pegawai |
| `CUTI:APPROVE` | Approve/reject cuti |
| `CUTI:WRITE` | Kelola jenis/kuota cuti |
| `PENGGAJIAN:READ` | Baca data penggajian dan slip semua pegawai |
| `PENGGAJIAN:WRITE`, `PENGGAJIAN:DELETE` | Kelola komponen gaji |
| `PENGGAJIAN:PROCESS` | Proses batch gaji |
| `LAPORAN:READ` | Baca laporan |
| `SYSTEM:MANAGE_USER` | CRUD user Appwrite |
| `SYSTEM:MANAGE_ROLE` | CRUD role + assign Permission |

### Matriks seed awal (V45)

| Role | Permission |
|------|-----------|
| `ADMIN` | 20 Permission (semua) |
| `HRD` | 15 Permission operasional |
| `USER` | 0 Permission (hanya login + self-service) |
| `SYSTEM` | 2 Permission (`SYSTEM:MANAGE_USER`, `SYSTEM:MANAGE_ROLE`) |

> ⚠️ Matriks ini **bisa berubah runtime** via API assign/revoke Permission. Jangan hardcode matriks di FE — ambil dari `GET /account/me` (section 7).

---

## 6. Perilaku Error yang Perlu Dikenali FE

| Kode | Arti | Kapan |
|------|------|-------|
| **401** | Tidak login / token invalid | Token hilang/kedaluwarsa |
| **403** | Login tapi tidak punya Dashboard/Permission yang dibutuhkan, atau melanggar ownership saat menulis | Guard Permission-only atau ownership check menolak |
| **404** | Data tidak ada **atau** sengaja disamarkan | Ownership read: target milik orang lain → 404 (bukan 403) agar tidak bocor info |

> ⚠️ **Jangan infer "boleh akses" dari 404.** Pada jalur ownership, 404 bisa berarti "data orang lain" — itu desain, bukan bug. FE cukup tampilkan "tidak ditemukan".

---

## 7. Membangun UI Berbasis Akses: `GET /account/me`

Endpoint ini adalah **satu-satunya sumber kebenaran** untuk show/hide menu:

```http
GET /api/account/me
```

```json
{
  "status": 200, "statusText": "OK", "errors": [], "message": "Data Found",
  "data": {
    "id": "123",
    "name": "Budi Santoso",
    "roles": ["ADMIN", "HRD"],
    "permissions": ["MASTER:DELETE", "PEGAWAI:READ", "PROFIL:APPROVE"]
  },
  "timestamp": "2026-12-17 14:30:00"
}
```

- `roles` dan `permissions` ter-sort; `permissions` = union sesuai matriks DB saat itu.
- Butuh login (Bearer token; di dev pakai DevUser dengan Permission dari konfigurasi/ semua Permission).

### Aturan emas FE

1. **Gunakan `permissions` saja untuk gating menu/tombol.** Jangan hardcode per user dan jangan cek `roles.includes('ADMIN')`.
2. **Role `ADMIN`/`SYSTEM` tidak otomatis lolos.** Kalau `permissions` kosong, menu terkait tidak muncul dan backend menolak (403).
3. **UI hide hanyalah UX — keamanan di server.** Backend tetap menolak akses yang tidak berhak.
4. **Login-only (Kelompok 2)**: jangan sembunyikan berdasarkan Permission. Tampilkan untuk semua yang login.
5. **Self-service (Kelompok 3)**: tampilkan untuk semua yang login; tangani 403/404 ownership.

---

## 8. Checklist Praktis Tim FE

- [ ] Refactor logika akses ke helper berbasis `permissions` dari `GET /account/me`; hapus cek role.
- [ ] Sembunyikan/tampilkan menu per Permission (`CUTI:APPROVE`, `PROFIL:READ`, `PROFIL:APPROVE`, `PENGGAJIAN:PROCESS`, `LAPORAN:READ`, `SYSTEM:MANAGE_*`, dst.).
- [ ] Halaman baca profil admin/HRD pakai `/admin/profil/...`; halaman self tetap `/profil/...`.
- [ ] Halaman unduh slip admin/HRD pakai `/penggajian/batch/master/admin/{id}/slip-gaji`; slip sendiri tetap `/{id}/slip-gaji`.
- [ ] Pastikan dropdown data referensi **tidak** di-gate Permission — cukup login.
- [ ] Form pengajuan cuti dan halaman self tampil untuk semua pegawai login; siapkan handling **403** (bukan miliknya) dan **404** (ownership read).
- [ ] Ganti pemanggilan data pegawai sendiri dari `/pegawai/{id}*` ke `/pegawai/me*`; riwayat sendiri ke `/kepegawaian/riwayat/{jenis}/self*` dan lampiran SK ke `/kepegawaian/lampiran/self/*`.
- [ ] Hapus fallback sementara `resolveSelfFallback` setelah endpoint self live; tampilkan "Akun ini tidak terhubung ke data pegawai" saat `/pegawai/me` membalas `404`.
- [ ] Hapus penggunaan nama lama `PROFIL:UPDATE`, `CUTI:CREATE`, `MASTER:READ`, `PENGGAJIAN_SLIP_READ`.
- [ ] Jangan kirim field/header `role` atau `permission` dari FE ke backend — server yang memutuskan.

---

## 9. FAQ

**Q: Apakah FE perlu mengirim Permission saat memanggil API?**
Tidak. Semua inflation Permission dilakukan server dari token. FE cukup kirim Bearer token.

**Q: Kenapa user dengan role `ADMIN` bisa kena 403?**
Karena Role bukan guard. User hanya lolos bila memegang Permission yang diminta. Cek daftar `permissions` dari `GET /account/me`.

**Q: Kenapa read master tidak butuh Permission?**
Keputusan desain: data referensi boleh dipakai siapa pun yang login. Tulis/hapus master tetap butuh `MASTER:WRITE`/`MASTER:DELETE`.

**Q: Apa bedanya 403 dan 404 di jalur cuti/profil self-service?**
403 = bukan milikmu saat menulis (create/update/klaim/batal). 404 = bukan milikmu saat membaca — sengaja disamarkan agar tidak bisa "menebak" data pegawai lain.

**Q: Apakah ada endpoint yang aksesnya menyempit dibanding dulu?**
Ada, disengaja: role `USER` kini tanpa Permission sehingga tidak lagi bisa membaca data bisnis/all-slip lewat endpoint admin; role `ADMIN` juga tidak lagi otomatis lolos. Semua pengelolaan wajib lewat Permission; self-service tetap login + ownership.

**Q: Role `PENGGAJIAN` di seed lama tidak ada Permission-nya, gimana?**
Benar — Role itu tidak memberi Permission apa pun. Tambahkan Permission ke Role tersebut lewat API manajemen role bila diperlukan.
