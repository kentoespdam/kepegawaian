package id.perumdamts.kepegawaian.services.laporan.kepegawaian;

import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunCountResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.EFilterLta;
import id.perumdamts.kepegawaian.repositories.laporan.kepegawaian.DaftarPensiunRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DaftarPensiunService {
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
  private static final String TEMPLATE_PATH = "/templates/laporan/template_daftar_pensiun.xlsx";

  private final DaftarPensiunRepository repository;

  public List<DaftarPensiunResponse> fetch(EFilterLta filter) {
    return repository.fetch(filter);
  }

  public DaftarPensiunCountResponse count(EFilterLta filter) {
    return new DaftarPensiunCountResponse(repository.count(filter));
  }

  public ByteArrayResource exportExcel(EFilterLta filter) {
    List<DaftarPensiunResponse> data = fetch(filter);
    YearMonth targetMonth = repository.resolveTargetMonth(filter);
    String title =
        "BULAN: "
            + ExcelDateHelper.monthName(targetMonth.getMonthValue(), targetMonth.getYear())
                .toUpperCase(Locale.ROOT);

    try (var in = getClass().getResourceAsStream(TEMPLATE_PATH);
        var wb = new XSSFWorkbook(Objects.requireNonNull(in, "Template not found: " + TEMPLATE_PATH))) {
      var ws = wb.getSheetAt(0);
      ExcelDateHelper.setTitle(ws.getRow(1), ws, title, 15);

      int rowNum = 5;
      int[] maxChars = new int[16];
      for (int i = 0; i < data.size(); i++) {
        writeRow(ws.createRow(rowNum++), data.get(i), i + 1, maxChars);
      }

      for (int col = 0; col < maxChars.length; col++) {
        int desired = Math.min(50, maxChars[col] + 4) * 256;
        if (desired > ws.getColumnWidth(col)) {
          ws.setColumnWidth(col, desired);
        }
      }

      var out = new ByteArrayOutputStream();
      wb.write(out);
      return new ByteArrayResource(out.toByteArray());
    } catch (IOException e) {
      throw new IllegalStateException("Failed to generate Daftar Pensiun Excel", e);
    }
  }

  private void writeRow(Row row, DaftarPensiunResponse r, int idx, int[] maxChars) {
    writeCell(row, 0, idx, maxChars, "bold", "allborder");
    writeCell(row, 1, r.nama(), maxChars, "allborder");
    writeCell(row, 2, r.nipam(), maxChars, "allborder");
    writeCell(row, 3, r.namaJabatan(), maxChars, "allborder");
    writeCell(row, 4, formatDate(r.tmtJabatan()), maxChars, "allborder");
    writeCell(row, 5, r.pangkat(), maxChars, "allborder");
    writeCell(row, 6, r.golongan(), maxChars, "allborder");
    writeCell(row, 7, formatDate(r.tmtGolongan()), maxChars, "allborder");
    writeCell(row, 8, r.mkgTahun(), maxChars, "allborder");
    writeCell(row, 9, r.mkgBulan(), maxChars, "allborder");
    writeCell(row, 10, formatDate(r.tmtKerja()), maxChars, "allborder");
    writeCell(row, 11, r.mkTahun(), maxChars, "allborder");
    writeCell(row, 12, r.mkBulan(), maxChars, "allborder");
    writeCell(
        row, 13, joinNonBlank(r.jenjangPendidikan(), r.jurusan(), r.tahunLulus()), maxChars, "allborder");
    writeCell(
        row, 14, joinNonBlank(r.tempatLahir(), formatDate(r.tanggalLahir())), maxChars, "allborder");
    writeCell(row, 15, formatDate(r.tmtPensiun()), maxChars, "allborder");
  }

  private void writeCell(Row row, int col, Object value, int[] maxChars, String... styles) {
    ExcelDateHelper.writeStyledCell(row, col, value, styles);
    if (value != null) {
      int len = String.valueOf(value).length();
      if (len > maxChars[col]) {
        maxChars[col] = len;
      }
    }
  }

  private String formatDate(LocalDate date) {
    return date != null ? date.format(DATE_FORMATTER) : null;
  }

  private String joinNonBlank(Object... parts) {
    return Arrays.stream(parts)
        .filter(Objects::nonNull)
        .map(String::valueOf)
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .collect(Collectors.joining(" "));
  }
}
