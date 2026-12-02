package id.perumdamts.kepegawaian.repositories.laporan.kepegawaian;

import static id.perumdamts.kepegawaian.jooq.tables.Biodata.BIODATA;
import static id.perumdamts.kepegawaian.jooq.tables.Golongan.GOLONGAN;
import static id.perumdamts.kepegawaian.jooq.tables.Jabatan.JABATAN;
import static id.perumdamts.kepegawaian.jooq.tables.JenjangPendidikan.JENJANG_PENDIDIKAN;
import static id.perumdamts.kepegawaian.jooq.tables.Pegawai.PEGAWAI;
import static id.perumdamts.kepegawaian.jooq.tables.Pendidikan.PENDIDIKAN;

import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.EFilterLta;
import id.perumdamts.kepegawaian.entities.commons.EStatusKerja;
import id.perumdamts.kepegawaian.entities.commons.EStatusPegawai;
import id.perumdamts.kepegawaian.mapper.laporan.kepegawaian.DaftarPensiunRecordMapper;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DaftarPensiunRepository {
  private final DSLContext dsl;

  public YearMonth resolveTargetMonth(EFilterLta filter) {
    EFilterLta safeFilter = filter != null ? filter : EFilterLta.BULAN_INI;
    int adjustment =
        switch (safeFilter) {
          case BULAN_INI -> 0;
          case GTE_1 -> 1;
          case GTE_2 -> 2;
        };
    return YearMonth.now(ZoneId.systemDefault()).plusMonths(adjustment);
  }

  public List<DaftarPensiunResponse> fetch(EFilterLta filter) {
    YearMonth targetMonth = resolveTargetMonth(filter);
    LocalDate targetMonthStart = targetMonth.atDay(1);

    var mkgMonths =
        DSL.field(
            "TIMESTAMPDIFF(MONTH, {0}, {1})",
            Integer.class,
            PEGAWAI.TMT_GOLONGAN,
            DSL.val(targetMonthStart));
    var mkMonths =
        DSL.field(
            "TIMESTAMPDIFF(MONTH, {0}, {1})",
            Integer.class,
            PEGAWAI.TMT_KERJA,
            DSL.val(targetMonthStart));

    return dsl.select(
            PEGAWAI.ID,
            BIODATA.NAMA,
            PEGAWAI.NIPAM,
            JABATAN.NAMA.as("nama_jabatan"),
            PEGAWAI.TMT_JABATAN,
            GOLONGAN.PANGKAT,
            GOLONGAN.GOLONGAN_,
            PEGAWAI.TMT_GOLONGAN,
            mkgMonths.as("mkgMonths"),
            PEGAWAI.TMT_KERJA,
            mkMonths.as("mkMonths"),
            JENJANG_PENDIDIKAN.NAMA.as("jenjang_pendidikan"),
            PENDIDIKAN.JURUSAN,
            PENDIDIKAN.TAHUN_LULUS,
            BIODATA.TEMPAT_LAHIR,
            BIODATA.TANGGAL_LAHIR)
        .from(requiredTables())
        .leftJoin(PENDIDIKAN)
        .on(
            BIODATA
                .NIK
                .eq(PENDIDIKAN.BIODATA_ID)
                .and(PENDIDIKAN.IS_LATEST.eq((byte) 1))
                .and(PENDIDIKAN.IS_DELETED.isFalse()))
        .leftJoin(JENJANG_PENDIDIKAN)
        .on(PENDIDIKAN.JENJANG_ID.eq(JENJANG_PENDIDIKAN.ID))
        .where(buildConditions(targetMonth))
        .orderBy(JABATAN.LEVEL_ID.asc(), BIODATA.TANGGAL_LAHIR.asc())
        .fetch(DaftarPensiunRecordMapper::map);
  }

  public Long count(EFilterLta filter) {
    YearMonth targetMonth = resolveTargetMonth(filter);
    return dsl.selectCount()
        .from(requiredTables())
        .where(buildConditions(targetMonth))
        .fetchOptional(0, Long.class)
        .orElse(0L);
  }

  private Table<Record> requiredTables() {
    return PEGAWAI
        .join(BIODATA)
        .on(PEGAWAI.BIODATA_ID.eq(BIODATA.NIK))
        .join(JABATAN)
        .on(PEGAWAI.JABATAN_ID.eq(JABATAN.ID))
        .join(GOLONGAN)
        .on(PEGAWAI.GOLONGAN_ID.eq(GOLONGAN.ID));
  }

  private Condition buildConditions(YearMonth targetMonth) {
    return PEGAWAI
        .IS_DELETED
        .isFalse()
        .and(PEGAWAI.STATUS_PEGAWAI.eq((byte) EStatusPegawai.PEGAWAI.ordinal()))
        .and(
            PEGAWAI.STATUS_KERJA.in(
                (byte) EStatusKerja.DIRUMAHKAN.ordinal(),
                (byte) EStatusKerja.KARYAWAN_AKTIF.ordinal()))
        .and(
            DSL.condition(
                "DATE_ADD({0}, INTERVAL 56 YEAR) BETWEEN {1} AND {2}",
                BIODATA.TANGGAL_LAHIR,
                DSL.val(targetMonth.atDay(1)),
                DSL.val(targetMonth.atEndOfMonth())));
  }
}
