package id.perumdamts.kepegawaian.controllers.laporan.kepegawaian;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import id.perumdamts.kepegawaian.dto.commons.SingleResult;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunCountResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.EFilterLta;
import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.services.laporan.kepegawaian.DaftarPensiunService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;

class LaporanDaftarPensiunControllerTest {

  private final DaftarPensiunService service = mock(DaftarPensiunService.class);
  private final LaporanDaftarPensiunController controller =
      new LaporanDaftarPensiunController(service);

  @Test
  void fetch_returnsOkWithListData() {
    var item =
        new DaftarPensiunResponse(
            1L,
            "Budi",
            "8903001",
            "Kepala",
            LocalDate.of(2020, 1, 1),
            "Penata",
            "III/c",
            LocalDate.of(2021, 1, 1),
            5,
            2,
            LocalDate.of(1996, 1, 1),
            30,
            4,
            "S1",
            "Manajemen",
            2004,
            "Banyumas",
            LocalDate.of(1970, 5, 10),
            LocalDate.of(2026, 6, 1));
    when(service.fetch(EFilterLta.BULAN_INI)).thenReturn(List.of(item));

    ResponseEntity<SingleResult<List<DaftarPensiunResponse>>> response =
        controller.fetch(EFilterLta.BULAN_INI);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().getData().size());
    assertEquals("Budi", response.getBody().getData().getFirst().nama());
    verify(service).fetch(EFilterLta.BULAN_INI);
  }

  @Test
  void count_returnsOkWithCountResponse() {
    when(service.count(EFilterLta.GTE_2)).thenReturn(new DaftarPensiunCountResponse(7L));

    ResponseEntity<SingleResult<DaftarPensiunCountResponse>> response =
        controller.count(EFilterLta.GTE_2);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(7L, response.getBody().getData().count());
    verify(service).count(EFilterLta.GTE_2);
  }

  @Test
  void exportExcel_returnsOkWithOctetStreamAndAttachment() {
    byte[] fakeExcel = new byte[] {4, 5, 6};
    when(service.exportExcel(EFilterLta.BULAN_INI)).thenReturn(new ByteArrayResource(fakeExcel));

    ResponseEntity<?> response = controller.exportExcel(EFilterLta.BULAN_INI);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertArrayEquals(fakeExcel, ((ByteArrayResource) response.getBody()).getByteArray());

    String disposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
    assertNotNull(disposition, "Content-Disposition header must be set");
    assertTrue(disposition.contains("attachment"));
    assertTrue(disposition.contains("lap_daftar_pensiun.xlsx"));

    assertEquals(MediaType.APPLICATION_OCTET_STREAM, response.getHeaders().getContentType());
    assertEquals(fakeExcel.length, response.getHeaders().getContentLength());
  }

  @Test
  void endpoints_enforceAdminOrLaporanReadAuthorizationAndRoute() throws NoSuchMethodException {
    RequestMapping mapping =
        LaporanDaftarPensiunController.class.getAnnotation(RequestMapping.class);
    assertNotNull(mapping);
    assertArrayEquals(new String[] {"/laporan/kepegawaian/daftar_pensiun"}, mapping.value());

    var methods =
        List.of(
            LaporanDaftarPensiunController.class.getMethod("fetch", EFilterLta.class),
            LaporanDaftarPensiunController.class.getMethod("count", EFilterLta.class),
            LaporanDaftarPensiunController.class.getMethod("exportExcel", EFilterLta.class));
    for (var method : methods) {
      PreAuthorize auth = method.getAnnotation(PreAuthorize.class);
      assertNotNull(auth, "Missing @PreAuthorize on " + method.getName());
      assertEquals("hasAuthority('" + AppPermission.Authority.LAPORAN_READ + "')", auth.value());
      assertFalse(auth.value().contains("hasRole"));
    }
  }
}
