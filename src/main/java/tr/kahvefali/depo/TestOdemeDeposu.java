package tr.kahvefali.depo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TestOdemeDeposu {

    private final JdbcClient jdbc;

    public TestOdemeDeposu(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void kaydet(Odeme odeme, long kullaniciId) {
        jdbc.sql("INSERT INTO test_odemesi (id, kullanici_id, tutar, token, odeme_url) VALUES (?, ?, ?, ?, ?)")
                .params(odeme.id(), kullaniciId, odeme.tutar(), odeme.token(), odeme.odemeUrl())
                .update();
    }

    public List<Odeme> sonOdemeler(long kullaniciId) {
        return jdbc.sql("""
                SELECT id, tutar, token, odeme_url, durum FROM test_odemesi
                WHERE kullanici_id = ? ORDER BY olusturma_zamani DESC LIMIT 10
                """).param(kullaniciId).query(Odeme.class).list();
    }

    public Optional<Odeme> kullanicininOdemesi(String id, long kullaniciId) {
        return jdbc.sql("""
                SELECT id, tutar, token, odeme_url, durum FROM test_odemesi
                WHERE id = ? AND kullanici_id = ?
                """).params(id, kullaniciId).query(Odeme.class).optional();
    }

    public Optional<Odeme> tokenIleBul(String token) {
        return jdbc.sql("SELECT id, tutar, token, odeme_url, durum FROM test_odemesi WHERE token = ?")
                .param(token).query(Odeme.class).optional();
    }

    public void sonucuKaydet(String id, Durum durum, String iyzicoOdemeId) {
        jdbc.sql("""
                UPDATE test_odemesi SET durum = ?, iyzico_odeme_id = ?
                WHERE id = ? AND durum = 'BEKLIYOR'
                """).params(durum.name(), iyzicoOdemeId, id).update();
    }

    public record Odeme(String id, BigDecimal tutar, String token, String odemeUrl, Durum durum) {}

    public enum Durum {
        BEKLIYOR("Ödeme bekleniyor veya henüz doğrulanamadı."),
        BASARILI("Ödeme iyzico tarafından onaylandı."),
        BASARISIZ("Ödeme iyzico tarafından reddedildi.");

        private final String mesaj;

        Durum(String mesaj) {
            this.mesaj = mesaj;
        }

        public String getMesaj() {
            return mesaj;
        }
    }
}
