ALTER TABLE paatostieto ADD COLUMN IF NOT EXISTS peruste_tutkinnon_sijoittuminen BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE paatostieto ADD COLUMN IF NOT EXISTS peruste_opintojen_laajuus_ja_vaativuus BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN paatostieto.peruste_tutkinnon_sijoittuminen IS 'Tasopäätöksen peruste: tutkinnon sijoittuminen suoritusmaan korkeakoulututkintojen järjestelmään';
COMMENT ON COLUMN paatostieto.peruste_opintojen_laajuus_ja_vaativuus IS 'Tasopäätöksen peruste: tutkintoon johtaneiden korkeakouluopintojen laajuus ja vaativuus';
