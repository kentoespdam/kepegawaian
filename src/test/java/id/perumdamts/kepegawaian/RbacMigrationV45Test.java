package id.perumdamts.kepegawaian;

import id.perumdamts.kepegawaian.enums.AppPermission;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RbacMigrationV45Test {

    @Test
    void catalogV45SamaDenganEnumAppPermission() throws Exception {
        String sql;
        try (InputStream in = Objects.requireNonNull(
                getClass().getClassLoader()
                        .getResourceAsStream("db/migration/V45__rbac_permission_only_cleanup.sql"))) {
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        int start = sql.indexOf("INSERT INTO tmp_permission_catalog (perm_name) VALUES");
        int end = sql.indexOf(';', start);
        String catalogBlock = sql.substring(start, end);

        Set<String> dbNames = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("\\('([A-Z_]+)'\\)").matcher(catalogBlock);
        while (matcher.find()) {
            dbNames.add(matcher.group(1));
        }

        Set<String> enumNames = new LinkedHashSet<>();
        for (AppPermission permission : AppPermission.values()) {
            enumNames.add(permission.name());
        }

        assertEquals(20, enumNames.size());
        assertEquals(enumNames, dbNames, "Katalog V45 harus sama dengan enum AppPermission");
    }
}
