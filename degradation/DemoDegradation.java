import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

/**
 * Démonstration locale : la version lente est refusée et arrêtée,
 * la version stable reste accessible.
 * Usage (à la racine du projet) : java degradation/DemoDegradation.java
 */
public class DemoDegradation {
    private static final HttpClient CLIENT =
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    public static void main(String[] args) throws Exception {
        Process stable = null;
        Process candidate = null;
        boolean reussie = false;
        try {
            System.out.println("1. Version stable sur le port 8098");
            stable = lancer(8098, 0);
            attendre(stable, 8098);

            System.out.println("2. Version candidate (retard 1000 ms) sur le port 8099");
            candidate = lancer(8099, 1000);
            attendre(candidate, 8099);

            System.out.println("3. Mesure de la candidate (environ 2 minutes)");
            int code = new ProcessBuilder("java", "degradation/VerifierLatence.java",
                    "http://127.0.0.1:8099/health").inheritIO().start().waitFor();

            if (code == 1) {
                System.out.println("4. Candidate refusee : arret");
                candidate.destroy();
                candidate.waitFor();
                boolean stableOk = repond(8098);
                boolean candidateOk = repond(8099);
                System.out.println("5. Stable (8098) accessible : " + (stableOk ? "OUI" : "NON"));
                System.out.println("   Candidate (8099) accessible : " + (candidateOk ? "OUI" : "NON"));
                reussie = stableOk && !candidateOk;
            } else {
                System.out.println("Resultat inattendu, code " + code);
            }
        } finally {
            if (candidate != null) candidate.destroy();
            if (stable != null) stable.destroy();
        }
        System.out.println("Demonstration " + (reussie ? "REUSSIE" : "ECHOUEE"));
        System.exit(reussie ? 0 : 1);
    }

    private static Process lancer(int port, int retard) throws Exception {
        var commande = new ProcessBuilder("java",
            "src/main/java/ma/uca/code212/Application.java", String.valueOf(port));
        commande.environment().put("CODE212_DELAY_MS", String.valueOf(retard));
        commande.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        commande.redirectError(ProcessBuilder.Redirect.INHERIT);
        return commande.start();
    }

    private static void attendre(Process processus, int port) throws Exception {
        for (int i = 0; i < 60; i++) {
            // Un processus arrete signifie souvent que le port est deja occupe
            if (!processus.isAlive()) break;
            if (repond(port)) return;
            Thread.sleep(500);
        }
        throw new IllegalStateException("Le port " + port + " ne demarre pas (deja occupe ?)");
    }

    private static boolean repond(int port) throws InterruptedException {
        var requete = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/health"))
            .timeout(Duration.ofSeconds(3)).build();
        try {
            return CLIENT.send(requete, BodyHandlers.discarding()).statusCode() == 200;
        } catch (java.io.IOException e) {
            return false;
        }
    }
}
