package id.perumdamts.kepegawaian.config.security;

import id.perumdamts.kepegawaian.controllers.laporan.kepegawaian.LaporanDaftarPensiunController;
import id.perumdamts.kepegawaian.controllers.penggajian.GajiBatchMasterController;
import id.perumdamts.kepegawaian.dto.laporan.kepegawaian.EFilterLta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * ADR-0063: DEV dengan daftar Permission terbatas hanya lolos guard untuk Permission
 * yang ada di daftar. Endpoint di luar daftar harus ditolak guard permission-only.
 */
@SpringBootTest
class DevAuthEndpointGuardTest {

    @Autowired
    private LaporanDaftarPensiunController laporanController;

    @Autowired
    private GajiBatchMasterController gajiBatchMasterController;

    @Test
    void limitedDev_deniedByControllerPermissionGuard() throws Exception {
        DevAuthFilter filter = new DevAuthFilter();
        ReflectionTestUtils.setField(filter, "devPermissions", "PEGAWAI:READ");

        try {
            filter.doFilter(
                    new MockHttpServletRequest("GET", "/laporan/kepegawaian/daftar_pensiun"),
                    new MockHttpServletResponse(),
                    (req, res) -> laporanController.fetch(EFilterLta.BULAN_INI));
            fail("Guard harus menolak DEV yang tidak punya Permission LAPORAN:READ");
        } catch (Exception e) {
            assertTrue(hasAccessDenied(e),
                    "Harus ditolak oleh guard Permission, bukan error lain: " + e);
        }
    }

    @Test
    void limitedDev_deniedOnSlipAdminByPenggajianReadGuard() throws Exception {
        DevAuthFilter filter = new DevAuthFilter();
        ReflectionTestUtils.setField(filter, "devPermissions", "PEGAWAI:READ");

        try {
            filter.doFilter(
                    new MockHttpServletRequest("GET", "/penggajian/batch/master/admin/1/slip-gaji"),
                    new MockHttpServletResponse(),
                    (req, res) -> gajiBatchMasterController.downloadSlipGajiAdmin(1L));
            fail("Guard harus menolak DEV yang tidak punya Permission PENGGAJIAN:READ");
        } catch (Exception e) {
            assertTrue(hasAccessDenied(e),
                    "Harus ditolak oleh guard Permission, bukan error lain: " + e);
        }
    }

    private static boolean hasAccessDenied(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof AccessDeniedException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
