package id.perumdamts.kepegawaian.controllers.profil;

import id.perumdamts.kepegawaian.dto.commons.*;
import id.perumdamts.kepegawaian.dto.profil.biodata.*;
import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.services.profil.biodata.BiodataQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Admin — Admin Biodata")
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/profil/biodata")
public class AdminBiodataController {
    private final BiodataQueryService queryService;

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_READ + "')")
    @Operation(summary = "List data dengan paginasi")
    @GetMapping
    public ResponseEntity<PageResult<Page<BiodataQuery>>> index(@Valid @ParameterObject BiodataIndexQuery query) {
        return CustomResult.page(queryService.pageQuery(query));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_READ + "')")
    @Operation(summary = "Daftar semua data")
    @GetMapping("/list")
    public ResponseEntity<ListResult<BiodataQuery>> list() {
        return CustomResult.list(queryService.findAll());
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_READ + "')")
    @Operation(summary = "Detail data berdasarkan ID")
    @GetMapping("/{id}")
    public ResponseEntity<SingleResult<BiodataDetail>> findById(@PathVariable String id) {
        return CustomResult.any(queryService.getById(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_READ + "')")
    @Operation(summary = "Ambil dashboard")
    @GetMapping("/{id}/dashboard")
    public ResponseEntity<SingleResult<BiodataDashboardResponse>> getDashboard(@PathVariable String id) {
        return CustomResult.any(queryService.getDashboard(id));
    }

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_READ + "')")
    @Operation(summary = "Ambil foto profil")
    @GetMapping("/{id}/foto-profil")
    public ResponseEntity<?> getFotoProfil(@PathVariable String id) {
        return queryService.findFotoProfil(id);
    }
}
