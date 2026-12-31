package ma.uca.code212;

/** États d'une soumission, décrits dans docs/decisions.md. */
public enum Status {
    VERIFYING,
    VERIFIED,
    TO_FIX,
    DEPLOYING,
    READY,
    DEPLOY_FAILED
}
