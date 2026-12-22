ALTER TABLE fal_kaydi
    ADD COLUMN baslik VARCHAR(80) NULL,
    ADD COLUMN not_metni VARCHAR(500) NULL,
    ADD COLUMN favori BIT(1) NOT NULL DEFAULT b'0',
    DROP FOREIGN KEY fk_fal_kullanici,
    ADD CONSTRAINT fk_fal_kullanici_sil FOREIGN KEY (kullanici_id)
        REFERENCES kullanici(id) ON DELETE CASCADE;

ALTER TABLE fal_fotografi
    DROP FOREIGN KEY fk_fotograf_fal,
    ADD CONSTRAINT fk_fotograf_fal_sil FOREIGN KEY (fal_id)
        REFERENCES fal_kaydi(id) ON DELETE CASCADE;
