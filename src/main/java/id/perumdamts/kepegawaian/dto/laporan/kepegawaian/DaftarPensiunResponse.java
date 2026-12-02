package id.perumdamts.kepegawaian.dto.laporan.kepegawaian;

import java.time.LocalDate;

public record DaftarPensiunResponse(
        Long id,
        String nama,
        String nipam,
        String namaJabatan,
        LocalDate tmtJabatan,
        String pangkat,
        String golongan,
        LocalDate tmtGolongan,
        Integer mkgTahun,
        Integer mkgBulan,
        LocalDate tmtKerja,
        Integer mkTahun,
        Integer mkBulan,
        String jenjangPendidikan,
        String jurusan,
        Integer tahunLulus,
        String tempatLahir,
        LocalDate tanggalLahir,
        LocalDate tmtPensiun) {}
