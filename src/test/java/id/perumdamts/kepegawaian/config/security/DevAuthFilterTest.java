package id.perumdamts.kepegawaian.config.security;

import id.perumdamts.kepegawaian.dto.appwrite.AppwriteUser;
import id.perumdamts.kepegawaian.enums.AppPermission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DevAuthFilterTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private DevAuthFilter filterWith(String permissions) {
        DevAuthFilter filter = new DevAuthFilter();
        ReflectionTestUtils.setField(filter, "devPermissions", permissions);
        return filter;
    }

    private Authentication runFilter(DevAuthFilter filter, MockHttpServletRequest request) throws Exception {
        AtomicReference<Authentication> captured = new AtomicReference<>();
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) ->
                captured.set(SecurityContextHolder.getContext().getAuthentication()));
        return captured.get();
    }

    private Set<String> authoritiesOf(Authentication auth) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void defaultGivesAllEnumPermissionsWithoutRoles() throws Exception {
        Authentication auth = runFilter(filterWith(""), new MockHttpServletRequest("GET", "/test"));
        assertNotNull(auth);
        AppwriteUser user = (AppwriteUser) auth.getPrincipal();
        assertEquals("DEV", user.get$id());

        Set<String> authorities = authoritiesOf(auth);
        assertEquals(AppPermission.values().length, authorities.size());
        assertTrue(authorities.containsAll(
                java.util.Arrays.stream(AppPermission.values()).map(AppPermission::getAuthority).toList()));
        assertTrue(authorities.stream().noneMatch(a -> a.startsWith("ROLE_")));
    }

    @Test
    void limitedOverrideGivesOnlyListedPermissions() throws Exception {
        Authentication auth = runFilter(filterWith("PEGAWAI:READ, CUTI:READ, INVALID:X"),
                new MockHttpServletRequest("GET", "/test"));
        assertNotNull(auth);
        assertEquals(Set.of("PEGAWAI:READ", "CUTI:READ"), authoritiesOf(auth));
    }

    @Test
    void noneOverrideGivesNoPermissions() throws Exception {
        Authentication auth = runFilter(filterWith("none"), new MockHttpServletRequest("GET", "/test"));
        assertNotNull(auth);
        assertTrue(authoritiesOf(auth).isEmpty());
    }

    @Test
    void bearerTokenSkipsDevInjection() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test");
        request.addHeader("Authorization", "Bearer some-token");
        Authentication auth = runFilter(filterWith(""), request);
        assertNull(auth);
    }
}
