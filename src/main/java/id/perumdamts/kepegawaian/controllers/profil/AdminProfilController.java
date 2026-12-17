package id.perumdamts.kepegawaian.controllers.profil;


import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.dto.commons.CustomResult;
import id.perumdamts.kepegawaian.dto.commons.ESaveStatus;
import id.perumdamts.kepegawaian.dto.commons.SavedResult;
import id.perumdamts.kepegawaian.dto.commons.SavedStatus;
import id.perumdamts.kepegawaian.dto.profil.biodata.BiodataPatchRequest;
import id.perumdamts.kepegawaian.services.profil.biodata.BiodataCommandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Admin edit profil (ADR-0038, ADR-0063): PATCH /admin/profil/{id} — pemegang
 * Permission PROFIL:APPROVE mengedit profil siapapun, TIDAK PERNAH trigger
 * changedStatus (langsung stable). Guard permission-only, tanpa cabang role.
 */
@Tag(name = "Admin — Admin Profil")
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/profil")
public class AdminProfilController {
    private final BiodataCommandService commandService;

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_APPROVE + "')")
    @Operation(summary = "Perbarui sebagian biodata admin")
    @PatchMapping("/{id}")
    public ResponseEntity<SavedResult<String>> patchBiodataAdmin(@PathVariable String id,
                                                                  @Valid @RequestBody BiodataPatchRequest request) {
        return CustomResult.save(SavedStatus.build(ESaveStatus.SUCCESS, commandService.patchBiodata(id, request, false)));
    }
}
