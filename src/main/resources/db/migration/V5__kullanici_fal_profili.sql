ALTER TABLE kullanici
    ADD COLUMN dogum_tarihi DATE NULL,
    ADD COLUMN dogum_saati TIME NULL,
    ADD COLUMN fal_konusu VARCHAR(40) NULL,
    ADD COLUMN fal_profili_notu VARCHAR(500) NULL,
    ADD COLUMN fal_profili_tamamlandi BIT(1) NOT NULL DEFAULT b'1';

ALTER TABLE kullanici
    ALTER COLUMN fal_profili_tamamlandi SET DEFAULT b'0';
