package ma.uca.code212;

/** Label attribué à une version précise : ce commit et cette image. */
public record ProductLabel(String commit, String digest) {}
