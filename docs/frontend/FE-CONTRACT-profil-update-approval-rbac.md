# FE Contract — Profil Update Approval & RBAC Permission per Role

> Dokumen kontrak untuk tim **Frontend**: perubahan Backend yang memengaruhi cara FE memanggil API, membaca respons, dan me-render UI.

| Item | Nilai |
|------|-------|
| Branch | `rewrite/master-cqrs` |
| Commit | `221f497e` (HEAD — self/admin 6 modul profil) — semua seri RBAC/profil ter-push |
| Tanggal | 2026-12-17 |
| ADR | [ADR-0063](../adr/0063-rbac-permission-only-guard.md) (permission-only) · [ADR-0037](../adr/0037-rbac-permission-per-role-didb-mariadb.md) · [ADR-0038](../adr/0038-profil-endpoint-split-admin-vs-selfservice.md) |
| Issue | `kepegawaian-txto` (RBAC permission-only — ✅ closed) · `kepegawaian-9b6l` (RBAC — ✅ closed) · `kepegawaian-qp0m` (default roles — ✅ closed) · `kepegawaian-huis` (split profil — ✅ closed) · `kepegawaian-y5vt` (seed V31 — ✅ closed) · `kepegawaian-nilt` (`GET /account/me` — ✅ closed) · `kepegawaian-3blf` (ownership check self — ✅ closed) · `kepegawaian-jiv4` (ownership read self — ✅ closed) · `kepegawaian-t3s3` (antrian approval — ⏳ OPEN) |

---

## Status Perubahan

| Perubahan | Status | Dampak FE |
|-----------|--------|-----------|
| RBAC infrastructure: permission granular per role | ✅ **LIVE** | Role management API baru + field `permissions` di respons role |
| User provisioning: role default `[ADMIN, USER]` → `[USER]` | ✅ **LIVE** | User baru **tidak lagi** dapat role `ADMIN` |
| Dev User: dapat semua permission | ✅ **LIVE** | Hanya untuk environment dev, tidak relevan di prod |
| Enforcement permission di controller (`hasAuthority`) | ✅ **LIVE** (permission-only, ADR-0063) | Endpoint pengelolaan hanya memakai `hasAuthority`; self-service memakai `isAuthenticated()` + ownership. Tidak ada lagi cabang `hasRole` — Role `ADMIN`/`SYSTEM` tidak otomatis lolos |
| Endpoint split profil — biodata + 6 modul lain | ✅ **LIVE** (kepegawaian-huis) | **BREAKING**: `PATCH /profil/biodata/{id}` lama DIHAPUS — FE wajib routing per halaman (section 5) |
| Seed permission matrix (V45) | ✅ **LIVE** | Katalog final 20 Permission: `ADMIN`=20, `HRD`=15, `SYSTEM`=2, `USER`=0 (hanya login + self-service) — HRD bisa write/delete master + `PATCH /admin/profil/{id}` (section 2.4) |
| `GET /account/me` | ✅ **LIVE** (kepegawaian-nilt) | Endpoint baru: roles + permissions user login untuk UI berbasis permission (section 1) |

> ⚠️ **Poin kunci**: sesuai ADR-0063, **Permission adalah satu-satunya guard**; Role hanya template kumpulan Permission dan tidak pernah dipakai di `@PreAuthorize`. Role `ADMIN`/`SYSTEM` tidak otomatis lolos — gating menu/tombol fe hanya dari `permissions` (`GET /account/me`). Lihat juga [Rekomendasi FE](./FE-RECOMMENDATION-rbac-permission-only.md).

---

## 1. Konsep: Role vs Permission

- **Role** (Appwrite `prefs.roles`): label seperti `ADMIN`, `HRD`, `USER`, `SYSTEM`, `PENGGAJIAN`.
- **Permission**: unit akses granular format `{ENTITY}:{ACTION}` (mis. `CUTI:APPROVE`, `MASTER:DELETE`), disimpan di MariaDB, terikat ke Role.
- Satu user dengan banyak role mendapat **union** semua permission dari semua role-nya.
- Di sisi server, authority yang di-inject ke setiap request: `ROLE_<nama role>` **dan** string permission `ENTITY:ACTION` (tanpa prefix).

### Katalog Permission (20)

| Permission | Arti |
|------------|------|
| `MASTER:WRITE` / `MASTER:DELETE` | Master data (baca = login-only) |
| `PEGAWAI:READ` / `PEGAWAI:WRITE` / `PEGAWAI:DELETE` | Data pegawai |
| `KEPEGAWAIAN:READ` / `KEPEGAWAIAN:WRITE` / `KEPEGAWAIAN:DELETE` | SK, mutasi, kontrak, SP |
| `PROFIL:READ` / `PROFIL:APPROVE` | Profil: baca semua pegawai lewat `/admin/profil/...` / tulis langsung tanpa antrian |
| `CUTI:READ` / `CUTI:APPROVE` / `CUTI:WRITE` | Cuti: baca semua / approve-reject / kelola jenis-kuota |
| `PENGGAJIAN:READ` / `PENGGAJIAN:WRITE` / `PENGGAJIAN:DELETE` / `PENGGAJIAN:PROCESS` | Penggajian |
| `LAPORAN:READ` | Laporan |
| `SYSTEM:MANAGE_USER` / `SYSTEM:MANAGE_ROLE` | Manajemen user & role |

> Nama lama yang dihapus: `MASTER:READ`, `PROFIL:UPDATE`, `CUTI:CREATE`, `PENGGAJIAN_SLIP_READ`.

> **Sudah tersedia — `GET /account/me`** (envelope `SingleResult`):
> ```json
> {
>   "status": 200, "statusText": "OK", "errors": [], "message": "Data Found",
>   "data": {
>     "id": "123",
>     "name": "Budi Santoso",
>     "roles": ["ADMIN", "HRD"],
>     "permissions": ["MASTER:DELETE", "PEGAWAI:READ", "PROFIL:APPROVE"]
>   },
>   "timestamp": "2026-08-12 14:30:00"
> }
> ```
> - `roles` dan `permissions` sudah ter-sort. `permissions` = union dari semua role user (hasil inflation per request, sesuai matrix DB saat itu).
> - Endpoint ini butuh login (Bearer token / DevUser di dev). Pakai untuk show/hide menu berbasis permission.

---

## 2. RBAC — Endpoint Baru (✅ LIVE)

Semua endpoint di bawah diproteksi **permission-only** (ADR-0063): `@PreAuthorize("hasAuthority('SYSTEM:MANAGE_USER')")` atau `@PreAuthorize("hasAuthority('SYSTEM:MANAGE_ROLE')")` — hanya pemegang Permission tersebut (seed: `ADMIN` punya keduanya, `SYSTEM` punya keduanya). Role tidak punya bypass otomatis.

**Guard per area:**

| Area | Permission |
|------|------------|
| `/system/users/*` | `SYSTEM:MANAGE_USER` |
| `/system/roles/*` dan `/system/permissions` | `SYSTEM:MANAGE_ROLE` |

> ⚠️ **Perubahan**: `GET /system/roles*` dan `GET /system/users` yang tadinya terbaca semua user authenticated kini **di-guard** (SYSTEM + pemegang permission) — ini perbaikan keamanan (sebelumnya permission matrix semua role bocor ke user biasa).

### 2.1 `GET /system/permissions` — list semua permission

```http
GET /api/system/permissions
Authorization: Bearer <jwt>
```

Respons (envelope `ListResult`):
```json
{
  "status": 200,
  "statusText": "OK",
  "errors": [],
  "message": "Data found!",
  "data": [
    { "name": "CUTI:APPROVE" },
    { "name": "MASTER:WRITE" }
  ],
  "timestamp": "2026-08-12 14:30:00"
}
```

> ⚠️ List kosong → HTTP **404** dengan `message: "Data not found!"` (perilaku bawaan `ListResult`).

### 2.2 `POST /system/roles/{roleId}/permissions/{permName}` — assign permission ke role

```http
POST /api/system/roles/HRD/permissions/PROFIL:APPROVE
```

| Kode | Kasus |
|------|-------|
| 201 | Berhasil — `SavedResult` (`message: "Data saved successfully"`) |
| 404 | Role atau permission tidak ditemukan |
| 409 | Permission sudah ter-assign ke role tersebut |
| 403 | Bukan role `SYSTEM` |

### 2.3 `DELETE /system/roles/{roleId}/permissions/{permName}` — revoke permission dari role

```http
DELETE /api/system/roles/HRD/permissions/PROFIL:APPROVE
```

| Kode | Kasus |
|------|-------|
| 200 | Berhasil — `DeletedResult` (`message: "Data berhasil dihapus"`) |
| 404 | Role/permission tidak ada, atau permission tidak ter-assign ke role tsb |
| 403 | Bukan role `SYSTEM` |

### 2.4 Perubahan respons `GET /system/roles` — field `permissions` & `description` baru

Endpoint role (`GET /system/roles`, `GET /system/roles/list`, `GET /system/roles/{id}`) kini mengembalikan **field tambahan `permissions`** (relasi DB) dan **`description`** (label role, nullable):

```json
// Sesudah
{
  "id": "HRD",
  "description": "Petugas kepegawaian (operasional minus SYSTEM:*)",
  "permissions": [
    { "name": "PROFIL:APPROVE" },
    { "name": "CUTI:APPROVE" }
  ]
}
```

- Field `permissions` bisa kosong (`[]`) jika role belum punya permission; `description` bisa `null`.
- Ini perubahan **additive** — FE lama tetap jalan.

### 2.5 Endpoint baru manajemen role

**`PUT /system/roles/{id}`** — update `description` role:

```http
PUT /api/system/roles/HRD
Content-Type: application/json
{ "description": "Petugas kepegawaian" }
```

| Kode | Kasus |
|------|-------|
| 200 | Berhasil — `SavedResult` |
| 404 | Role tidak ditemukan |
| 403 | Bukan SYSTEM / tanpa `SYSTEM:MANAGE_ROLE` |

**`DELETE /system/roles/{id}`** — hapus role (hard delete + hapus baris join permission):

```http
DELETE /api/system/roles/HRD
```

| Kode | Kasus |
|------|-------|
| 200 | Berhasil — `DeletedResult` |
| 404 | Role tidak ditemukan |
| **409** | Role **`SYSTEM`** atau **`ADMIN`** — tidak boleh dihapus (bootstrap/proteksi) |
| 403 | Bukan SYSTEM / tanpa `SYSTEM:MANAGE_ROLE` |

> ⚠️ Konsekuensi hapus role: user yang masih memegang role di prefs Appwrite **tetap bisa login** tetapi **kehilangan semua Permission** dari role itu; tidak ada bypass role. Tidak ada rename role — rename = buat baru + reassign + hapus lama.

**`POST /system/roles`** — body berubah menjadi `{ "id": "ROLE_X", "description": "..." }` (tidak lagi menerima entity mentah / field `permissions`). Assign permission hanya lewat endpoint 2.2–2.3.

**`GET /system/roles/{id}`** — diperbaiki: exact match, respons `SingleResult` (bukan list), `404` jika tidak ada.

> **Seed matrix (V45, permission-only ADR-0063):** katalog **20 permission**. `ADMIN`=20 (semua), `HRD`=15 (operasional), `SYSTEM`=2 (`SYSTEM:MANAGE_USER`, `SYSTEM:MANAGE_ROLE`), `USER`=0 (hanya login + self-service). Implikasi:
> - HRD bisa akses **write/delete master** (`MASTER:WRITE/DELETE`), **write/delete pegawai** (`PEGAWAI:WRITE/DELETE`), **`PATCH /admin/profil/{id}`** (`PROFIL:APPROVE`), kelola **jenis/kuota cuti** (`CUTI:WRITE`), **laporan** (`LAPORAN:READ`).
> - `USER` (pegawai biasa) tidak punya Permission; hanya bisa self-service (profil sendiri, cuti sendiri, slip sendiri) lewat login + ownership check.
> - ✅ **Pengajuan cuti (create/update/klaim/batal) = login-only + ownership check** — TANPA permission: semua pegawai bersesi aktif berhak mengusulkan cuti sendiri. Server me-resolve identitas dari principal (`CutiOwnershipService`, ADR-0038): non-pemegang `CUTI:APPROVE` yang mencoba `pegawaiId` milik orang lain → **403**. `CUTI:CREATE` dihapus dari katalog (V35). Baca daftar/detail cuti milik sendiri (`GET /cuti/pengajuan/{pegawaiId}/pegawai`, `GET /cuti/pengajuan/{id}`) juga login-only + di-scope ke principal.
> - ✅ **Read master (jabatan, organisasi, golongan, jenis-*, dll) = login-only** — TANPA guard permission, cukup sesi aktif (pola `/account/me`). FE bisa pakai dropdown master dari sesi user mana pun. `MASTER:READ` dihapus dari katalog (V34).
> - ✅ **Referensi lintas modul = login-only juga**: `GET /cuti/jenis*` (katalog jenis cuti), `GET /penggajian/tunjangan` (daftar enum jenis tunjangan, tanpa nominal), `GET /cuti/pengajuan/{tgl}/{tgl}/total-hari-kerja` (kalkulator hari kerja) — cukup sesi aktif, tanpa permission.
> - ⚠️ **Read-path modul bisnis** (`PEGAWAI:READ`, `PROFIL:READ`, `KEPEGAWAIAN:READ`, `CUTI:READ`, `PENGGAJIAN:READ`, `LAPORAN:READ`) di-guard **permission-only** (`hasAuthority('X:READ')`), tanpa cabang role.
> - ⚠️ **Antrian approval profil** (`GET /profil/profil-update*`) di-guard `hasAuthority('PROFIL:APPROVE')` — **menyempit** (sebelumnya terbuka semua user login; perbaikan keamanan kepegawaian-t3s3).
> - Matrix bisa diubah runtime via API assign/revoke (section 2.2–2.3).

---

## 3. User Provisioning — Role Default Berubah (✅ LIVE)

**Perubahan**: user baru yang dibuat via `POST /api/system/users` (createUser) **hanya mendapat role `USER`**, tidak lagi `[ADMIN, USER]`.

**Implikasi FE:**
- Flow "register user baru" tidak berubah bentuknya, tapi user baru = akses pegawai biasa (`USER`).
- Role `ADMIN` (dan role lain) harus di-assign **eksplisit** oleh admin `SYSTEM` via endpoint yang sudah ada:
  `PATCH /api/system/users/pref/{userId}` dengan body `{ "roles": ["ADMIN"] }` (cek kontrak existing endpoint ini).
- Halaman manajemen user: pastikan ada UI untuk assign role per user (bukan hanya "user baru otomatis admin").

**User lifecycle (ADR-0039) — tidak ada `DELETE /system/users`:**
- User Appwrite **tidak pernah dihapus**; status `blocked` (`PATCH /system/users/{id}/status` dengan `{"status": true}`) adalah mekanisme mencabut akses login.
- Otomatis: pegawai **terminasi** atau **di-hard-delete** → user Appwrite ikut di-disable (best-effort).
- `PATCH /system/users/{id}/status` sekarang **wajib** body eksplisit `{"status": true/false}` — body kosong → `400` (sebelumnya body kosong = unblock, footgun).
- User yang di-disable tetap muncul di `GET /system/users` dengan `status: true` — tampilkan status, jangan sembunyikan.
- ⚠️ **Envelope `GET /system/users` berubah** (ADR-0041, 2026-08-18): `SingleResult` → **`PageResult`** — field `message` hilang; halaman kosong kini **200 + empty page ber-metadata** (sebelumnya envelope `SingleResult`; HTTP tetap 200 karena Page tidak pernah null). Jangan baca `message` dari endpoint ini; cek `data.content.length`.

### Dev User (hanya profile `development`)

Saat request **tanpa** Bearer token di environment dev: principal `DEV` tidak diberi role; Permission-nya diambil dari enum `AppPermission`. Default: **SEMUA 20 Permission**. Override lewat `security.dev.permissions` (`SECURITY_DEV_PERMISSIONS`): daftar `ENTITY:ACTION` dipisah koma, atau `none` untuk tanpa Permission (uji 403). Saat request **dengan** Bearer token: validasi JWT normal berlaku (401 jika token invalid — fallback DEV tidak berlaku).

---

## 4. Profil Update Approval — Kontrak Saat Ini (tidak berubah)

Mekanisme approval profil **tidak berubah** oleh pekerjaan RBAC. Kontrak berikut untuk referensi tim FE (terutama terkait permission `PROFIL:APPROVE` di masa depan):

### 4.1 Endpoint

| Method & Path | Fungsi | Guard saat ini |
|---------------|--------|----------------|
| `GET /profil/profil-update` | List antrian perubahan profil (paging) | `hasAuthority('PROFIL:APPROVE')` |
| `GET /profil/profil-update/{id}` | Detail: data sebelum & sesudah revisi | `hasAuthority('PROFIL:APPROVE')` |
| `PUT /profil/profil-update/{id}` | Approve / reject antrian | `hasAuthority('PROFIL:APPROVE')` |

> ✅ **Sudah aktif (kepegawaian-t3s3)**: semua endpoint antrian approval profil kini di-guard `hasAuthority('PROFIL:APPROVE')` — hanya pemegang Permission itu (seed `ADMIN` dan `HRD`) yang bisa akses. User tanpa Permission tidak bisa melihat/mengubah antrian approval. FE harus menyembunyikan menu antrian approval bagi user tanpa Permission `PROFIL:APPROVE`.

### 4.2 Query params `GET /profil/profil-update`

| Param | Tipe | Default | Keterangan |
|-------|------|---------|------------|
| `nipam` | string | — | Filter NIPAM |
| `nama` | string | — | Filter nama |
| `tanggalPengajuan` | `yyyy-MM-dd` | — | Filter tanggal pengajuan |
| `approvalStatus` | enum | `PENDING` | `PENDING` / `APPROVED` / `REJECT` |
| `page`, `size`, `sort` | — | standar | Paging Spring (`sort=nama,asc`) |

### 4.3 Body `PUT /profil/profil-update/{id}`

```json
{
  "approval": "APPROVED",
  "pegawaiId": 123
}
```

- `approval` (required): **`"APPROVED"`** atau **`"REJECT"`** — perhatikan ejaan `REJECT` (bukan `REJECTED`).
- `pegawaiId` (required, min 1): id pegawai PIC/approver yang melakukan tindakan.
- Validasi gagal → HTTP 400 dengan detail error di field `errors[]`.
- Approve hanya bisa untuk antrian berstatus `PENDING`; id lain → 404.

### 4.4 Respons list (envelope `PageResult` + Spring Page)

```json
{
  "status": 200,
  "statusText": "OK",
  "data": {
    "content": [
      {
        "id": 12,
        "nipam": "199501012024011001",
        "nama": "Budi Santoso",
        "jabatan": "Staff SDM",
        "reqDate": "2026-08-12T10:00:00",
        "tableName": "PENDIDIKAN",
        "actionType": "UPDATE",
        "dataDescription": "Perubahan data pendidikan",
        "revId": "7",
        "approvalStatus": "PENDING",
        "approvalDate": null,
        "approvalPic": null
      }
    ],
    "pageable": { "...": "..." },
    "totalElements": 1,
    "totalPages": 1,
    "last": true,
    "size": 10,
    "number": 0,
    "sort": { "sorted": false, "unsorted": true, "empty": true },
    "first": true,
    "numberOfElements": 1,
    "empty": false
  },
  "timestamp": "2026-08-12 14:30:00"
}
```

Nilai enum yang mungkin:
- `tableName`: `BIODATA` | `KELUARGA` | `PENDIDIKAN` | `PENGALAMAN_KERJA` | `PELATIHAN` | `KEAHLIAN` | `KARTU_IDENTITAS` | `LAMPIRAN`
- `actionType` (RevisionType): `INSERT` | `UPDATE` | `DELETE`
- `approvalStatus`: `PENDING` | `APPROVED` | `REJECT`

### 4.5 Respons detail `GET /profil/profil-update/{id}` (envelope `SingleResult`)

```json
{
  "status": 200,
  "statusText": "OK",
  "errors": [],
  "message": "Data Found",
  "data": {
    "profileUpdate": { "...": "sama seperti item list di atas" },
    "latestRevision": { "...": "data entitas SETELAH perubahan (bentuk entitas, mis. record Pendidikan)" },
    "previousRevision": { "...": "data entitas SEBELUM perubahan" }
  },
  "timestamp": "2026-08-12 14:30:00"
}
```

- `latestRevision` / `previousRevision` bertipe **bentuk entitas domain** (field-nya mengikuti entity, mis. `Pendidikan`: `id`, `biodataId`, `jenjangId`, `institusi`, `jurusan`, `gelarDepan`, `gelarBelakang`, `tahunMasuk`, `tahunLulus`, `isLulus`, `gpa`, `kota`, `isLatest`, `changedStatus`, dll).
- FE sebaiknya render diff dari kedua field ini (tampilkan nilai lama vs baru per field).

### 4.6 Mekanisme `changedStatus` (konteks)

> ⚠️ **Diperbarui (ADR-0038)**: sejak split self/admin, keputusan `changedStatus` **tidak lagi berbasis role principal**, melainkan **berbasis konteks endpoint**:

- Update lewat endpoint **self** (`/profil/...`) → `changedStatus=true` → masuk antrian approval (`PENDING`), **untuk semua user termasuk ADMIN/HRD**.
- Update lewat endpoint **admin** (`/admin/profil/...`) → `changedStatus=false` → langsung stabil, tidak masuk antrian.
- Keputusan diambil **server** berdasarkan endpoint yang dipanggil (bukan dari body request) — FE tidak mengirim/mengatur field status, cukup pilih endpoint yang benar per konteks halaman (tabel routing di section 5 & 5.1).

---

## 5. LIVE — Endpoint Split Profil (ADR-0038): Self vs Admin

> ⚠️ **BREAKING CHANGE**: `PATCH /profil/biodata/{id}` (routing changedStatus berbasis role) **telah DIHAPUS**. FE wajib migrasi ke 2 endpoint di bawah ini (routing per halaman).

| Endpoint | Perilaku | Diproteksi |
|----------|----------|------------|
| `PATCH /admin/profil/{id}` | Edit profil siapa pun oleh pemegang `PROFIL:APPROVE` — **tidak pernah** trigger approval queue (langsung stable, `changedStatus=false`) | `hasAuthority('PROFIL:APPROVE')` |
| `PATCH /profil` | Edit profil **diri sendiri** oleh pegawai — **selalu** masuk approval queue (`changedStatus=true`); NIK diambil dari token, **tidak ada** id di path/body | Login (self) |

**Body kedua endpoint** (sama dengan yang lama) — `BiodataPatchRequest`:
```json
{
  "nama": "Budi Santoso",
  "alamat": "Jl. Merdeka No. 1",
  "jenisKelamin": "LAKI_LAKI",
  "statusKawin": "KAWIN",
  "agama": "ISLAM",
  "tempatLahir": "Surabaya",
  "tanggalLahir": "1995-01-01",
  "ibuKandung": "Siti",
  "telp": "081234567890"
}
```
Semua field opsional (PATCH parsial); yang tidak dikirim tidak berubah. Nilai enum dikirim sebagai **string nama** (Jackson by name): `jenisKelamin`: `LAKI_LAKI`/`PEREMPUAN`; `statusKawin`: `BELUM_KAWIN`/`KAWIN`/`JANDA_DUDA`/`MENIKAH_SEKANTOR`/`TIDAK_TAHU`; `agama`: `TIDAK_TAHU`/`ISLAM`/`KRISTEN`/`KATOLIK`/`HINDU`/`BUDHA`/`KONGHUCHU`/`ALIRAN_KEPERCAYAAN`/`LAINNYA`.

**Aturan main FE:**
1. Halaman admin/HRD → panggil `PATCH /admin/profil/{id}` (`id` = NIK target).
2. Halaman self-service pegawai → panggil `PATCH /profil` (tanpa id — NIK dari token).
3. Jangan pakai mekanisme `X-Acting-As` header / flag `asAdmin` di body — sengaja **tidak** didukung (bisa di-bypass).
4. Pegawai biasa yang memanggil `/admin/profil/{id}` → **403** (tidak punya `PROFIL:APPROVE`).
5. Pemegang Permission `PROFIL:APPROVE` (seed V45: `ADMIN` dan `HRD`) bisa akses `/admin/profil/{id}`; Role tanpa Permission itu tidak bisa.
6. Principal `DEV` (dev tanpa token) tidak bisa pakai `PATCH /profil` (tidak punya akun riil) — gunakan `/admin/profil/{id}` atau Bearer token asli untuk menguji alur approval.

### 5.1 Modul profil lainnya (pendidikan, keluarga, keahlian, pelatihan, kartu-identitas, pengalaman-kerja, lampiran)

> ⚠️ **Behavior change**: sejak split ini, endpoint self (`/profil/{entity}/...`) **selalu** memasukkan perubahan ke approval queue (`changedStatus=true`) — **termasuk untuk user ADMIN/HRD**. Admin yang mengedit data pegawai harus lewat endpoint admin di bawah, bukan endpoint self.

| Konteks | Endpoint (pola per entity) | Perilaku |
|---------|---------------------------|----------|
| **Self** | `POST /profil/{entity}` · `PUT /profil/{entity}/{id}` · `DELETE /profil/{entity}/{id}` (+ `/lampiran` add/delete) — endpoint existing | **Selalu** `changedStatus=true` → approval queue. Request tetap membawa `biodataId`/`nik` di body. |
| **Admin** | `GET /admin/profil/{entity}` · `GET /admin/profil/{entity}/{id}` (+ lampiran/file) · `POST/PUT/DELETE /admin/profil/{entity}` (+ `/lampiran` add/delete) | Baca: guard `hasAuthority('PROFIL:READ')`; tulis: `hasAuthority('PROFIL:APPROVE')`, **selalu** `changedStatus=false` (langsung stable). |

Path entity: `pendidikan`, `keluarga`, `keahlian`, `pelatihan`, `kartu-identitas`, `pengalaman-kerja`. Request body sama persis dengan endpoint self.

> ✅ **Ownership check (kepegawaian-3blf, sudah LIVE)**: endpoint self kini memverifikasi bahwa `biodataId`/`nik` di body **milik principal** — user login **tidak bisa** lagi create/update/delete data profil milik orang lain lewat jalur self (termasuk lampiran: ownership di-resolve dari `ref`+`refId`). Bila target bukan miliknya → **404** (sengaja sama seperti data tidak ada, hindari info leak). Endpoint admin (`/admin/profil/...`) tidak dibatasi. Perilaku normal self-service tidak berubah.
>
> ✅ **Ownership read (ADR-0063, sudah LIVE)**: endpoint `/profil/...` adalah **self-service**: login-only + ownership check. User tanpa `PROFIL:READ` hanya bisa baca data profil **miliknya sendiri**:
> - `GET /profil/{entity}?biodataId=...` — biodataId yang dikirim **di-force ke NIK sendiri** (bukan 404), data orang lain tidak pernah muncul.
> - `GET /profil/{entity}/{id}` · `GET /profil/{entity}/lampiran/...` · `GET /profil/lampiran/file/...` · biodata detail/dashboard/foto — target bukan milik sendiri → **404**.
> - Baca data semua pegawai pindah ke **`/admin/profil/...`** dan wajib Permission `PROFIL:READ` (tanpa cabang role). FE halaman admin/HRD wajib memakai URL `/admin/profil/...`.
>
> ✅ **Slip gaji (ADR-0063, sudah LIVE)**: unduh slip milik sendiri tetap `GET /penggajian/batch/master/{id}/slip-gaji` (login + ownership check); unduh slip semua pegawai memakai endpoint baru `GET /penggajian/batch/master/admin/{id}/slip-gaji` dengan guard `hasAuthority('PENGGAJIAN:READ')`.
>
> ⚠️ **Batas yang diketahui (`kepegawaian-t3s3`, OPEN)**: `GET /profil/profil-update` (antrian approval) hanya untuk pemegang `PROFIL:APPROVE`; antrian milik sendiri belum disediakan terpisah.

---

## 6. Envelope Respons Standar (referensi)

Semua endpoint memakai envelope berikut (kecuali error handler khusus):

**`ListResult` / `SingleResult` / `SavedResult` / `DeletedResult`**
```json
{
  "status": 200,
  "statusText": "OK",
  "errors": [],
  "message": "Data found!",
  "data": {},
  "timestamp": "2026-08-12 14:30:00"
}
```

**HTTP status per tipe:**

| Envelope | Sukses | Kosong/Gagal |
|----------|--------|--------------|
| `ListResult` | 200 `"Data found!"` | 404 `"Data not found!"` (list kosong) |
| `SingleResult` | 200 `"Data Found"` | 404 `"Data not found!"` (data null) |
| `SavedResult` | 201 `"Data saved successfully"` | 400 (failed) / 409 (duplicate), detail di `errors[]` |
| `DeletedResult` | 200 `"Data berhasil dihapus"` | 400 `"Data gagal dihapus"` |
| `PageResult` | 200 — `data` = objek Spring Page | — |

**Error 403 (Forbidden)** — body dari `DeniedHandler`, format berbeda dari envelope biasa:
```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Access Denied",
  "timestamp": 1786519500000,
  "path": "/api/system/permissions"
}
```

---

## 7. Checklist Aksi Tim FE

- [ ] Halaman **manajemen role**: render list permission per role (field `permissions` di `GET /system/roles/list`), plus UI assign/revoke via endpoint baru (section 2.2–2.3) — khusus role `SYSTEM`.
- [ ] Halaman **manajemen user**: user baru hanya role `USER`; pastikan ada UI assign role eksplisit via `PATCH /system/users/pref/{userId}` (section 3).
- [ ] Halaman **approval profil**: siapkan logic sembunyikan tombol approve saat guard `PROFIL:APPROVE` aktif di `PUT /profil/profil-update/{id}` (section 4.1 note — belum aktif).
- [x] **Routing split profil** (`/admin/profil/{id}` vs `/profil`) — **sudah LIVE**; `PATCH /profil/biodata/{id}` lama sudah dihapus (section 5).
- [x] **Routing admin vs self untuk 6 modul profil lain** — admin pindah ke `/admin/profil/{entity}/...`, self tetap di `/profil/{entity}/...` (selalu approval) (section 5.1).
- [x] **UI berbasis permission**: pakai `GET /account/me` (roles + permissions user login) — sudah live, lihat catatan di section 1.
- [x] **Seed matrix (V45)**: katalog final 20 Permission — `ADMIN`=20 / `HRD`=15 / `SYSTEM`=2 / `USER`=0 (hanya login + self-service) — HRD punya write/delete master + pegawai + admin-profil (section 2.4).
- [x] **Ownership self-endpoint**: endpoint self verifikasi kepemilikan `biodataId`/`nik` — **sudah LIVE** (kepegawaian-3blf); target bukan milik principal → 404 (section 5.1).
- [x] **Ownership read self**: jalur read `/profil/...` dibatasi ke data sendiri (force NIK di list, 404 di detail/file); baca semua lewat `/admin/profil/...` dengan `PROFIL:READ` (section 5.1).
- [ ] **Gating menu dari `permissions` saja** (tanpa cek role), termasuk URL baca profil `/admin/profil/...` dan slip `/penggajian/batch/master/admin/{id}/slip-gaji`.
- [x] **Terdaftar di OpenAPI**: `GET /account/me` masuk group swagger `auth` (`/v3/api-docs/auth` — paths `/auth/**`, `/account/**`); semua `/admin/profil/**` masuk group `profil` (`/v3/api-docs/profil` — paths `/profil/**`, `/admin/profil/**`) — FE bisa regenerate tipe dari kedua group tersebut.
