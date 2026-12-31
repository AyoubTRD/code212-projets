package ma.uca.code212;

import java.util.Objects;

/** Une révision soumise par une équipe. Seules les transitions de docs/decisions.md sont possibles. */
public final class Submission {
    private final String project;
    private final String revision;
    private final String commit;
    private Status status = Status.VERIFYING;
    private BuildResult buildResult;
    private String approvedDigest;
    private ProductLabel productLabel;

    public Submission(String project, String revision, String commit) {
        this.project = Objects.requireNonNull(project, "project");
        this.revision = Objects.requireNonNull(revision, "revision");
        if (!commit.matches("[0-9a-f]{40}")) {
            throw new IllegalArgumentException("SHA de commit invalide : " + commit);
        }
        this.commit = commit;
    }

    /** Reconstruit une soumission lue en base, sans rejouer ses transitions. */
    static Submission restore(String project, String revision, String commit, Status status,
                              BuildResult buildResult, String approvedDigest, boolean labelled) {
        var submission = new Submission(project, revision, commit);
        submission.status = status;
        submission.buildResult = buildResult;
        submission.approvedDigest = approvedDigest;
        submission.productLabel = labelled ? new ProductLabel(commit, approvedDigest) : null;
        return submission;
    }

    /** VERIFYING vers VERIFIED ou TO_FIX. Recevoir deux fois le même résultat ne change rien. */
    public void applyBuildResult(BuildResult result) {
        if (!commit.equals(result.commit())) {
            throw new IllegalArgumentException(
                "Résultat refusé : commit " + result.commit() + ", attendu " + commit);
        }
        if (result.equals(buildResult)) {
            return;
        }
        requireStatus(Status.VERIFYING);
        buildResult = result;
        status = result.passed() ? Status.VERIFIED : Status.TO_FIX;
    }

    /** VERIFIED vers DEPLOYING : l'encadrant autorise une image précise. */
    public void approve(String digest) {
        requireStatus(Status.VERIFIED);
        if (!digest.matches("sha256:[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Digest invalide : " + digest);
        }
        approvedDigest = digest;
        status = Status.DEPLOYING;
    }

    /** DEPLOYING vers READY si l'image approuvée tourne et répond, sinon DEPLOY_FAILED. */
    public void completeDeployment(String deployedDigest, boolean healthy) {
        requireStatus(Status.DEPLOYING);
        status = healthy && approvedDigest.equals(deployedDigest)
            ? Status.READY : Status.DEPLOY_FAILED;
    }

    /** Le label n'est pas un état : il s'ajoute à une soumission READY. */
    public void awardProductLabel() {
        requireStatus(Status.READY);
        productLabel = new ProductLabel(commit, approvedDigest);
    }

    private void requireStatus(Status expected) {
        if (status != expected) {
            throw new IllegalStateException(
                "Opération refusée : état " + status + ", attendu " + expected);
        }
    }

    public String project() { return project; }

    public String revision() { return revision; }

    public String commit() { return commit; }

    public Status status() { return status; }

    /** null tant qu'aucun résultat n'est reçu. */
    public BuildResult buildResult() { return buildResult; }

    /** null tant qu'aucune image n'est approuvée. */
    public String approvedDigest() { return approvedDigest; }

    /** null tant que le label n'est pas attribué. */
    public ProductLabel productLabel() { return productLabel; }
}
