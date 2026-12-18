# Context — Security (Autentikasi & Lingkungan)

Bagian dari [CONTEXT-MAP.md](../../CONTEXT-MAP.md). Baca file ini saat mengerjakan auth, filter JWT, `@PreAuthorize`, Spring profiles, atau Dev User. Keputusan permission-only: [ADR-0063](../adr/0063-rbac-permission-only-guard.md).

## Glossary

**Lingkungan** (environment):
Mode jalan aplikasi yang menentukan rantai keamanan mana yang aktif. Dua nilai: **production** (wajib validasi Appwrite JWT) dan **development** (validasi Bearer token bila ada, fallback ke Dev User bila tidak ada). Dipilih lewat Spring profile (`@Profile` pada `SecurityFilterChain`), bukan flag runtime. Detail: [ADR 0033](../adr/0033-dev-chain-bearer-fallback-devauth.md).

**Dev User** (principal statis):
Identitas tetap yang disuntikkan otomatis di **development** (`DEV`) **hanya saat request tidak membawa Bearer token** — supaya API bisa diuji tanpa token. Bila request membawa Bearer token, yang berlaku adalah validasi JWT normal (valid → user Appwrite asli, invalid → 401; fallback DEV **tidak** berlaku). DEV tidak diberi role; Permission-nya diambil dari enum `AppPermission`. Secara default DEV mendapat semua Permission; `SECURITY_DEV_PERMISSIONS` berisi daftar `ENTITY:ACTION` dipisah koma membatasi Permission itu saja, dan nilai `none` memberi tanpa Permission (untuk menguji 403).
_Avoid_: "user palsu", "mock user" (ini principal nyata, hanya tidak diautentikasi)

**Appwrite User**:
Identitas login di Appwrite (`/users/{id}`). Id-nya string, sama dengan `pegawai.id` (dibuat via `createUserWithDefaultRoles(pegawai.getId().toString(), ...)`). **Lifecycle-nya mengikuti Pegawai**: tidak pernah di-hard-delete — saat pegawai terminasi (`statusKerja = BERHENTI_OR_KELUAR`) atau di-hard-delete, user Appwrite hanya di-**disable** (`status: true` = blocked, login nonaktif) secara best-effort. Re-aktivasi manual via `PATCH /system/users/{id}/status`. Detail: [ADR-0039](../adr/0039-rbac-user-lifecycle-no-hard-delete.md).
_Avoid_: "akun user", "user account" (di repositori ini user = identitas login Appwrite, bukan entitas bisnis)

**AppwriteClient**:
Typed adapter `@Component` yang meng-enkapsulasi semua komunikasi REST ke Appwrite. Satu tempat untuk header construction, URL building, dan error handling. Dipakai oleh `AuthService` (CRUD user) dan `JwtTokenService` (validasi token). Lokasi: `config/appwrite/AppwriteClient.java`. Detail: [ADR-0029](../adr/0029-appwriteclient-typed-adapter.md).

**AppwriteProperties**:
`@ConfigurationProperties(prefix="appwrite")` bean untuk konfigurasi endpoint, projectId, dan apiKey — menggantikan 3 `@Value` yang tersebar di AuthService dan JwtTokenService.

**Role**:
Label hak akses yang di-assign ke Appwrite User via `prefs.roles` (mis. `ADMIN`, `HRD`, `SYSTEM`). Di Spring di-prefix `ROLE_`. Satu user bisa punya lebih dari satu Role; permission-nya adalah union dari semua role yang dimiliki. Role adalah **shortcut** pengisian Permission: Role tidak memiliki hak akses sendiri dan tidak pernah dipakai sebagai guard. Satu-satunya sumber akses adalah Permission yang terikat ke Role di database. Role punya atribut opsional `description` (label untuk UI manajemen role; di-update via `PUT /system/roles/{id}`).
**Penghapusan Role** (ADR-0039): `SYSTEM` dan `ADMIN` tidak bisa dihapus (bootstrap/proteksi). Role lain boleh dihapus; konsekuensinya user yang masih memegang role di prefs **tetap punya** `ROLE_xxx` (inject dari prefs, tidak query DB) tapi **kehilangan semua Permission** dari role itu (inflation skip role yang tidak ada di DB).
_Avoid_: "privilege", "level akses"

**Permission**:
Atomic unit akses dengan format `{ENTITY}:{ACTION}` (mis. `CUTI:APPROVE`, `PEGAWAI:WRITE`, `MASTER:DELETE`). Bersifat statis dan didefinisikan dalam source code sebagai Java Enum (`AppPermission`), bukan master data di database. Terikat ke Role via `@ElementCollection` di Entity Role (disimpan di join table `pref_role_permission`). Di-inject ke `GrantedAuthority` Spring sebagai string literal (tanpa prefix). Di-enforce via `@PreAuthorize("hasAuthority('CUTI:APPROVE')")`. Detail: [ADR-0059](../adr/0059-static-permissions-via-enum.md).
_Avoid_: "izin", "hak", "access right"

**Permission Matrix**:
Mapping deklaratif Role → Set\<Permission\> yang menjadi data seed. Didefinisikan secara terpisah dari infrastruktur RBAC; bisa diubah via API tanpa deploy ulang.
_Avoid_: "ACL", "access table"

**Permission Inflation**:
Proses di `JwtAuthFilter` saat JWT masuk: baca roles dari Appwrite prefs → load permission set dari MariaDB → inject keduanya (`ROLE_xxx` + `ENTITY:ACTION`) ke `GrantedAuthority` Spring untuk satu request. Dilakukan setiap request; tidak di-cache.
_Avoid_: "permission loading", "role expansion"

## Aturan Bisnis Penting

- **Lingkungan** menentukan rantai keamanan: **production** memvalidasi **Appwrite JWT**; **development** memvalidasi Bearer token bila ada, dan memakai **Dev User** hanya bila tidak ada Bearer token.
- Di **development**, Bearer token **invalid/expired → 401** (strict); fallback Dev User tidak berlaku untuk token yang ada tapi gagal validasi.
- Sebuah **Appwrite User** / **Dev User** membawa satu atau lebih **Role**. **Permission** adalah satu-satunya guard endpoint/aksi/fitur (`@PreAuthorize("hasAuthority('...')")`); **Role** hanya shortcut untuk mengelompokkan Permission dan tidak memberi akses langsung. Role `ADMIN` dan `SYSTEM` tidak punya bypass otomatis.
- **Appwrite User tidak pernah di-hard-delete** — lifecycle mengikuti Pegawai (auto-disable saat terminasi/hard-delete, re-aktivasi manual).
- **Read data referensi master tidak butuh Permission** — cukup sesi aktif (`anyRequest().authenticated()` di WebSecurity), pola yang sama dengan `/account/me`. Yang di-enforce hanya tulis/hapus (`MASTER:WRITE`/`MASTER:DELETE`).
- **Aksi istimewa ditentukan Permission, bukan Role.** Bertindak atas nama pegawai lain (cuti), menulis profil langsung tanpa antrian approval (SDM), dan membaca data semua pegawai adalah aksi akses — dicek via Permission (`CUTI:APPROVE`, `PROFIL:APPROVE`, `PROFIL:READ`), bukan nama role.
- **Endpoint baca profil dipisah** (ADR-0038, dipilih sesi 2026-12-17): baca pengelolaan di `/admin/profil/...` dengan guard `PROFIL:READ`; endpoint `/profil/...` adalah self-service (login-only + ownership check, selalu dibatasi ke data sendiri).
- **Permission hanya untuk aksi pengelolaan** (mengelola atau melihat data semua pegawai). Aksi self-service (profil sendiri, cuti sendiri, slip gaji sendiri, data pegawai & riwayat sendiri) tidak memakai Permission — cukup login + ownership check.
- **Endpoint self pegawai & riwayat dipisah dari endpoint admin** (ADR-0063, keputusan grill 2026-12-17). Endpoint self tidak memakai `{id}`: `GET /pegawai/me`, `/pegawai/me/session`, `/pegawai/me/ringkasan`, `GET /kepegawaian/riwayat/{mutasi,sk,kontrak,sp}/self`, `GET /kepegawaian/lampiran/self/list/{ref}/{refId}`, `GET /kepegawaian/lampiran/self/file/{id}`. Identitas di-resolve dari principal (`$id` → `pegawai.id`); gagal, non-numerik, atau `DEV` → `404`. Endpoint self ber-id (`.../self/{id}`, `/sp/self/{id}/file`) mengecek pemilik entity → milik pegawai lain `404`. Endpoint admin `/pegawai/{id}` dan `/kepegawaian/riwayat/*/pegawai/{id}` tetap guard `PEGAWAI:READ` / `KEPEGAWAIAN:READ`. Detail: [BE requirement self-service](../BE-REQUIREMENT-self-service-pegawai-dan-riwayat.md).
- **Kuota cuti self** (`GET /cuti/kuota/{pegawaiId}/{tahun}/sisa`) login-only + `CutiOwnershipService.assertOwns`: milik pegawai lain → `403` (pemegang `CUTI:APPROVE` dan `DEV` boleh semua).
- **Self-service actions (cuti) login-only + ownership check** — identitas di-resolve server dari principal (`CutiOwnershipService`), bukan dari body request (ADR-0038 pattern). Non-pemegang `CUTI:APPROVE` yang mencoba `pegawaiId` milik orang lain → 403. Ini pengganti permission `CUTI:CREATE` yang dihapus (V35). **Urutan wajib: ownership resolve sebelum validator** (`PengajuanCutiCommand.save`) — validator menerima `pegawaiId` hasil resolve, bukan dari body, supaya error validator tidak membocorkan status cuti pegawai lain (kepegawaian-p6np). **Update (`PUT /cuti/pengajuan/{id}`)**: hanya cuti PENDING yang bisa di-update (`findByIdAndApprovalCutiStatus`), ownership dicek terhadap pemilik **entity** (`assertOwns(entity.getPegawai().getId())` — bukan hanya request pegawaiId), dan validator dipanggil dengan excludeCutiId=id cuti itu sendiri (kepegawaian-hyq0, kepegawaian-3o6c). **Index (`GET /cuti/pengajuan`)**: di-scope per-principal di `CutiPengajuanQueryService.findPage` — non-pemegang `CUTI:APPROVE` dipaksa `pegawaiId` = id principal (hanya melihat cuti sendiri), pemegang `CUTI:READ`/`CUTI:APPROVE` bebas (kepegawaian-oo7y opsi B).
- **Konteks endpoint** menentukan `changedStatus` pada data Profil: endpoint admin (`/admin/profil/...`, guard `PROFIL:APPROVE`) → `false` (langsung stabil); endpoint self (`/profil/...`) → `true` (menunggu). Keputusan ini diambil **server** dari endpoint/controller (parameter `requiresApproval`), bukan dari principal atau body request.
