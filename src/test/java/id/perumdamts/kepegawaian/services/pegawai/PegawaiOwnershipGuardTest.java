package id.perumdamts.kepegawaian.services.pegawai;

import id.perumdamts.kepegawaian.dto.appwrite.AppwriteUser;
import id.perumdamts.kepegawaian.entities.pegawai.Pegawai;
import id.perumdamts.kepegawaian.exceptions.NotFoundException;
import id.perumdamts.kepegawaian.repositories.pegawai.jpa.PegawaiRepository;
import id.perumdamts.kepegawaian.services.pegawai.pegawai.PegawaiOwnershipGuard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * kepegawaian-z2l6.1: resolver identitas self pegawai berbasis pegawai.id.
 * Gagal, non-numerik, DEV, dan pegawai tanpa data → 404.
 */
@ExtendWith(MockitoExtension.class)
class PegawaiOwnershipGuardTest {

    @Mock private PegawaiRepository pegawaiRepository;
    @InjectMocks private PegawaiOwnershipGuard guard;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String $id) {
        AppwriteUser user = new AppwriteUser();
        user.set$id($id);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, java.util.List.of()));
    }

    @Test
    void selfPegawaiId_resolvesOwnPegawai() {
        loginAs("5");
        when(pegawaiRepository.findById(5L)).thenReturn(Optional.of(new Pegawai(5L)));

        assertEquals(5L, guard.selfPegawaiId());
        guard.assertSelfPegawai(5L);
    }

    @Test
    void selfPegawaiId_devThrows404() {
        loginAs("DEV");

        assertThrows(NotFoundException.class, guard::selfPegawaiId);
    }

    @Test
    void selfPegawaiId_nonNumericIdThrows404() {
        loginAs("abc");

        assertThrows(NotFoundException.class, guard::selfPegawaiId);
    }

    @Test
    void selfPegawaiId_missingPegawaiThrows404() {
        loginAs("5");
        when(pegawaiRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, guard::selfPegawaiId);
    }

    @Test
    void selfPegawaiId_withoutAppwritePrincipalThrows404() {
        SecurityContextHolder.clearContext();

        assertThrows(NotFoundException.class, guard::selfPegawaiId);
    }

    @Test
    void assertSelfPegawai_foreignPegawaiThrows404() {
        loginAs("5");
        when(pegawaiRepository.findById(5L)).thenReturn(Optional.of(new Pegawai(5L)));

        assertThrows(NotFoundException.class, () -> guard.assertSelfPegawai(6L));
    }
}
