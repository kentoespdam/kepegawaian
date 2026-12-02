package id.perumdamts.kepegawaian.services.laporan.kepegawaian;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.EFilterLta;
import id.perumdamts.kepegawaian.repositories.laporan.kepegawaian.DaftarPensiunRepository;
import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DaftarPensiunServiceTest {

  @Mock private DaftarPensiunRepository repository;
  @InjectMocks private DaftarPensiunService service;

  private DaftarPensiunResponse sampleFull() {
    LocalDate dob = LocalDate.of(1970, 5, 10);
    return new DaftarPensiunResponse(
        1L,
        "Budi Santoso",
        "8903001",
        "Kepala Sub Bagian",
        LocalDate.of(2020, 1, 2),
        "Penata",
        "III/c",
        LocalDate.of(2022, 4, 1),
        12,
        3,
        LocalDate.of(1996, 3, 1),
        30,
        2,
        "S1",
        "Teknik Sipil",
        2005,
        "Purwokerto",
        dob,
        dob.plusMonths(673).withDayOfMonth(1));
  }

  private DaftarPensiunResponse sampleWithoutPendidikan() {
    LocalDate dob = LocalDate.of(1970, 5, 20);
    return new DaftarPensiunResponse(
        2L,
        "Siti Aminah",
        "8903002",
        "Staf Administrasi",
        null,
        "Pengatur",
        "II/c",
        LocalDate.of(2021, 10, 1),
        4,
        7,
        LocalDate.of(1998, 2, 1),
        28,
        3,
        null,
        null,
        null,
        "Banyumas",
        dob,
        dob.plusMonths(673).withDayOfMonth(1));
  }

  @Test
  void fetchReturnsData() {
    when(repository.fetch(EFilterLta.BULAN_INI)).thenReturn(List.of(sampleFull()));
    var result = service.fetch(EFilterLta.BULAN_INI);
    assertEquals(1, result.size());
    assertEquals("Budi Santoso", result.getFirst().nama());
    assertEquals(LocalDate.of(2026, 6, 1), result.getFirst().tmtPensiun());
  }

  @Test
  void countReturnsCountResponse() {
    when(repository.count(EFilterLta.GTE_1)).thenReturn(3L);
    var result = service.count(EFilterLta.GTE_1);
    assertEquals(3L, result.count());
  }

  @Test
  void exportExcelGeneratesValidWorkbookWithDynamicTitleAnd16Columns() throws Exception {
    when(repository.fetch(EFilterLta.GTE_1))
        .thenReturn(List.of(sampleFull(), sampleWithoutPendidikan()));
    when(repository.resolveTargetMonth(EFilterLta.GTE_1)).thenReturn(YearMonth.of(2026, 5));

    var resource = service.exportExcel(EFilterLta.GTE_1);
    assertNotNull(resource);
    assertTrue(resource.contentLength() > 0);

    try (var wb = new XSSFWorkbook(new ByteArrayInputStream(resource.getByteArray()))) {
      var ws = wb.getSheetAt(0);
      assertEquals(PrintSetup.A4_PAPERSIZE, ws.getPrintSetup().getPaperSize());
      assertTrue(ws.getPrintSetup().getLandscape());

      assertEquals(
          "DAFTAR PEGAWAI YANG AKAN MENDAPATKAN HAK PENSIUN",
          ws.getRow(0).getCell(0).getStringCellValue());
      assertEquals("BULAN: MEI 2026", ws.getRow(1).getCell(0).getStringCellValue());

      assertEquals("NO", ws.getRow(3).getCell(0).getStringCellValue());
      assertEquals("MASA KERJA GOL. TERAKHIR", ws.getRow(3).getCell(8).getStringCellValue());
      assertEquals("TH", ws.getRow(4).getCell(8).getStringCellValue());
      assertEquals("BLN", ws.getRow(4).getCell(9).getStringCellValue());
      assertEquals("MASA KERJA SELURUH", ws.getRow(3).getCell(11).getStringCellValue());
      assertEquals("TH", ws.getRow(4).getCell(11).getStringCellValue());
      assertEquals("BLN", ws.getRow(4).getCell(12).getStringCellValue());
      assertEquals("TMT PENSIUN", ws.getRow(3).getCell(15).getStringCellValue());

      var row5 = ws.getRow(5);
      assertEquals(1.0, row5.getCell(0).getNumericCellValue());
      assertEquals("Budi Santoso", row5.getCell(1).getStringCellValue());
      assertEquals("8903001", row5.getCell(2).getStringCellValue());
      assertEquals("Kepala Sub Bagian", row5.getCell(3).getStringCellValue());
      assertEquals("02.01.2020", row5.getCell(4).getStringCellValue());
      assertEquals("Penata", row5.getCell(5).getStringCellValue());
      assertEquals("III/c", row5.getCell(6).getStringCellValue());
      assertEquals("01.04.2022", row5.getCell(7).getStringCellValue());
      assertEquals(12.0, row5.getCell(8).getNumericCellValue());
      assertEquals(3.0, row5.getCell(9).getNumericCellValue());
      assertEquals("01.03.1996", row5.getCell(10).getStringCellValue());
      assertEquals(30.0, row5.getCell(11).getNumericCellValue());
      assertEquals(2.0, row5.getCell(12).getNumericCellValue());
      assertEquals("S1 Teknik Sipil 2005", row5.getCell(13).getStringCellValue());
      assertEquals("Purwokerto 10.05.1970", row5.getCell(14).getStringCellValue());
      assertEquals("01.06.2026", row5.getCell(15).getStringCellValue());

      var row6 = ws.getRow(6);
      assertEquals(2.0, row6.getCell(0).getNumericCellValue());
      assertEquals("Siti Aminah", row6.getCell(1).getStringCellValue());
      assertEquals("", row6.getCell(13).getStringCellValue());
      assertEquals("Banyumas 20.05.1970", row6.getCell(14).getStringCellValue());
      assertEquals("01.06.2026", row6.getCell(15).getStringCellValue());
    }
  }
}
