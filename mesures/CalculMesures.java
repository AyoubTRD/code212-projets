import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calcule le délai commit-recette et la fréquence de livraison.
 * Usage : java CalculMesures.java <fichier.csv> <debut> <fin>
 * La période inclut le début et exclut la fin.
 */
public class CalculMesures {
    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.out.println("Usage : java CalculMesures.java <fichier.csv> <debut> <fin>");
            System.exit(1);
        }
        List<String> lignes = Files.readAllLines(Path.of(args[0]));
        Instant debut = Instant.parse(args[1]);
        Instant fin = Instant.parse(args[2]);

        // Pour chaque version : l'heure du commit et celle de la première livraison
        Map<String, Instant> commits = new LinkedHashMap<>();
        Map<String, Instant> livraisons = new LinkedHashMap<>();

        // On commence à 1 pour sauter la ligne des titres
        for (int i = 1; i < lignes.size(); i++) {
            if (lignes.get(i).isBlank()) continue;

            // Colonnes : project,revision,commit,build,digest,event,timestamp
            String[] c = lignes.get(i).split(",", -1);
            String version = c[0] + " " + c[1];
            String evenement = c[5];
            Instant heure = Instant.parse(c[6]);

            if (evenement.equals("COMMIT")) {
                commits.merge(version, heure, CalculMesures::plusAncien);
            } else if (evenement.equals("DEPLOYED")) {
                livraisons.merge(version, heure, CalculMesures::plusAncien);
            }
        }

        System.out.println("Délai commit-recette :");
        int nombre = 0;
        for (var entree : commits.entrySet()) {
            String version = entree.getKey();
            Instant livraison = livraisons.get(version);
            if (livraison == null) {
                System.out.println("  " + version + " : non livrée (non comptée)");
                continue;
            }
            long secondes = Duration.between(entree.getValue(), livraison).toSeconds();
            System.out.println("  " + version + " : " + secondes / 60 + " min " + secondes % 60 + " s");
            if (!livraison.isBefore(debut) && livraison.isBefore(fin)) {
                nombre++;
            }
        }

        double jours = Duration.between(debut, fin).toSeconds() / 86400.0;
        System.out.println("Versions livrées sur la période : " + nombre);
        System.out.printf("Fréquence : %.2f livraison(s) par jour%n", nombre / jours);
    }

    private static Instant plusAncien(Instant a, Instant b) {
        return a.isBefore(b) ? a : b;
    }
}
