package ma.uca.code212;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Objects;

/** Test-side consumer adapter for the simulated build-result provider. */
final class BuildResultConsumer {
    private static final Gson JSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private final URI provider;

    BuildResultConsumer(URI provider) {
        this.provider = provider;
    }

    BuildResult getBuildResultForSubmission(String submittedCommit)
        throws IOException, InterruptedException {
        var result = getBuildResult();
        if (!Objects.equals(submittedCommit, result.commit())) {
            throw new IllegalStateException("Build result commit does not match submission commit");
        }
        return result;
    }

    private BuildResult getBuildResult() throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(provider.resolve("/build-result")).GET().build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Build result provider returned HTTP " + response.statusCode());
        }
        return JSON.fromJson(response.body(), BuildResult.class);
    }

    record BuildResult(String commit, int buildNumber, boolean passed) {}
}
