import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Arrays;

/**
 * Accepte ou refuse une version selon son temps de réponse.
 * Usage : java VerifierLatence.java <url>
 * Code de sortie : 0 = acceptée, 1 = refusée.
 */
public class VerifierLatence {
    // La règle, fixée AVANT de mesurer
    private static final int REQUETES = 100;
    private static final long SEUIL_MS = 500;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.out.println("Usage : java VerifierLatence.java <url>");
            System.exit(2);
        }
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var requete = HttpRequest.newBuilder(URI.create(args[0])).timeout(Duration.ofSeconds(3)).build();

        long[] temps = new long[REQUETES];
        int erreurs = 0;
        for (int i = 0; i < REQUETES; i++) {
            long depart = System.nanoTime();
            try {
                if (client.send(requete, BodyHandlers.discarding()).statusCode() != 200) erreurs++;
            } catch (java.io.IOException e) {
                erreurs++;
            }
            temps[i] = (System.nanoTime() - depart) / 1_000_000;
        }

        // p95 : 95 % des réponses sont au moins aussi rapides que cette valeur
        Arrays.sort(temps);
        long p95 = temps[(int) Math.ceil(REQUETES * 0.95) - 1];
        boolean acceptee = erreurs == 0 && p95 <= SEUIL_MS;

        System.out.println("URL : " + args[0]);
        System.out.println("Requetes : " + REQUETES + ", erreurs : " + erreurs);
        System.out.println("p95 : " + p95 + " ms (seuil : " + SEUIL_MS + " ms)");
        System.out.println("Decision : " + (acceptee ? "ACCEPTEE" : "REFUSEE"));
        System.exit(acceptee ? 0 : 1);
    }
}
