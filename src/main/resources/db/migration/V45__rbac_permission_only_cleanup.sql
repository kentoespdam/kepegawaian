-- V45__rbac_permission_only_cleanup.sql
-- ADR-0063: katalog 20 Permission; nama di DB = nama konstanta enum AppPermission.

-- 1. Hapus Permission yang dihapus dari enum (termasuk sisa lama).
DELETE FROM pref_role_permission
WHERE perm_name IN ('PROFIL_UPDATE', 'CUTI_CREATE', 'MASTER_READ');

-- 2. Role USER = template kosong (hanya login + self-service, tanpa Permission).
DELETE FROM pref_role_permission
WHERE role_id = 'USER';

-- 3. Daftar 20 nama enum Permission.
DROP TEMPORARY TABLE IF EXISTS tmp_permission_catalog;
CREATE TEMPORARY TABLE tmp_permission_catalog (
  perm_name VARCHAR(50) NOT NULL PRIMARY KEY
);
INSERT INTO tmp_permission_catalog (perm_name) VALUES
  ('MASTER_WRITE'), ('MASTER_DELETE'),
  ('PEGAWAI_READ'), ('PEGAWAI_WRITE'), ('PEGAWAI_DELETE'),
  ('KEPEGAWAIAN_READ'), ('KEPEGAWAIAN_WRITE'), ('KEPEGAWAIAN_DELETE'),
  ('PROFIL_READ'), ('PROFIL_APPROVE'),
  ('CUTI_READ'), ('CUTI_APPROVE'), ('CUTI_WRITE'),
  ('PENGGAJIAN_READ'), ('PENGGAJIAN_WRITE'), ('PENGGAJIAN_DELETE'), ('PENGGAJIAN_PROCESS'),
  ('LAPORAN_READ'),
  ('SYSTEM_MANAGE_USER'), ('SYSTEM_MANAGE_ROLE');

-- 4. ADMIN mendapat semua 20 Permission yang belum dimiliki (idempoten).
INSERT INTO pref_role_permission (role_id, perm_name)
SELECT r.id, c.perm_name
FROM pref_role r
CROSS JOIN tmp_permission_catalog c
WHERE r.id = 'ADMIN'
  AND NOT EXISTS (
    SELECT 1 FROM pref_role_permission rp
    WHERE rp.role_id = r.id AND rp.perm_name = c.perm_name
  );

-- 5. SYSTEM mendapat dua Permission manajemen (idempoten).
INSERT INTO pref_role_permission (role_id, perm_name)
SELECT r.id, c.perm_name
FROM pref_role r
CROSS JOIN tmp_permission_catalog c
WHERE r.id = 'SYSTEM'
  AND c.perm_name IN ('SYSTEM_MANAGE_USER', 'SYSTEM_MANAGE_ROLE')
  AND NOT EXISTS (
    SELECT 1 FROM pref_role_permission rp
    WHERE rp.role_id = r.id AND rp.perm_name = c.perm_name
  );

DROP TEMPORARY TABLE IF EXISTS tmp_permission_catalog;
