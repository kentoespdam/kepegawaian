package id.perumdamts.kepegawaian.enums;

import lombok.Getter;

@Getter
public enum AppPermission {
    MASTER_WRITE("MASTER_WRITE", "Master Write", "MASTER"),
    MASTER_DELETE("MASTER_DELETE", "Master Delete", "MASTER"),

    PEGAWAI_READ("PEGAWAI_READ", "Pegawai Read", "PEGAWAI"),
    PEGAWAI_WRITE("PEGAWAI_WRITE", "Pegawai Write", "PEGAWAI"),
    PEGAWAI_DELETE("PEGAWAI_DELETE", "Pegawai Delete", "PEGAWAI"),

    KEPEGAWAIAN_READ("KEPEGAWAIAN_READ", "Kepegawaian Read", "KEPEGAWAIAN"),
    KEPEGAWAIAN_WRITE("KEPEGAWAIAN_WRITE", "Kepegawaian Write", "KEPEGAWAIAN"),
    KEPEGAWAIAN_DELETE("KEPEGAWAIAN_DELETE", "Kepegawaian Delete", "KEPEGAWAIAN"),

    PROFIL_READ("PROFIL_READ", "Profil Read", "PROFIL"),
    PROFIL_APPROVE("PROFIL_APPROVE", "Profil Approve", "PROFIL"),

    CUTI_READ("CUTI_READ", "Cuti Read", "CUTI"),
    CUTI_APPROVE("CUTI_APPROVE", "Cuti Approve", "CUTI"),
    CUTI_WRITE("CUTI_WRITE", "Cuti Write", "CUTI"),

    PENGGAJIAN_READ("PENGGAJIAN_READ", "Penggajian Read", "PENGGAJIAN"),
    PENGGAJIAN_WRITE("PENGGAJIAN_WRITE", "Penggajian Write", "PENGGAJIAN"),
    PENGGAJIAN_DELETE("PENGGAJIAN_DELETE", "Penggajian Delete", "PENGGAJIAN"),
    PENGGAJIAN_PROCESS("PENGGAJIAN_PROCESS", "Penggajian Process", "PENGGAJIAN"),

    LAPORAN_READ("LAPORAN_READ", "Laporan Read", "LAPORAN"),

    SYSTEM_MANAGE_USER("SYSTEM_MANAGE_USER", "System Manage User", "SYSTEM"),
    SYSTEM_MANAGE_ROLE("SYSTEM_MANAGE_ROLE", "System Manage Role", "SYSTEM");

    private final String authority;
    private final String label;
    private final String group;

    AppPermission(String authority, String label, String group) {
        this.authority = authority;
        this.label = label;
        this.group = group;
    }

    public static class Authority {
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
