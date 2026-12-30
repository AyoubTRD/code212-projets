package ma.uca.code212;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

@Provider("build-result-provider")
@PactFolder("target/pacts")
class BuildResultProviderPactIT {
    private static BuildResultTestProvider provider;

    @BeforeAll
    static void startProvider() throws Exception {
        provider = new BuildResultTestProvider();
    }

    @AfterAll
    static void stopProvider() {
        provider.close();
    }

    @State("a build result exists")
    void buildResultExists() {
        // The test provider serves a fixed successful build result.
    }

    @BeforeEach
    void configureTarget(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("127.0.0.1", provider.port()));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyPact(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
