CREATE TABLE player (
    id             TEXT PRIMARY KEY,
    self_excluded  BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE game_session (
    id          SERIAL PRIMARY KEY,
    player_id   TEXT NOT NULL REFERENCES player (id),
    started_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at    TIMESTAMPTZ
);

INSERT INTO player VALUES ('usr-demo-001', FALSE), ('usr-demo-004', TRUE);
INSERT INTO game_session (player_id) VALUES ('usr-demo-001');
