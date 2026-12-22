ALTER TABLE fal_fotografi ADD COLUMN sira INT NULL;

UPDATE fal_fotografi AS fotograf
JOIN (
    SELECT f.id, ROW_NUMBER() OVER (PARTITION BY f.fal_id ORDER BY a.sira, f.id) AS yeni_sira
    FROM fal_fotografi AS f
    JOIN fal_acisi AS a ON a.kod = f.aci_kodu
) AS sirali ON sirali.id = fotograf.id
SET fotograf.sira = sirali.yeni_sira;

ALTER TABLE fal_fotografi
    DROP FOREIGN KEY fk_fotograf_aci,
    DROP INDEX uk_fotograf_fal_aci,
    DROP COLUMN aci_kodu,
    MODIFY COLUMN sira INT NOT NULL,
    ADD CONSTRAINT uk_fotograf_fal_sira UNIQUE (fal_id, sira),
    ADD CONSTRAINT ck_fotograf_sira CHECK (sira BETWEEN 1 AND 5);

DROP TABLE fal_acisi;
