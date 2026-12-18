package id.perumdamts.kepegawaian.controllers.kepegawaian;


import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.dto.commons.*;
import id.perumdamts.kepegawaian.dto.kepegawaian.riwayatKontrak.RiwayatKontrakPostRequest;
import id.perumdamts.kepegawaian.dto.kepegawaian.riwayatKontrak.RiwayatKontrakPutRequest;
import id.perumdamts.kepegawaian.dto.kepegawaian.riwayatKontrak.RiwayatKontrakQuery;
import id.perumdamts.kepegawaian.dto.kepegawaian.riwayatKontrak.RiwayatKontrakRequest;
import id.perumdamts.kepegawaian.services.kepegawaian.riwayatKontrak.RiwayatKontrakCommandService;
import id.perumdamts.kepegawaian.services.kepegawaian.riwayatKontrak.RiwayatKontrakQueryService;
import id.perumdamts.kepegawaian.services.pegawai.pegawai.PegawaiOwnershipGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Kepegawaian — Riwayat Kontrak")
@RestController
@RequestMapping("/kepegawaian/riwayat/kontrak")
@RequiredArgsConstructor
public class RiwayatKontrakController {
    private final RiwayatKontrakCommandService commandService;
    private final RiwayatKontrakQueryService queryService;
    private final PegawaiOwnershipGuard ownershipGuard;

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.KEPEGAWAIAN_READ + "')")
    @Operation(summary = "List data dengan paginasi")
    @GetMapping("/pegawai/{id}")
    public ResponseEntity<PageResult<Page<RiwayatKontrakQuery>>> index(@PathVariable Long id, @Valid @ParameterObject RiwayatKontrakRequest request) {
        request.setPegawaiId(id);
        return CustomResult.page(queryService.findPage(request));
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List riwayat kontrak milik sendiri")
    @GetMapping("/self")
    public ResponseEntity<PageResult<Page<RiwayatKontrakQuery>>> indexSelf(@Valid @ParameterObject RiwayatKontrakRequest request) {
        request.setPegawaiId(ownershipGuard.selfPegawaiId());
        return CustomResult.page(queryService.findPage(request));
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Detail riwayat kontrak milik sendiri")
    @GetMapping("/self/{id}")
    public ResponseEntity<SingleResult<RiwayatKontrakQuery>> detailSelf(@PathVariable Long id) {
        ownershipGuard.assertSelfPegawai(queryService.findOwnerPegawaiId(id));
        return CustomResult.any(queryService.findById(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.KEPEGAWAIAN_READ + "')")
    @Operation(summary = "Detail data berdasarkan ID")
    @GetMapping("/{id}")
    public ResponseEntity<SingleResult<RiwayatKontrakQuery>> findById(@PathVariable Long id) {
        return CustomResult.any(queryService.findById(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.KEPEGAWAIAN_WRITE + "')")
    @Operation(summary = "Simpan data baru")
    @PostMapping
    public ResponseEntity<SavedResult<Long>> save(@Valid @RequestBody RiwayatKontrakPostRequest request) {
        return CustomResult.save(SavedStatus.build(ESaveStatus.SUCCESS, commandService.save(request).getId()));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.KEPEGAWAIAN_WRITE + "')")
    @Operation(summary = "Perbarui data")
    @PutMapping("/{id}")
    public ResponseEntity<SavedResult<Long>> update(@PathVariable Long id, @Valid @RequestBody RiwayatKontrakPutRequest request) {
        return CustomResult.save(SavedStatus.build(ESaveStatus.SUCCESS, commandService.update(id, request).getId()));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.KEPEGAWAIAN_DELETE + "')")
    @Operation(summary = "Hapus data")
    @DeleteMapping("/{id}")
    public ResponseEntity<DeletedResult> delete(@PathVariable Long id) {
        return CustomResult.delete(commandService.delete(id));
    }
}
