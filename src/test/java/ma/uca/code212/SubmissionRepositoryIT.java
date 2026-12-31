package ma.uca.code212;

import java.sql.SQLException;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.*;

/** Teste les vraies migrations sur un PostgreSQL jetable, démarré par Testcontainers. */
@Testcontainers
class SubmissionRepositoryIT {
    private static final String COMMIT_V1 = "a".repeat(40);
    private static final String COMMIT_V2 = "b".repeat(40);
    private static final String DIGEST = "sha256:" + "1".repeat(64);

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static PGSimpleDataSource dataSource;
    private SubmissionRepository repository;

    @BeforeAll
    static void migrer() {
        dataSource = new PGSimpleDataSource();
        dataSource.setUrl(POSTGRES.getJdbcUrl());
        dataSource.setUser(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @BeforeEach
    void viderLaTable() throws SQLException {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute("TRUNCATE submission");
        }
        repository = new SubmissionRepository(dataSource);
    }

    @Test
    void conserveV1EtV2Separement() throws SQLException {
        var v1 = submit("V1", COMMIT_V1);
        submit("V2", COMMIT_V2);

        v1.applyBuildResult(new BuildResult(COMMIT_V1, 1, false));
        repository.update(v1);

        assertEquals(Status.TO_FIX, reload("V1").status());
        assertEquals(COMMIT_V1, reload("V1").commit());
        assertEquals(Status.VERIFYING, reload("V2").status());
        assertEquals(COMMIT_V2, reload("V2").commit());
        assertNull(reload("V2").buildResult());
    }

    @Test
    void relitLeShaLeStatutLeBuildLeDigestEtLeLabel() throws SQLException {
        var v2 = submit("V2", COMMIT_V2);
        v2.applyBuildResult(new BuildResult(COMMIT_V2, 2, true));
        v2.approve(DIGEST);
        v2.completeDeployment(DIGEST, true);
        v2.awardProductLabel();
        repository.update(v2);

        var reloaded = reload("V2");

        assertEquals(Status.READY, reloaded.status());
        assertEquals(new BuildResult(COMMIT_V2, 2, true), reloaded.buildResult());
        assertEquals(DIGEST, reloaded.approvedDigest());
        assertEquals(new ProductLabel(COMMIT_V2, DIGEST), reloaded.productLabel());
    }

    @Test
    void refuseDeuxFoisLaMemeRevision() throws SQLException {
        submit("V1", COMMIT_V1);

        var error = assertThrows(SQLException.class, () -> submit("V1", COMMIT_V2));

        assertEquals("23505", error.getSQLState());
        assertEquals(COMMIT_V1, reload("V1").commit());
    }

    @Test
    void refuseLeBuildDUnAutreShaSansModifierLaBase() throws SQLException {
        submit("V2", COMMIT_V2);
        var submission = reload("V2");

        assertThrows(IllegalArgumentException.class,
            () -> submission.applyBuildResult(new BuildResult(COMMIT_V1, 1, true)));
        repository.update(submission);

        assertEquals(Status.VERIFYING, reload("V2").status());
        assertNull(reload("V2").buildResult());
    }

    @Test
    void accepteLaRepetitionDuMemeResultat() throws SQLException {
        submit("V2", COMMIT_V2);
        for (int i = 0; i < 2; i++) {
            var submission = reload("V2");
            submission.applyBuildResult(new BuildResult(COMMIT_V2, 2, true));
            repository.update(submission);
        }

        assertEquals(Status.VERIFIED, reload("V2").status());
        assertEquals(new BuildResult(COMMIT_V2, 2, true), reload("V2").buildResult());
    }

    @Test
    void refuseDeModifierUneSoumissionAbsente() {
        var absent = new Submission("demo", "V9", COMMIT_V1);

        assertThrows(IllegalStateException.class, () -> repository.update(absent));
    }

    private Submission submit(String revision, String commit) throws SQLException {
        var submission = new Submission("demo", revision, commit);
        repository.insert(submission);
        return submission;
    }

    private Submission reload(String revision) throws SQLException {
        return repository.find("demo", revision).orElseThrow();
    }
}
