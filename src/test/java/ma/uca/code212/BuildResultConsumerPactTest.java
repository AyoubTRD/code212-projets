package ma.uca.code212;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "build-result-provider")
class BuildResultConsumerPactTest {
    private static final String COMMIT = "0123456789abcdef0123456789abcdef01234567";
    private static final int BUILD_NUMBER = 14;

    @Pact(consumer = "code212-projets")
    public V4Pact buildResult(PactBuilder builder) {
        return builder.usingLegacyDsl()
            .given("a build result exists")
            .uponReceiving("a request for a build result")
            .path("/build-result")
            .method("GET")
            .willRespondWith()
            .status(200)
            .headers(java.util.Map.of("Content-Type", "application/json"))
            .body(new PactDslJsonBody()
                .stringType("commit", COMMIT)
                .integerType("buildNumber", BUILD_NUMBER)
                .booleanType("passed", true))
            .toPact(V4Pact.class);
    }

    @Test
    void consumerReadsTheContractedBuildResult(MockServer mockServer) throws Exception {
        var result = new BuildResultConsumer(URI.create(mockServer.getUrl()))
            .getBuildResultForSubmission(COMMIT);

        assertEquals(COMMIT, result.commit());
        assertEquals(BUILD_NUMBER, result.buildNumber());
        assertTrue(result.passed());
    }

    @Test
    void consumerRejectsAResultForADifferentSubmissionSha(MockServer mockServer) throws Exception {
        var consumer = new BuildResultConsumer(URI.create(mockServer.getUrl()));

        var mismatch = assertThrows(IllegalStateException.class, () ->
            consumer.getBuildResultForSubmission("ffffffffffffffffffffffffffffffffffffffff"));

        assertTrue(mismatch.getMessage().contains("commit"));
    }
}
