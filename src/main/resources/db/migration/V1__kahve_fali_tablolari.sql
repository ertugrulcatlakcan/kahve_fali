CREATE TABLE kullanici (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(80) NOT NULL,
    eposta VARCHAR(254) NOT NULL,
    parola_ozeti VARCHAR(100) NOT NULL,
    CONSTRAINT uk_kullanici_eposta UNIQUE (eposta)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE fal_acisi (
    kod VARCHAR(24) PRIMARY KEY,
    ad VARCHAR(45) NOT NULL,
    aciklama VARCHAR(140) NOT NULL,
    sira INT NOT NULL,
    CONSTRAINT uk_aci_sira UNIQUE (sira)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE fal_kaydi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id BIGINT NOT NULL,
    olusturma_zamani DATETIME(6) NOT NULL,
    CONSTRAINT fk_fal_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanici(id),
    INDEX ix_fal_gecmisi (kullanici_id, olusturma_zamani DESC, id DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE fal_fotografi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    fal_id BIGINT NOT NULL,
    aci_kodu VARCHAR(24) NOT NULL,
    icerik MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_fotograf_fal FOREIGN KEY (fal_id) REFERENCES fal_kaydi(id),
    CONSTRAINT fk_fotograf_aci FOREIGN KEY (aci_kodu) REFERENCES fal_acisi(kod),
    CONSTRAINT uk_fotograf_fal_aci UNIQUE (fal_id, aci_kodu)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
