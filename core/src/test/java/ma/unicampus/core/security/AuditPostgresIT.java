package ma.unicampus.core.security;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class AuditPostgresIT {
    @Container static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16");

    @Test
    void applicationNePeutNiModifierNiEffacer() throws Exception {
        try (var cn = DriverManager.getConnection(db.getJdbcUrl(), db.getUsername(), db.getPassword());
             var sql = cn.createStatement()) {
            sql.execute("create role campus_core");
            sql.execute(Files.readString(Path.of("../db/audit.sql")));
            sql.execute("set role campus_core");
            sql.execute("insert into securite.audit(acteur,action,cible,resultat,ip) values ('admin','GET','1','OK','::1')");
            for (String ordre : new String[]{"update securite.audit set acteur='x'", "delete from securite.audit",
                    "truncate securite.audit", "drop table securite.audit"}) {
                assertEquals("42501", assertThrows(SQLException.class, () -> sql.execute(ordre)).getSQLState());
            }
            var lignes = sql.executeQuery("select acteur from securite.audit");
            assertTrue(lignes.next());
            assertEquals("admin", lignes.getString(1));
        }
    }
}
