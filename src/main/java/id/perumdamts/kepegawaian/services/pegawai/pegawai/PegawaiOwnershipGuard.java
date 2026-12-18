package id.perumdamts.kepegawaian.services.pegawai.pegawai;

import id.perumdamts.kepegawaian.dto.appwrite.AppwriteUser;
import id.perumdamts.kepegawaian.exceptions.NotFoundException;
import id.perumdamts.kepegawaian.repositories.pegawai.jpa.PegawaiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Ownership guard self-service data pegawai & riwayat (keputusan grill 2026-12-17).
 *
 * <p>Identitas di-resolve dari principal ({@code $id} = {@code pegawai.id}). Gagal,
 * non-numerik, atau {@code DEV} → 404. Data milik pegawai lain → 404 (disamarkan).</p>
 */
@Component
@RequiredArgsConstructor
public class PegawaiOwnershipGuard {
    private static final String UNKNOWN_PEGAWAI = "Unknown Pegawai";

    private final PegawaiRepository pegawaiRepository;

    /** ID pegawai milik principal saat ini; DEV, non-numerik, atau tanpa data pegawai → 404. */
    public Long selfPegawaiId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppwriteUser user)) {
            throw new NotFoundException(UNKNOWN_PEGAWAI);
        }
        if ("DEV".equals(user.get$id())) {
            throw new NotFoundException("Self-service tidak tersedia untuk DEV — gunakan endpoint admin");
        }
        Long pegawaiId;
        try {
            pegawaiId = Long.valueOf(user.get$id());
        } catch (NumberFormatException e) {
            throw new NotFoundException(UNKNOWN_PEGAWAI);
        }
        return pegawaiRepository.findById(pegawaiId)
                .orElseThrow(() -> new NotFoundException(UNKNOWN_PEGAWAI))
                .getId();
    }

    /** Lempar 404 bila {@code pegawaiId} bukan milik principal. */
    public void assertSelfPegawai(Long pegawaiId) {
        Long selfId = selfPegawaiId();
        if (pegawaiId == null || !selfId.equals(pegawaiId)) {
            throw new NotFoundException(UNKNOWN_PEGAWAI);
        }
    }
}
