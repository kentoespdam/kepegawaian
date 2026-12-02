package id.perumdamts.kepegawaian.mapper.laporan.kepegawaian;

import static id.perumdamts.kepegawaian.jooq.tables.Biodata.BIODATA;
import static id.perumdamts.kepegawaian.jooq.tables.Golongan.GOLONGAN;
import static id.perumdamts.kepegawaian.jooq.tables.Pegawai.PEGAWAI;
import static id.perumdamts.kepegawaian.jooq.tables.Pendidikan.PENDIDIKAN;

import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunResponse;
import java.time.LocalDate;
import org.jooq.Record;

public final class DaftarPensiunRecordMapper {
  private DaftarPensiunRecordMapper() {
    throw new IllegalStateException("Utility class");
  }

  public static DaftarPensiunResponse map(Record r) {
    LocalDate tanggalLahir = r.get(BIODATA.TANGGAL_LAHIR);
    LocalDate tmtPensiun =
        tanggalLahir != null ? tanggalLahir.plusMonths(673).withDayOfMonth(1) : null;
    int[] mkg = splitMonths(r.get("mkgMonths", Integer.class));
    int[] mk = splitMonths(r.get("mkMonths", Integer.class));

    return new DaftarPensiunResponse(
        r.get(PEGAWAI.ID),
        r.get(BIODATA.NAMA),
        r.get(PEGAWAI.NIPAM),
        r.get("nama_jabatan", String.class),
        r.get(PEGAWAI.TMT_JABATAN),
        r.get(GOLONGAN.PANGKAT),
        r.get(GOLONGAN.GOLONGAN_),
        r.get(PEGAWAI.TMT_GOLONGAN),
        mkg != null ? mkg[0] : null,
        mkg != null ? mkg[1] : null,
        r.get(PEGAWAI.TMT_KERJA),
        mk != null ? mk[0] : null,
        mk != null ? mk[1] : null,
        r.get("jenjang_pendidikan", String.class),
        r.get(PENDIDIKAN.JURUSAN),
        r.get(PENDIDIKAN.TAHUN_LULUS),
        r.get(BIODATA.TEMPAT_LAHIR),
        tanggalLahir,
        tmtPensiun);
  }

  private static int[] splitMonths(Integer totalMonths) {
    if (totalMonths == null) return null;
    int safe = Math.max(0, totalMonths);
    return new int[] {safe / 12, safe % 12};
  }
}
