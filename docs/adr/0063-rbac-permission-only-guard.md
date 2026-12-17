# 0063: RBAC Permission-Only — Role hanya shortcut, Permission satu-satunya guard

- **Status**: Accepted (grill session, 2026-12-17)
- **Mengubah**: [ADR-0037](0037-rbac-permission-per-role-didb-mariadb.md) (dual-mode guard dihapus), [ADR-0059](0059-static-permissions-via-enum.md) (katalog permission disederhanakan per fungsi)

## Context

RBAC sekarang sudah meng-inflate Permission dari Role saat JWT masuk (`JwtAuthFilter`), tetapi guard endpoint masih **dual-mode**: 312 guard `hasRole('ADMIN') or hasAuthority('...')` dan 13 guard `hasRole('SYSTEM') or hasAuthority('...')`. Akibatnya:

- Role masih menjadi pemilik akses. User dengan role `ADMIN`/`SYSTEM` tetap lolos walau Permission-nya kosong.
- Role `USER` memegang `PROFIL:READ` dan `PENGGAJIAN:READ`. Cek "boleh baca semua" memakai Permission yang sama dengan Permission milik user biasa, sehingga `OwnershipGuard.readScopeNik` dan `assertSlipAccess` menganggap semua user istimewa → semua user bisa membaca biodata dan slip gaji siapa pun.
- Cek akses di luar guard juga membaca role langsung: `CutiOwnershipService`, `ChangedStatusResolver`, `OwnershipGuard`, `GajiBatchMasterController`.
- `DevAuthFilter` memakai daftar Permission hardcode dan `DEV_ROLES`.

Keinginan pemilik sistem: **Role adalah shortcut/template** agar admin tidak mengatur Permission satu per satu pada user. Role bukan pemilik hak akses. Permission adalah satu-satunya guard untuk endpoint, fitur, dan aksi. Permission dikelompokkan per fungsi/domain, tetapi tidak terlalu rinci agar mudah dipakai admin.

## Decision

1. **Permission-only guard.** Hapus semua cabang `hasRole(...)` dari `@PreAuthorize`. Semua guard menjadi `hasAuthority('DOMAIN:ACTION')`. Role `ADMIN` dan `SYSTEM` tidak punya bypass otomatis. Role tetap di-inflate ke `GrantedAuthority` (`ROLE_*`) hanya untuk kompatibilitas display/`/account/me`; tidak ada guard yang membacanya.
2. **Katalog 20 Permission per fungsi pengelolaan.** Permission hanya untuk aksi pengelolaan (mengelola atau melihat data semua pegawai). Self-service tidak memakai Permission: cukup login + ownership check.

   | Domain | Permission |
   |---|---|
   | MASTER | `MASTER:WRITE`, `MASTER:DELETE` (baca = login-only) |
   | PEGAWAI | `PEGAWAI:READ`, `PEGAWAI:WRITE`, `PEGAWAI:DELETE` |
   | KEPEGAWAIAN | `KEPEGAWAIAN:READ`, `KEPEGAWAIAN:WRITE`, `KEPEGAWAIAN:DELETE` |
   | PROFIL | `PROFIL:READ` (baca profil semua pegawai), `PROFIL:APPROVE` |
   | CUTI | `CUTI:READ` (baca cuti semua), `CUTI:APPROVE`, `CUTI:WRITE` (jenis & kuota) |
   | PENGGAJIAN | `PENGGAJIAN:READ`, `PENGGAJIAN:WRITE`, `PENGGAJIAN:DELETE`, `PENGGAJIAN:PROCESS` |
   | LAPORAN | `LAPORAN:READ` |
   | SYSTEM | `SYSTEM:MANAGE_USER`, `SYSTEM:MANAGE_ROLE` |

   `PROFIL:UPDATE`, `CUTI:CREATE`, dan `MASTER:READ` dihapus dari enum. `AppPermission` dan kelas `Authority` diselaraskan persis dengan katalog ini.
3. **Matriks seed (template, bebas diubah user).**
   - `ADMIN`: semua 20 Permission.
   - `HRD`: 15 Permission (operasional) — `MASTER:WRITE/DELETE`, `PEGAWAI:READ/WRITE/DELETE`, `KEPEGAWAIAN:READ/WRITE/DELETE`, `PROFIL:READ/APPROVE`, `CUTI:READ/APPROVE/WRITE`, `PENGGAJIAN:READ`, `LAPORAN:READ`.
   - `USER`: tanpa Permission (hanya login + self-service).
   - `SYSTEM`: `SYSTEM:MANAGE_USER`, `SYSTEM:MANAGE_ROLE`.
   - `PENGGAJIAN`: tidak diubah (tetap tanpa Permission).
   - Permission hanya lewat Role; tidak ada Permission langsung ke user.
4. **Aksi istimewa dicek via Permission** (bukan Role):
   - `CutiOwnershipService.isPrivileged` → `CUTI:APPROVE` (baca dari `Authentication.getAuthorities()`, bukan `user.getAuthorities()`), bypass identitas `DEV` tetap.
   - `ChangedStatusResolver.requiresApproval()` dihapus: tidak ada pemanggil di kode utama maupun test. Status approval sudah ditentukan parameter eksplisit dari controller self (`true`) vs admin (`false`) sesuai ADR-0038. `currentUserId()` tetap dipakai untuk stamping.
   - `OwnershipGuard.readScopeNik` → cabang `ROLE_ADMIN` dihapus; hanya pemegang `PROFIL:READ` yang mendapat baca semua data. User lain selalu di-scope ke NIK sendiri di endpoint mana pun.
   - `assertSlipAccess` → cek kepemilikan saja (+DEV); tidak ada cek role/permission.
   - `PrefRoleService.PROTECTED_ROLES` (`SYSTEM`, `ADMIN`) tetap: perlindungan operasional, bukan guard akses.
5. **Endpoint baca dipisah (self vs pengelolaan).**
   - Profil: baca pengelolaan di `/admin/profil/...` dengan guard `PROFIL:READ`; `/profil/...` adalah self-service (login-only + ownership check). Pemegang `PROFIL:READ` boleh membaca semua data di kedua URL; user tanpa `PROFIL:READ` selalu dibatasi ke data sendiri. Endpoint tulis self `/profil/...` login-only + ownership; `/admin/profil/...` tetap `PROFIL:APPROVE`.
   - Cuti: `GET /cuti/pengajuan` (semua cuti) tetap `CUTI:READ`; baca/cuti milik sendiri lewat endpoint self yang sudah ada (login-only + ownership).
   - Slip gaji: `GET /penggajian/batch/master/{id}/slip-gaji` = self (login + ownership); `GET /penggajian/batch/master/admin/{id}/slip-gaji` guard `PENGGAJIAN:READ`. Hapus `hasAuthority('PENGGAJIAN_SLIP_READ')` (tidak ada di enum) dan `or isAuthenticated()` dari guard lama.
6. **DEV mode.** `DevAuthFilter` mengambil Permission dari `AppPermission.values()`. `security.dev.roles` dihapus, diganti `security.dev.permissions` (kosong = semua Permission; berisi daftar dipisah koma = hanya Permission itu, untuk menguji 403). Principal `DEV` (`$id = DEV`) tetap ada; role pada DEV tidak diisi.
7. **Migrasi V45 (idempoten, tidak menimpa template yang sudah diubah user).**
   - Hapus baris `pref_role_permission` untuk Permission yang dihapus (`PROFIL_UPDATE`, `CUTI_CREATE`; nama enum di DB, bukan format titik dua).
   - Kosongkan Permission role `USER`; role tetap ada.
   - Tambah Permission `SYSTEM` ke role `SYSTEM`.
   - Tambah semua Permission yang belum dimiliki ke role `ADMIN`.
   - Role `HRD` dan role lain: hanya baris usang yang dihapus; Permission lain tidak disentuh.
8. **Test penjaga.** ArchUnit gagal bila: ada `@PreAuthorize` dengan `hasRole`; ada string Permission di guard yang tidak ada di `AppPermission`; ada Permission di enum yang tidak di-enforce di controller. Test JUnit biasa memastikan daftar 20 nama di migrasi V45 sama persis dengan enum (migrasi lama V31/V33 tidak dipindai karena memang memuat nama lama).

## Considered Options

- **Dual-mode dipertahankan** — ditolak: Role tetap pemilik akses; `ADMIN` dengan Permission kosong tetap lolos; celah baca semua dari `PROFIL:READ`/`PENGGAJIAN:READ` tidak hilang.
- **Permission per endpoint** — ditolak: terlalu rinci, user bingung saat setup.
- **Satu Permission global per domain** (mis. `PROFIL:UPDATE` untuk self dan admin) — ditolak: mencampur self-service dan pengelolaan; sumber celah di atas.
- **Endpoint baca bersama (guard login-only, cek Permission di service)** — ditolak: guard Permission tidak terlihat di `@PreAuthorize`; satu service baru yang lupa scoping langsung bocor. Pemisahan endpoint (ADR-0038) dipilih agar guard jelas di endpoint.
- **Permission langsung ke user** — ditolak: menambah data dan audit baru; role tetap satu-satunya jalur.

## Consequences

- **Breaking untuk FE**: halaman admin/HRD membaca profil lewat `/admin/profil/...` dan slip gaji lewat `/penggajian/batch/master/admin/{id}/slip-gaji`. Halaman self tidak berubah URL. FE harus meng-gate menu dari `permissions` saja (bukan `roles`); `ADMIN` tidak lagi otomatis lolos.
- **Menyempit (sengaja)**: role `USER` kehilangan semua `*:READ`; pegawai hanya melihat data sendiri. `SYSTEM` hanya lolos `/system/**` karena memiliki `SYSTEM:MANAGE_*`.
- **Role `ADMIN` dan `SYSTEM` wajib punya baris matriks lengkap sebelum guard baru aktif.** Migrasi V45 berjalan sebelum aplikasi melayani request (Flyway saat startup), tetapi matrix DB kustom user harus sudah berisi Permission yang dibutuhkan agar tidak terkunci.
- `CONTEXT.md` dan `docs/context/language-security.md` sudah diperbarui: Permission = satu-satunya guard; Role = shortcut/template.
- Dokumen yang perlu diselaraskan saat implementasi: `docs/frontend/FE-GUIDE-dual-mode-rbac.md` (menjadi permission-only), `docs/frontend/FE-CONTRACT-profil-update-approval-rbac.md`, `docs/plans/rbac-permission-per-role.md` (status/riwayat), dan contoh `@PreAuthorize` di `CLAUDE.md`/`CODING_RULES.md`.
- Rencana implementasi detail: [docs/plans/rbac-permission-only.md](../plans/rbac-permission-only.md).
