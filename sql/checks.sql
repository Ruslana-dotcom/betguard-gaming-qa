-- Open sessions of self-excluded players. Expected: no rows.
SELECT s.id, s.player_id, s.started_at
FROM game_session s
JOIN player p ON p.id = s.player_id
WHERE p.self_excluded
  AND s.ended_at IS NULL;

-- Players with more than one open session.
SELECT player_id, COUNT(*) AS open_sessions
FROM game_session
WHERE ended_at IS NULL
GROUP BY player_id
HAVING COUNT(*) > 1;
