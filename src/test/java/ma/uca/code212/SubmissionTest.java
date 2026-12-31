package ma.uca.code212;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SubmissionTest {
    private static final String COMMIT = "a".repeat(40);
    private static final String OTHER_COMMIT = "b".repeat(40);
    private static final String DIGEST = "sha256:" + "1".repeat(64);
    private static final String OTHER_DIGEST = "sha256:" + "2".repeat(64);

    @Test
    void v1EchoueAuBuildEtResteACorriger() {
        var v1 = submission("V1");
        assertEquals(Status.VERIFYING, v1.status());

        v1.applyBuildResult(new BuildResult(COMMIT, 1, false));

        assertEquals(Status.TO_FIX, v1.status());
        var laterSuccess = new BuildResult(COMMIT, 2, true);
        assertThrows(IllegalStateException.class, () -> v1.applyBuildResult(laterSuccess));
        assertEquals(Status.TO_FIX, v1.status());
    }

    @Test
    void v2EstLivreeEtRecoitLeLabel() {
        var v2 = submission("V2");
        v2.applyBuildResult(new BuildResult(COMMIT, 2, true));
        assertEquals(Status.VERIFIED, v2.status());
        v2.approve(DIGEST);
        assertEquals(Status.DEPLOYING, v2.status());
        v2.completeDeployment(DIGEST, true);
        assertEquals(Status.READY, v2.status());

        v2.awardProductLabel();

        assertEquals(new ProductLabel(COMMIT, DIGEST), v2.productLabel());
        assertEquals(Status.READY, v2.status());
    }

    @Test
    void v3EchoueAuDeploiementEtNeRecoitPasLeLabel() {
        var v3 = deploying("V3");

        v3.completeDeployment(DIGEST, false);

        assertEquals(Status.DEPLOY_FAILED, v3.status());
        assertThrows(IllegalStateException.class, v3::awardProductLabel);
        assertNull(v3.productLabel());
    }

    @Test
    void uneImageDifferenteEstUnEchecMemeSiElleRepond() {
        var submission = deploying("V3");

        submission.completeDeployment(OTHER_DIGEST, true);

        assertEquals(Status.DEPLOY_FAILED, submission.status());
    }

    @Test
    void refuseLeResultatDUnAutreCommit() {
        var submission = submission("V2");
        var result = new BuildResult(OTHER_COMMIT, 2, true);

        assertThrows(IllegalArgumentException.class, () -> submission.applyBuildResult(result));

        assertEquals(Status.VERIFYING, submission.status());
        assertNull(submission.buildResult());
    }

    @Test
    void leMemeResultatRecuDeuxFoisNeChangeRien() {
        var submission = deploying("V2");

        submission.applyBuildResult(new BuildResult(COMMIT, 2, true));

        assertEquals(Status.DEPLOYING, submission.status());
    }

    @Test
    void refuseDApprouverAvantLaVerification() {
        var submission = submission("V2");

        assertThrows(IllegalStateException.class, () -> submission.approve(DIGEST));

        assertNull(submission.approvedDigest());
    }

    @Test
    void refuseUnShaOuUnDigestMalForme() {
        assertThrows(IllegalArgumentException.class, () -> new Submission("demo", "V1", "abc123"));

        var submission = submission("V2");
        submission.applyBuildResult(new BuildResult(COMMIT, 2, true));
        assertThrows(IllegalArgumentException.class, () -> submission.approve("latest"));
        assertEquals(Status.VERIFIED, submission.status());
    }

    private static Submission submission(String revision) {
        return new Submission("demo", revision, COMMIT);
    }

    private static Submission deploying(String revision) {
        var submission = submission(revision);
        submission.applyBuildResult(new BuildResult(COMMIT, 2, true));
        submission.approve(DIGEST);
        return submission;
    }
}
