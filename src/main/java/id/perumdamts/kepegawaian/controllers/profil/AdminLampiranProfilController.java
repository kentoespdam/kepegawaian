package id.perumdamts.kepegawaian.controllers.profil;

import id.perumdamts.kepegawaian.entities.commons.EJenisLampiranProfil;
import id.perumdamts.kepegawaian.enums.AppPermission;
import id.perumdamts.kepegawaian.services.profil.lampiranProfil.LampiranProfilQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin — Admin Lampiran Profil")
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/profil/lampiran")
public class AdminLampiranProfilController {
    private final LampiranProfilQueryService queryService;

    @PreAuthorize("hasAuthority('" + AppPermission.Authority.PROFIL_READ + "')")
    @Operation(summary = "Ambil file")
    @GetMapping("/file/{jenis}/{id}")
    public ResponseEntity<?> getFile(@PathVariable EJenisLampiranProfil jenis, @PathVariable Long id) {
        return queryService.getFileLampiranById(jenis, id);
    }
}
