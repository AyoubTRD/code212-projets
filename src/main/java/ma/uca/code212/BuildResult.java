package ma.uca.code212;

/** Résultat publié par Jenkins pour un commit précis. */
public record BuildResult(String commit, int buildNumber, boolean passed) {}
