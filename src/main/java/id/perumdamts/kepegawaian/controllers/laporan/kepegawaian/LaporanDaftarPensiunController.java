package id.perumdamts.kepegawaian.controllers.laporan.kepegawaian;

import id.perumdamts.kepegawaian.dto.commons.CustomResult;
import id.perumdamts.kepegawaian.dto.commons.SingleResult;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunCountResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.DaftarPensiunResponse;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.EFilterLta;
import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.services.laporan.kepegawaian.DaftarPensiunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Laporan — Laporan Daftar Pensiun")
@RestController
@RequestMapping("/laporan/kepegawaian/daftar_pensiun")
@RequiredArgsConstructor
public class LaporanDaftarPensiunController {
  private final DaftarPensiunService service;

  @PreAuthorize(
      "hasRole('ADMIN') or hasAuthority('" + AppPermission.Authority.LAPORAN_READ + "')")
  @Operation(summary = "lap daftar pensiun")
  @GetMapping()
  public ResponseEntity<SingleResult<List<DaftarPensiunResponse>>> fetch(
      @RequestParam(required = false, defaultValue = "BULAN_INI") EFilterLta filter) {
    return CustomResult.any(service.fetch(filter));
  }

  @PreAuthorize(
      "hasRole('ADMIN') or hasAuthority('" + AppPermission.Authority.LAPORAN_READ + "')")
  @Operation(summary = "lap daftar pensiun count")
  @GetMapping("/count")
  public ResponseEntity<SingleResult<DaftarPensiunCountResponse>> count(
      @RequestParam(required = false, defaultValue = "BULAN_INI") EFilterLta filter) {
    return CustomResult.any(service.count(filter));
  }

  @PreAuthorize(
      "hasRole('ADMIN') or hasAuthority('" + AppPermission.Authority.LAPORAN_READ + "')")
  @Operation(summary = "lap daftar pensiun excel")
  @GetMapping("/excel")
  public ResponseEntity<?> exportExcel(
      @RequestParam(required = false, defaultValue = "BULAN_INI") EFilterLta filter) {
    var resource = service.exportExcel(filter);
    return ResponseEntity.ok()
        .contentLength(resource.contentLength())
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"lap_daftar_pensiun.xlsx\"")
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(resource);
  }
}
