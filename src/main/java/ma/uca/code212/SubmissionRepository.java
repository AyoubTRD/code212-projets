package ma.uca.code212;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

/** Enregistre et relit les soumissions dans PostgreSQL. */
public final class SubmissionRepository {
    private final DataSource dataSource;

    public SubmissionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Échoue si le projet a déjà une soumission avec cette révision. */
    public void insert(Submission submission) throws SQLException {
        write("""
            INSERT INTO submission
                (status, build_number, build_passed, digest, labelled, project, revision, commit_sha)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """, submission);
    }

    /** Le commit fait partie de la condition : il ne change jamais après la soumission. */
    public void update(Submission submission) throws SQLException {
        write("""
            UPDATE submission
            SET status = ?, build_number = ?, build_passed = ?, digest = ?, labelled = ?
            WHERE project = ? AND revision = ? AND commit_sha = ?
            """, submission);
    }

    public Optional<Submission> find(String project, String revision) throws SQLException {
        try (var connection = dataSource.getConnection();
             var query = connection.prepareStatement(
                 "SELECT * FROM submission WHERE project = ? AND revision = ?")) {
            query.setString(1, project);
            query.setString(2, revision);
            try (var row = query.executeQuery()) {
                return row.next() ? Optional.of(read(row)) : Optional.empty();
            }
        }
    }

    public List<Submission> findAll() throws SQLException {
        try (var connection = dataSource.getConnection();
             var query = connection.prepareStatement(
                 "SELECT * FROM submission ORDER BY project, revision");
             var rows = query.executeQuery()) {
            var submissions = new ArrayList<Submission>();
            while (rows.next()) {
                submissions.add(read(rows));
            }
            return submissions;
        }
    }

    private void write(String sql, Submission submission) throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql)) {
            bind(statement, submission);
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("Soumission introuvable : "
                    + submission.project() + " " + submission.revision());
            }
        }
    }

    private static void bind(PreparedStatement statement, Submission submission) throws SQLException {
        var result = submission.buildResult();
        statement.setString(1, submission.status().name());
        statement.setObject(2, result == null ? null : result.buildNumber(), Types.INTEGER);
        statement.setObject(3, result == null ? null : result.passed(), Types.BOOLEAN);
        statement.setString(4, submission.approvedDigest());
        statement.setBoolean(5, submission.productLabel() != null);
        statement.setString(6, submission.project());
        statement.setString(7, submission.revision());
        statement.setString(8, submission.commit());
    }

    private static Submission read(ResultSet row) throws SQLException {
        var commit = row.getString("commit_sha");
        var buildNumber = row.getObject("build_number", Integer.class);
        var result = buildNumber == null
            ? null : new BuildResult(commit, buildNumber, row.getBoolean("build_passed"));
        return Submission.restore(row.getString("project"), row.getString("revision"), commit,
            Status.valueOf(row.getString("status")), result,
            row.getString("digest"), row.getBoolean("labelled"));
    }
}
