ALTER TABLE asiakirja
    ADD COLUMN IF NOT EXISTS valmistuminen_vahvistettu_tietokannasta BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE asiakirja
    ADD COLUMN IF NOT EXISTS valmistuminen_vahvistettu_tietokannasta_lisatieto TEXT DEFAULT NULL;
COMMENT ON COLUMN asiakirja.valmistuminen_vahvistettu_tietokannasta IS 'Valmistuminen vahvistettu tietokannasta';
COMMENT ON COLUMN asiakirja.valmistuminen_vahvistettu_tietokannasta_lisatieto IS 'Lisätietoja liittyen valmistumisen vahvistukseen tietokannasta';

ALTER TABLE asiakirja DROP COLUMN IF EXISTS imi_pyynto;
ALTER TABLE asiakirja DROP COLUMN IF EXISTS imi_pyynto_numero;
ALTER TABLE asiakirja DROP COLUMN IF EXISTS imi_pyynto_lahetetty;
ALTER TABLE asiakirja DROP COLUMN IF EXISTS imi_pyynto_vastattu;