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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ADR-0063: Permission adalah satu-satunya guard.
 * Role tidak boleh muncul di @PreAuthorize, nama Permission harus ada di enum,
 * dan setiap enum Permission wajib dipakai minimal satu controller.
 */
@AnalyzeClasses(packages = "id.perumdamts.kepegawaian.controllers")
class RbacGuardTest {

    private static final Pattern HAS_AUTHORITY =
            Pattern.compile("hasAuthority\\('([^']+)'\\)");
    // Permission-only: satu atau lebih hasAuthority(...) dengan 'or', atau login-only.
    // Menolak hasRole, permitAll, dan campuran permission dengan isAuthenticated().
    private static final Pattern ALLOWED_GUARD = Pattern.compile(
            "^(hasAuthority\\('[A-Z_]+:[A-Z_]+'\\)( or hasAuthority\\('[A-Z_]+:[A-Z_]+'\\))*|isAuthenticated\\(\\))$");

    @ArchTest
    static void noRoleGuardInPreAuthorize(JavaClasses classes) {
        List<String> expressions = guardExpressions(classes);
        assertTrue(!expressions.isEmpty(), "Tidak ada @PreAuthorize yang ditemukan di controllers");
        List<String> violations = new ArrayList<>();
        for (String expression : expressions) {
            if (expression.contains("hasRole") || expression.contains("ROLE_")) {
                violations.add(expression);
            }
        }
        assertTrue(violations.isEmpty(), "Guard masih memakai role: " + violations);
    }

    @ArchTest
    static void onlyPermissionOrLoginGuard(JavaClasses classes) {
        List<String> violations = new ArrayList<>();
        for (String expression : guardExpressions(classes)) {
            if (!ALLOWED_GUARD.matcher(expression).matches()) {
                violations.add(expression);
            }
        }
        assertTrue(violations.isEmpty(),
                "Guard harus hasAuthority('...') atau isAuthenticated(): " + violations);
    }

    @ArchTest
    static void guardPermissionNamesExistInEnum(JavaClasses classes) {
        Set<String> known = new LinkedHashSet<>();
        for (AppPermission permission : AppPermission.values()) {
            known.add(permission.getAuthority());
        }
        List<String> unknown = new ArrayList<>();
        for (String authority : usedAuthorities(classes)) {
            if (!known.contains(authority)) {
                unknown.add(authority);
            }
        }
        assertTrue(unknown.isEmpty(), "Nama Permission tidak ada di AppPermission: " + unknown);
    }

    @ArchTest
    static void everyEnumPermissionEnforcedInController(JavaClasses classes) {
        Set<String> used = usedAuthorities(classes);
        List<String> missing = new ArrayList<>();
        for (AppPermission permission : AppPermission.values()) {
            if (!used.contains(permission.getAuthority())) {
                missing.add(permission.getAuthority());
            }
        }
        assertTrue(missing.isEmpty(), "Permission belum dipakai di controller: " + missing);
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
}
