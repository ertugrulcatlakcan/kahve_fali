CREATE TABLE test_odemesi (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    kullanici_id BIGINT NOT NULL,
    tutar DECIMAL(12,2) NOT NULL,
    token VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    odeme_url VARCHAR(2048) NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    iyzico_odeme_id VARCHAR(64),
    olusturma_zamani TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_test_odeme_token UNIQUE (token),
    CONSTRAINT uk_test_iyzico_odeme_id UNIQUE (iyzico_odeme_id),
    CONSTRAINT fk_test_odeme_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanici (id) ON DELETE CASCADE,
    INDEX ix_test_odeme_gecmisi (kullanici_id, olusturma_zamani DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
