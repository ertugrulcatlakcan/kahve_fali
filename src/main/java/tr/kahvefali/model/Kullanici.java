package tr.kahvefali.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "kullanici")
public class Kullanici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String ad;

    @Column(length = 80)
    private String soyad;

    @Column(nullable = false, length = 254, unique = true)
    private String eposta;

    @Column(name = "parola_ozeti", nullable = false, length = 100)
    private String parolaOzeti;

    @Column(name = "dogum_tarihi")
    private LocalDate dogumTarihi;

    @Column(name = "dogum_saati")
    private LocalTime dogumSaati;

    @Column(length = 40)
    private String cinsiyet;

    @Column(name = "iliski_durumu", length = 40)
    private String iliskiDurumu;

    @Column(name = "calisma_egitim_durumu", length = 40)
    private String calismaEgitimDurumu;

    @Column(name = "fal_konusu", length = 40)
    private String falKonusu;

    @Column(name = "fal_profili_notu", length = 500)
    private String falProfiliNotu;

    @Column(name = "fal_profili_tamamlandi", nullable = false)
    private boolean falProfiliTamamlandi;

    protected Kullanici() {
    }

    public Kullanici(String ad, String eposta, String parolaOzeti) {
        this.ad = ad;
        this.eposta = eposta;
        this.parolaOzeti = parolaOzeti;
    }

    public void adiGuncelle(String ad) {
        this.ad = ad;
    }

    public void parolayiGuncelle(String parolaOzeti) {
        this.parolaOzeti = parolaOzeti;
    }

    public void falProfiliniGuncelle(String soyad, LocalDate dogumTarihi, LocalTime dogumSaati,
                                    String cinsiyet, String iliskiDurumu, String calismaEgitimDurumu,
                                    String falKonusu, String falProfiliNotu) {
        this.soyad = soyad;
        this.dogumTarihi = dogumTarihi;
        this.dogumSaati = dogumSaati;
        this.cinsiyet = cinsiyet;
        this.iliskiDurumu = iliskiDurumu;
        this.calismaEgitimDurumu = calismaEgitimDurumu;
        this.falKonusu = falKonusu;
        this.falProfiliNotu = falProfiliNotu;
        falProfiliniTamamla();
    }

    public void falProfiliniTamamla() {
        falProfiliTamamlandi = true;
    }

    public Long getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }

    public String getSoyad() {
        return soyad;
    }

    public String getEposta() {
        return eposta;
    }

    public String getParolaOzeti() {
        return parolaOzeti;
    }

    public LocalDate getDogumTarihi() {
        return dogumTarihi;
    }

    public LocalTime getDogumSaati() {
        return dogumSaati;
    }

    public String getCinsiyet() {
        return cinsiyet;
    }

    public String getIliskiDurumu() {
        return iliskiDurumu;
    }

    public String getCalismaEgitimDurumu() {
        return calismaEgitimDurumu;
    }

    public String getFalKonusu() {
        return falKonusu;
    }

    public String getFalProfiliNotu() {
        return falProfiliNotu;
    }

    public boolean isFalProfiliTamamlandi() {
        return falProfiliTamamlandi;
    }
}
