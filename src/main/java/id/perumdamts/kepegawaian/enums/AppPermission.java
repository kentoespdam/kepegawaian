package id.perumdamts.kepegawaian.enums;

import lombok.Getter;

@Getter
public enum AppPermission {
    MASTER_WRITE(Authority.MASTER_WRITE, "Master Write"),
    MASTER_DELETE(Authority.MASTER_DELETE, "Master Delete"),

    PEGAWAI_READ(Authority.PEGAWAI_READ, "Pegawai Read"),
    PEGAWAI_WRITE(Authority.PEGAWAI_WRITE, "Pegawai Write"),
    PEGAWAI_DELETE(Authority.PEGAWAI_DELETE, "Pegawai Delete"),

    KEPEGAWAIAN_READ(Authority.KEPEGAWAIAN_READ, "Kepegawaian Read"),
    KEPEGAWAIAN_WRITE(Authority.KEPEGAWAIAN_WRITE, "Kepegawaian Write"),
    KEPEGAWAIAN_DELETE(Authority.KEPEGAWAIAN_DELETE, "Kepegawaian Delete"),

    PROFIL_READ(Authority.PROFIL_READ, "Profil Read"),
    PROFIL_APPROVE(Authority.PROFIL_APPROVE, "Profil Approve"),

    CUTI_READ(Authority.CUTI_READ, "Cuti Read"),
    CUTI_APPROVE(Authority.CUTI_APPROVE, "Cuti Approve"),
    CUTI_WRITE(Authority.CUTI_WRITE, "Cuti Write"),

    PENGGAJIAN_READ(Authority.PENGGAJIAN_READ, "Penggajian Read"),
    PENGGAJIAN_WRITE(Authority.PENGGAJIAN_WRITE, "Penggajian Write"),
    PENGGAJIAN_DELETE(Authority.PENGGAJIAN_DELETE, "Penggajian Delete"),
    PENGGAJIAN_PROCESS(Authority.PENGGAJIAN_PROCESS, "Penggajian Process"),

    LAPORAN_READ(Authority.LAPORAN_READ, "Laporan Read"),

    SYSTEM_MANAGE_USER(Authority.SYSTEM_MANAGE_USER, "System Manage User"),
    SYSTEM_MANAGE_ROLE(Authority.SYSTEM_MANAGE_ROLE, "System Manage Role");

    private final String authority;
    private final String label;
    private final String group;

    AppPermission(String authority, String label) {
        this.authority = authority;
        this.label = label;
        this.group = name().substring(0, name().indexOf('_'));
    }

    public static final class Authority {
        private Authority() {}

        public static final String MASTER_WRITE = "MASTER_WRITE";
        public static final String MASTER_DELETE = "MASTER_DELETE";
        public static final String PEGAWAI_READ = "PEGAWAI_READ";
        public static final String PEGAWAI_WRITE = "PEGAWAI_WRITE";
        public static final String PEGAWAI_DELETE = "PEGAWAI_DELETE";
        public static final String KEPEGAWAIAN_READ = "KEPEGAWAIAN_READ";
        public static final String KEPEGAWAIAN_WRITE = "KEPEGAWAIAN_WRITE";
        public static final String KEPEGAWAIAN_DELETE = "KEPEGAWAIAN_DELETE";
        public static final String PROFIL_READ = "PROFIL_READ";
        public static final String PROFIL_APPROVE = "PROFIL_APPROVE";
        public static final String CUTI_READ = "CUTI_READ";
        public static final String CUTI_APPROVE = "CUTI_APPROVE";
        public static final String CUTI_WRITE = "CUTI_WRITE";
        public static final String PENGGAJIAN_READ = "PENGGAJIAN_READ";
        public static final String PENGGAJIAN_WRITE = "PENGGAJIAN_WRITE";
        public static final String PENGGAJIAN_DELETE = "PENGGAJIAN_DELETE";
        public static final String PENGGAJIAN_PROCESS = "PENGGAJIAN_PROCESS";
        public static final String LAPORAN_READ = "LAPORAN_READ";
        public static final String SYSTEM_MANAGE_USER = "SYSTEM_MANAGE_USER";
        public static final String SYSTEM_MANAGE_ROLE = "SYSTEM_MANAGE_ROLE";
    }
}
