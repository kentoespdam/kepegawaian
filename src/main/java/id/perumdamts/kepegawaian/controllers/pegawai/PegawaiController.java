package id.perumdamts.kepegawaian.controllers.pegawai;


import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.config.PegawaiProperties;
import id.perumdamts.kepegawaian.dto.commons.*;
import id.perumdamts.kepegawaian.dto.pegawai.pegawai.*;
import id.perumdamts.kepegawaian.entities.commons.EStatusPegawai;
import id.perumdamts.kepegawaian.services.pegawai.pegawai.PegawaiCommandService;
import id.perumdamts.kepegawaian.services.pegawai.pegawai.PegawaiOwnershipGuard;
import id.perumdamts.kepegawaian.services.pegawai.pegawai.PegawaiQueryService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Data Pegawai — Pegawai")
@RestController
@RequiredArgsConstructor
@RequestMapping("/pegawai")
public class PegawaiController {
    private final PegawaiQueryService queryService;
    private final PegawaiCommandService commandService;
    private final PegawaiOwnershipGuard ownershipGuard;
    private final PegawaiProperties pegawaiProperties;
    private final Validator validator;

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "List data dengan paginasi")
    @GetMapping
    public ResponseEntity<PageResult<Page<PegawaiTableResponse>>> index(@ParameterObject @Valid PegawaiRequest request) {
        return CustomResult.page(queryService.findTablePage(request));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "Daftar semua data")
    @GetMapping("/list")
    public ResponseEntity<ListResult<PegawaiListResponse>> list(@ParameterObject @Valid PegawaiListRequest request) {
        return CustomResult.list(queryService.findAll(request));
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Detail data milik sendiri")
    @GetMapping("/me")
    public ResponseEntity<SingleResult<PegawaiResponseDetail>> findMe() {
        return CustomResult.any(queryService.findById(ownershipGuard.selfPegawaiId()));
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Session milik sendiri")
    @GetMapping("/me/session")
    public ResponseEntity<SingleResult<PegawaiResponseSession>> findSessionMe() {
        return CustomResult.any(queryService.findSession(ownershipGuard.selfPegawaiId()));
    }

    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Ringkasan milik sendiri")
    @GetMapping("/me/ringkasan")
    public ResponseEntity<SingleResult<PegawaiResponseRingkasan>> findRingkasanMe() {
        return CustomResult.any(queryService.findRingkasan(ownershipGuard.selfPegawaiId()));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "Detail data berdasarkan ID")
    @GetMapping("/{id}")
    public ResponseEntity<SingleResult<PegawaiResponseDetail>> findById(@PathVariable Long id) {
        return CustomResult.any(queryService.findById(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "find by nipam")
    @GetMapping("/{nipam}/nipam")
    public ResponseEntity<SingleResult<PegawaiResponse>> findByNipam(@PathVariable String nipam) {
        return CustomResult.any(queryService.findByNipam(nipam));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "find ringkasan")
    @GetMapping("/{id}/ringkasan")
    public ResponseEntity<SingleResult<PegawaiResponseRingkasan>> findRingkasan(@PathVariable Long id) {
        return CustomResult.any(queryService.findRingkasan(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "find session")
    @GetMapping("/{id}/session")
    public ResponseEntity<SingleResult<PegawaiResponseSession>> findSession(@PathVariable Long id) {
        return CustomResult.any(queryService.findSession(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "find mutasi context")
    @GetMapping("/{id}/mutasi-context")
    public ResponseEntity<SingleResult<PegawaiResponseMutasiContext>> findMutasiContext(@PathVariable Long id) {
        return CustomResult.any(queryService.findMutasiContext(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_WRITE + "')")
    @Operation(summary = "Simpan data baru")
    @PostMapping
    public ResponseEntity<SavedResult<Long>> save(@Valid @RequestBody PegawaiPostRequest request) {
        if (request.getStatusPegawai().equals(EStatusPegawai.PEGAWAI)
                && !pegawaiProperties.excludedJabatanIds().contains(request.getJabatanId())) {
            Set<ConstraintViolation<PegawaiPostRequest>> violations = validator.validate(request, PegawaiTetap.class);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
        }
        return CustomResult.save(commandService.save(request));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_READ + "')")
    @Operation(summary = "batch by ids")
    @PostMapping("/batch-by-ids")
    public ResponseEntity<ListResult<PegawaiListResponse>> batchByIds(@Valid @RequestBody PegawaiBatchIdsRequest request) {
        return CustomResult.list(queryService.findByIds(request.getIds()));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_WRITE + "')")
    @Operation(summary = "save batch")
    @PostMapping("/batch")
    public ResponseEntity<SavedResult<String>> saveBatch(@Valid @RequestBody List<PegawaiPostRequest> requests) {
        return CustomResult.save(commandService.saveBatch(requests));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_WRITE + "')")
    @Operation(summary = "Perbarui data")
    @PutMapping("/{id}")
    public ResponseEntity<SavedResult<Long>> update(@PathVariable Long id,
                                                     @Valid @RequestBody PegawaiPutRequest request) {
        return CustomResult.save(commandService.update(id, request));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_WRITE + "')")
    @Operation(summary = "Perbarui sebagian gaji")
    @PatchMapping("/{id}/gaji")
    public ResponseEntity<SavedResult<Long>> patchGaji(@PathVariable Long id,
                                                        @Valid @RequestBody PegawaiPatchGaji request) {
        return CustomResult.save(commandService.patchGaji(id, request));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_WRITE + "')")
    @Operation(summary = "Perbarui sebagian profil")
    @PatchMapping("/{id}/profil")
    public ResponseEntity<SavedResult<Long>> patchProfil(@PathVariable Long id,
                                                          @Valid @RequestBody PegawaiPatchProfil request) {
        if (!id.equals(request.getId())) {
            throw new IllegalArgumentException("Unknown Pegawai");
        }
        return CustomResult.save(commandService.patchProfil(id, request));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PEGAWAI_DELETE + "')")
    @Operation(summary = "Hapus data berdasarkan ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<DeletedResult> deleteById(@PathVariable Long id) {
        return CustomResult.delete(commandService.deleteById(id));
    }
}
