CREATE TABLE IF NOT EXISTS lopullinen_paatos_suoritetut_toimenpiteet (
    id uuid PRIMARY KEY DEFAULT uuid_generate_v4(),
    hakemus_id uuid NOT NULL UNIQUE,
    sopeutumisaika jsonb DEFAULT '{}'::jsonb,
    kelpoisuuskoe jsonb DEFAULT '{}'::jsonb,
    taydentavat_opinnot jsonb DEFAULT '{}'::jsonb,
    luotu           TIMESTAMPTZ     DEFAULT now(),
    luoja           VARCHAR(255)    NOT NULL,
    muokattu        TIMESTAMPTZ,
    muokkaaja       VARCHAR(255),
    CONSTRAINT fk_lopullinen_paatos_suoritetut_toimenpiteet_hakemus FOREIGN KEY (hakemus_id) REFERENCES hakemus (id)
);

CREATE OR REPLACE TRIGGER trg_lopullinen_paatos_suoritetut_toimenpiteet_update_muokattu_timestamp
BEFORE UPDATE ON lopullinen_paatos_suoritetut_toimenpiteet
    FOR EACH ROW
    EXECUTE FUNCTION update_muokattu_timestamp();

COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.id IS 'Suoritettujen toimenpiteiden id';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.hakemus_id IS 'Hakemuksen id johon suoritetut toimenpiteet liittyvät';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.sopeutumisaika IS 'Suoritetun sopeutumisajan tiedot';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.kelpoisuuskoe IS 'Suoritetun kelpoisuuskokeen tiedot';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.taydentavat_opinnot IS 'Suoritettujen täydentävien opintojen tiedot';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.luotu IS 'Suoritettujen toimenpiteiden luonti aika';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.luoja IS 'Suoritettujen toimenpiteiden luoja';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.muokattu IS 'Suoritettujen toimenpiteiden viimeisin muokkausaika';
COMMENT ON COLUMN lopullinen_paatos_suoritetut_toimenpiteet.muokkaaja IS 'Suoritettujen toimenpiteiden viimeisin muokkaaja';
