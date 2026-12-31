package ma.uca.code212;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class LogbookIT {
    private static final String COMMIT = "a".repeat(40);
    private static final String DIGEST = "sha256:" + "1".repeat(64);
    private static final String OTHER_DIGEST = "sha256:" + "2".repeat(64);
    private static final String NOW = "2026-12-31T10:13:00Z";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");
    private static final PGSimpleDataSource DATA_SOURCE = new PGSimpleDataSource();

    @TempDir
    Path directory;
    private Path csv;
    private ByteArrayOutputStream output;
    private Logbook logbook;

    @BeforeAll
    static void migrer() {
        DATA_SOURCE.setUrl(POSTGRES.getJdbcUrl());
        DATA_SOURCE.setUser(POSTGRES.getUsername());
        DATA_SOURCE.setPassword(POSTGRES.getPassword());
        Flyway.configure().dataSource(DATA_SOURCE).load().migrate();
    }

    @BeforeEach
    void journalVide() throws Exception {
        try (var connection = DATA_SOURCE.getConnection(); var statement = connection.createStatement()) {
            statement.execute("TRUNCATE submission");
        }
        csv = directory.resolve("suivi/evenements.csv");
        output = new ByteArrayOutputStream();
        logbook = new Logbook(new SubmissionRepository(DATA_SOURCE), csv,
            Clock.fixed(Instant.parse(NOW), ZoneOffset.UTC),
            new PrintStream(output, true, StandardCharsets.UTF_8));
    }

    @Test
    void derouleV1V2EtV3() throws Exception {
        logbook.run("submit", "demo", "V1", COMMIT, "2026-12-31T10:00:00+01:00");
        logbook.run("build", "demo", "V1", COMMIT, "1", "failed", "2026-12-31T09:05:00Z");
        verified("V2");
        logbook.run("approve", "demo", "V2", DIGEST);
        logbook.run("deployed", "demo", "V2", DIGEST, "ok");
        logbook.run("label", "demo", "V2");
        verified("V3");
        logbook.run("approve", "demo", "V3", DIGEST);
        logbook.run("deployed", "demo", "V3", OTHER_DIGEST, "ok");

        assertEquals(List.of(
            "project,revision,commit,build,digest,event,timestamp",
            "demo,V1," + COMMIT + ",,,COMMIT,2026-12-31T09:00:00Z",
            "demo,V1," + COMMIT + ",1,,BUILD_FAILED,2026-12-31T09:05:00Z",
            "demo,V2," + COMMIT + ",,,COMMIT," + NOW,
            "demo,V2," + COMMIT + ",2,,BUILD_PASSED," + NOW,
            "demo,V2," + COMMIT + ",2," + DIGEST + ",DEPLOYED," + NOW,
            "demo,V3," + COMMIT + ",,,COMMIT," + NOW,
            "demo,V3," + COMMIT + ",2,,BUILD_PASSED," + NOW,
            "demo,V3," + COMMIT + ",2," + DIGEST + ",DEPLOY_FAILED," + NOW), Files.readAllLines(csv));

        output.reset();
        logbook.run("show");
        var lines = output.toString(StandardCharsets.UTF_8).lines().toList();
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).contains("V1  TO_FIX") && lines.get(0).endsWith("label non"));
        assertTrue(lines.get(1).contains("V2  READY") && lines.get(1).endsWith("label oui"));
        assertTrue(lines.get(2).contains("V3  DEPLOY_FAILED") && lines.get(2).endsWith("label non"));
    }

    @Test
    void unRefusNAjouteAucunEvenement() throws Exception {
        verified("V2");
        var before = Files.readAllLines(csv);

        assertThrows(IllegalArgumentException.class,
            () -> logbook.run("build", "demo", "V2", "b".repeat(40), "3", "passed"));
        assertThrows(IllegalStateException.class, () -> logbook.run("label", "demo", "V2"));
        assertThrows(IllegalStateException.class, () -> logbook.run("deployed", "demo", "V2", DIGEST, "ok"));

        assertEquals(before, Files.readAllLines(csv));
    }

    @Test
    void leMemeResultatNEstEnregistreQuUneFois() throws Exception {
        verified("V2");

        logbook.run("build", "demo", "V2", COMMIT, "2", "passed");

        assertEquals(1, Files.readAllLines(csv).stream().filter(l -> l.contains("BUILD_PASSED")).count());
    }

    @Test
    void refuseLesCommandesMalFormees() {
        for (var command : List.of(
            new String[] {}, new String[] {"inconnue"}, new String[] {"submit", "demo"},
            new String[] {"submit", "de,mo", "V1", COMMIT}, new String[] {"label", "demo", "V9"})) {
            assertThrows(IllegalArgumentException.class, () -> logbook.run(command));
        }
        assertFalse(Files.exists(csv));
    }

    private void verified(String revision) throws Exception {
        logbook.run("submit", "demo", revision, COMMIT);
        logbook.run("build", "demo", revision, COMMIT, "2", "passed");
    }
}
