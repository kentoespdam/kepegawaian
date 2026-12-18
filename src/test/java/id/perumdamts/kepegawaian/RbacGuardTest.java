package id.perumdamts.kepegawaian;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import id.perumdamts.kepegawaian.enums.AppPermission;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ADR-0063: Permission adalah satu-satunya guard.
 * Role tidak boleh muncul di @PreAuthorize, nama Permission harus ada di enum,
 * dan setiap enum Permission wajib dipakai minimal satu controller.
 * Self-service endpoints menggunakan isAuthenticated() (tanpa hasAuthority).
 */
@AnalyzeClasses(packages = "id.perumdamts.kepegawaian.controllers")
class RbacGuardTest {

    /** Pola hasAuthority('NAMA') atau hasAuthority("NAMA"). */
    private static final Pattern HAS_AUTHORITY = Pattern.compile(
            "hasAuthority\\s*\\(\\s*['\"]([^'\"]+)['\"]\\s*\\)");

    /**
     * Tidak ada @PreAuthorize yang menggunakan role (hasRole/ROLE_).
     * Self-service endpoint menggunakan isAuthenticated() tanpa hasAuthority.
     */
    @ArchTest
    static void noRoleGuardInPreAuthorize(JavaClasses classes) {
        List<String> expressions = guardExpressions(classes);
        assertTrue(!expressions.isEmpty(), "Tidak ada @PreAuthorize yang ditemukan di controllers");
        List<String> violations = new ArrayList<>();
        for (String expression : expressions) {
            // Cek apakah expression berisi hasRole atau ROLE_
            if (expression.contains("hasRole") || expression.contains("ROLE_")) {
                violations.add(expression);
            }
        }
        assertTrue(violations.isEmpty(), "Guard masih memakai role: " + violations);
    }

    /**
     * Setiap @PreAuthorize guard harus berupa hasAuthority('...') atau isAuthenticated().
     * Self-service endpoint menggunakan isAuthenticated() tanpa hasAuthority.
     * Regex harus menerima isAuthenticated() maupun hasAuthority dengan 'or'.
     */
    @ArchTest
    static void onlyPermissionOrLoginGuard(JavaClasses classes) {
        List<String> expressions = guardExpressions(classes);
        List<String> violations = new ArrayList<>();
        for (String expression : expressions) {
            // Valid: hanyalah hasAuthority('PERMISSION') atau isAuthenticated()
            // atau kombinasi dengan 'or'
            boolean validHasAuth = expression.contains("hasAuthority") &&
                    !expression.contains("hasRole") &&
                    !expression.contains("ROLE_");
            boolean isAuth = "isAuthenticated()".equals(expression.trim());
            // Check for 'or' combinations like: hasAuthority('A') or hasAuthority('B')
            boolean orCombination = expression.contains(" or ") &&
                    expression.contains("hasAuthority");
            if (!validHasAuth && !isAuth && !orCombination) {
                violations.add(expression);
            }
        }
        assertTrue(violations.isEmpty(),
                "Guard harus hasAuthority('...') atau isAuthenticated(): " + violations);
    }

    /**
     * Setiap authority di @PreAuthorize wajib ada di enum AppPermission.
     */
    @ArchTest
    static void guardPermissionNamesExistInEnum(JavaClasses classes) {
        Set<String> known = new LinkedHashSet<>();
        for (AppPermission permission : AppPermission.values()) {
            known.add(permission.getAuthority());
        }
        Set<String> used = usedAuthorities(classes);
        assertTrue(!used.isEmpty(), "Tidak ada hasAuthority yang diekstrak dari controller");
        List<String> unknown = new ArrayList<>();
        for (String authority : used) {
            if (!known.contains(authority)) {
                unknown.add(authority);
            }
        }
        assertTrue(unknown.isEmpty(), "Nama Permission tidak ada di AppPermission: " + unknown);
    }

    /**
     * Setiap nilai enum AppPermission wajib di-enforce lewat hasAuthority di minimal
     * satu controller (method atau class). Guard isAuthenticated() untuk self-service
     * tidak dianggap sebagai enforcement permission, tetapi expression campuran
     * (isAuthenticated() or hasAuthority(...)) tetap diekstrak bagian hasAuthority-nya.
     * Test ini gagal jika ada permission yang dihapus dari semua controller.
     */
    @ArchTest
    static void everyEnumPermissionEnforcedInController(JavaClasses classes) {
        Set<String> used = usedAuthorities(classes);
        List<String> missing = new ArrayList<>();
        for (AppPermission permission : AppPermission.values()) {
            if (!used.contains(permission.getAuthority())) {
                missing.add(permission.getAuthority());
            }
        }
        assertTrue(missing.isEmpty(),
                "Permission belum dipakai di controller: " + missing);
    }

    /** Ekstrak semua nama permission dari ekspresi hasAuthority(...) di controller. */
    private static Set<String> usedAuthorities(JavaClasses classes) {
        Set<String> result = new LinkedHashSet<>();
        for (String expression : guardExpressions(classes)) {
            Matcher matcher = HAS_AUTHORITY.matcher(expression);
            while (matcher.find()) {
                result.add(matcher.group(1));
            }
        }
        return result;
    }

    private static List<String> guardExpressions(JavaClasses classes) {
        List<String> result = new ArrayList<>();
        for (JavaClass javaClass : classes) {
            if (javaClass.isAnnotatedWith(PreAuthorize.class)) {
                result.add(javaClass.getAnnotationOfType(PreAuthorize.class).value());
            }
            for (JavaMethod method : javaClass.getMethods()) {
                if (method.isAnnotatedWith(PreAuthorize.class)) {
                    result.add(method.getAnnotationOfType(PreAuthorize.class).value());
                }
            }
        }
        return result;
    }
}
