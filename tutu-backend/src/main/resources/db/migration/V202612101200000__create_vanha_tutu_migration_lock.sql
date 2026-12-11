-- Estää päällekkäiset vanha tutu -migraatioajot instanssien välillä.
-- Taulussa on enintään yksi rivi (id = 1). Lukko on voimassa niin kauan kuin ajava instanssi päivittää heartbeat_at-saraketta;
-- vanhentunut heartbeat tarkoittaa että ajo on kaatunut ja lukon voi ottaa uudelleen.
CREATE TABLE IF NOT EXISTS vanha_tutu_migration_lock (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    locked_by TEXT NOT NULL,
    heartbeat_at TIMESTAMPTZ NOT NULL
);
