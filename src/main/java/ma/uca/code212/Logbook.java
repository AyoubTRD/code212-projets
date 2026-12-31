package ma.uca.code212;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.flywaydb.core.Flyway;
import org.postgresql.ds.PGSimpleDataSource;

/**
 * Journal des soumissions en ligne de commande : l'état courant va en base,
 * et chaque événement de livraison s'ajoute au CSV décrit dans docs/decisions.md.
 */
public final class Logbook {
    static final String USAGE = """
        Commandes :
          submit   <projet> <révision> <commit> [heure du commit]
          build    <projet> <révision> <commit> <numéro> passed|failed [heure de fin]
          approve  <projet> <révision> <digest>
          deployed <projet> <révision> <digest lancé> ok|ko
          label    <projet> <révision>
          show
        Les heures sont en ISO 8601. Sans heure, le journal prend l'heure courante.""";
    private static final String CSV_HEADER = "project,revision,commit,build,digest,event,timestamp\n";
    private static final Logger FLYWAY_LOG = Logger.getLogger("org.flywaydb");

    private final SubmissionRepository repository;
    private final Path csv;
    private final Clock clock;
    private final PrintStream out;

    Logbook(SubmissionRepository repository, Path csv, Clock clock, PrintStream out) {
        this.repository = repository;
        this.csv = csv;
        this.clock = clock;
        this.out = out;
    }

    public static void main(String[] args) throws IOException {
        FLYWAY_LOG.setLevel(Level.WARNING);
        var dataSource = new PGSimpleDataSource();
        dataSource.setUrl(setting("LOGBOOK_DB_URL", "jdbc:postgresql://127.0.0.1:5433/code212?user=code212"));
        try {
            Flyway.configure().dataSource(dataSource).load().migrate();
            new Logbook(new SubmissionRepository(dataSource),
                Path.of(setting("LOGBOOK_CSV", "target/suivi/evenements.csv")),
                Clock.systemUTC(), System.out).run(args);
        } catch (IllegalArgumentException | IllegalStateException | DateTimeException | SQLException refusal) {
            System.err.println("REFUSÉ : " + refusal.getMessage());
            System.exit(1);
        }
    }

    void run(String... args) throws SQLException, IOException {
        var command = args.length == 0 ? "" : args[0];
        switch (command) {
            case "submit" -> submit(expect(args, 4, 5));
            case "build" -> build(expect(args, 6, 7));
            case "approve" -> approve(expect(args, 4, 4));
            case "deployed" -> deployed(expect(args, 5, 5));
            case "label" -> label(expect(args, 3, 3));
            case "show" -> show();
            default -> throw new IllegalArgumentException("commande inconnue\n" + USAGE);
        }
    }

    private void submit(String[] args) throws SQLException, IOException {
        requireSimpleName(args[1]);
        requireSimpleName(args[2]);
        var time = time(args, 4);
        var submission = new Submission(args[1], args[2], args[3]);
        repository.insert(submission);
        record(submission, "COMMIT", time);
        print(submission);
    }

    private void build(String[] args) throws SQLException, IOException {
        var submission = load(args);
        var before = submission.status();
        var result = new BuildResult(args[3], Integer.parseInt(args[4]), choice(args[5], "passed", "failed"));
        var time = time(args, 6);
        submission.applyBuildResult(result);
        // Le même résultat reçu deux fois ne change rien : pas de deuxième événement non plus.
        if (submission.status() != before) {
            repository.update(submission);
            record(submission, result.passed() ? "BUILD_PASSED" : "BUILD_FAILED", time);
        }
        print(submission);
    }

    private void approve(String[] args) throws SQLException {
        var submission = load(args);
        submission.approve(args[3]);
        repository.update(submission);
        print(submission);
    }

    private void deployed(String[] args) throws SQLException, IOException {
        var submission = load(args);
        submission.completeDeployment(args[3], choice(args[4], "ok", "ko"));
        repository.update(submission);
        record(submission, submission.status() == Status.READY ? "DEPLOYED" : "DEPLOY_FAILED", now());
        print(submission);
    }

    private void label(String[] args) throws SQLException {
        var submission = load(args);
        submission.awardProductLabel();
        repository.update(submission);
        print(submission);
    }

    private void show() throws SQLException {
        for (var submission : repository.findAll()) {
            print(submission);
        }
    }

    private Submission load(String[] args) throws SQLException {
        return repository.find(args[1], args[2]).orElseThrow(() ->
            new IllegalArgumentException("soumission inconnue : " + args[1] + " " + args[2]));
    }

    private void record(Submission submission, String event, String time) throws IOException {
        if (csv.getParent() != null) {
            Files.createDirectories(csv.getParent());
        }
        var result = submission.buildResult();
        var line = String.join(",", submission.project(), submission.revision(), submission.commit(),
            result == null ? "" : String.valueOf(result.buildNumber()),
            submission.approvedDigest() == null ? "" : submission.approvedDigest(), event, time) + "\n";
        Files.writeString(csv, Files.exists(csv) ? line : CSV_HEADER + line,
            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private void print(Submission submission) {
        var result = submission.buildResult();
        var digest = submission.approvedDigest();
        out.printf("%s %s  %-13s  commit %s  build %s  image %s  label %s%n",
            submission.project(), submission.revision(), submission.status(),
            submission.commit().substring(0, 7),
            result == null ? "-" : "#" + result.buildNumber(),
            digest == null ? "-" : digest.substring(0, 19),
            submission.productLabel() == null ? "non" : "oui");
    }

    private String time(String[] args, int index) {
        return args.length > index
            ? OffsetDateTime.parse(args[index]).toInstant().truncatedTo(ChronoUnit.SECONDS).toString()
            : now();
    }

    private String now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static String[] expect(String[] args, int min, int max) {
        if (args.length < min || args.length > max) {
            throw new IllegalArgumentException("nombre d'arguments incorrect\n" + USAGE);
        }
        return args;
    }

    private static boolean choice(String value, String yes, String no) {
        if (!value.equals(yes) && !value.equals(no)) {
            throw new IllegalArgumentException("attendu " + yes + " ou " + no + " : " + value);
        }
        return value.equals(yes);
    }

    /** Une virgule ou un retour à la ligne casserait le CSV. */
    private static void requireSimpleName(String value) {
        if (!value.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("nom invalide : " + value);
        }
    }

    private static String setting(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
