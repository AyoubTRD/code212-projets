CREATE TABLE submission (
    project      text    NOT NULL,
    revision     text    NOT NULL,
    commit_sha   text    NOT NULL CHECK (commit_sha ~ '^[0-9a-f]{40}$'),
    status       text    NOT NULL CHECK (status IN
        ('VERIFYING', 'VERIFIED', 'TO_FIX', 'DEPLOYING', 'READY', 'DEPLOY_FAILED')),
    build_number integer,
    build_passed boolean,
    digest       text    CHECK (digest ~ '^sha256:[0-9a-f]{64}$'),
    labelled     boolean NOT NULL DEFAULT false,
    PRIMARY KEY (project, revision),
    -- Le Product Label est réservé aux versions qui ont réussi leur recette.
    CHECK (NOT labelled OR status = 'READY')
);
