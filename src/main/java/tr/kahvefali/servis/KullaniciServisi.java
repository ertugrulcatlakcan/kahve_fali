package tr.kahvefali.servis;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tr.kahvefali.depo.KullaniciDeposu;
import tr.kahvefali.model.Kullanici;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

@Service
public class KullaniciServisi implements UserDetailsService {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final List<String> FAL_KONULARI = List.of(
            "Genel", "Aşk ve ilişkiler", "İş ve kariyer", "Para ve planlar", "Aile ve ev", "Yeni başlangıçlar");
    private static final List<String> CINSIYET_SECENEKLERI = List.of(
            "Kadın", "Erkek", "İkili olmayan", "Diğer", "Belirtmek istemiyorum");
    private static final List<String> ILISKI_DURUMLARI = List.of(
            "Bekâr", "İlişkisi var", "Nişanlı", "Evli", "Diğer", "Belirtmek istemiyorum");
    private static final List<String> CALISMA_EGITIM_DURUMLARI = List.of(
            "Çalışıyor", "Öğrenci", "Çalışıyor ve okuyor", "İş arıyor", "Çalışmıyor", "Emekli", "Diğer",
            "Belirtmek istemiyorum");

    private final KullaniciDeposu kullaniciDeposu;
    private final PasswordEncoder parolaKodlayici;

    public KullaniciServisi(KullaniciDeposu kullaniciDeposu, PasswordEncoder parolaKodlayici) {
        this.kullaniciDeposu = kullaniciDeposu;
        this.parolaKodlayici = parolaKodlayici;
    }

    public void kayitOlustur(String ad, String eposta, String parola, String parolaTekrari) {
        yeniParolayiDogrula(parola, parolaTekrari);

        String epostaAdresi = epostayiStandartlastir(eposta);
        if (kullaniciDeposu.epostaylaBul(epostaAdresi).isPresent()) {
            throw new FormHatasi("Bu e-posta adresi zaten kayıtlı.");
        }

        String parolaOzeti = parolaKodlayici.encode(parola);
        try {
            kullaniciDeposu.saveAndFlush(new Kullanici(adiDogrula(ad), epostaAdresi, parolaOzeti));
        } catch (DataIntegrityViolationException hata) {
            if (kullaniciDeposu.epostaylaBul(epostaAdresi).isPresent()) {
                throw new FormHatasi("Bu e-posta adresi zaten kayıtlı.");
            }
            throw hata;
        }
    }

    @Transactional(readOnly = true)
    public Profil profiliGetir(String eposta) {
        Kullanici kullanici = kullaniciDeposu.epostaylaBul(eposta).orElseThrow(this::bulunamadi);
        return new Profil(kullanici.getAd(), kullanici.getSoyad(), kullanici.getEposta(),
                kullanici.getDogumTarihi(), kullanici.getDogumSaati(), kullanici.getCinsiyet(),
                kullanici.getIliskiDurumu(), kullanici.getCalismaEgitimDurumu(), kullanici.getFalKonusu(),
                kullanici.getFalProfiliNotu(),
                kullanici.isFalProfiliTamamlandi());
    }

    @Transactional(readOnly = true)
    public boolean falProfiliniTamamlamali(String eposta) {
        return !kullaniciDeposu.falProfiliTamamlandiMi(eposta).orElse(true);
    }

    public List<String> falKonulariniListele() {
        return FAL_KONULARI;
    }

    public List<String> cinsiyetSecenekleri() {
        return CINSIYET_SECENEKLERI;
    }

    public List<String> iliskiDurumlari() {
        return ILISKI_DURUMLARI;
    }

    public List<String> calismaEgitimDurumlari() {
        return CALISMA_EGITIM_DURUMLARI;
    }

    public LocalDate bugununTarihi() {
        return LocalDate.now(ISTANBUL);
    }

    @Transactional
    public void falProfiliniGuncelle(String eposta, String soyad, String tarih, String saat,
                                   String cinsiyet, String iliskiDurumu, String calismaEgitimDurumu,
                                   String konu, String not) {
        String duzenliSoyad = bosuKaldir(soyad);
        LocalDate dogumTarihi = dogumTarihiniDogrula(tarih);
        LocalTime dogumSaati = dogumSaatiniDogrula(saat);
        String falKonusu = secimiDogrula(konu, FAL_KONULARI, "Listeden bir fal konusu seç.");
        String cinsiyetSecimi = secimiDogrula(cinsiyet, CINSIYET_SECENEKLERI, "Listeden bir cinsiyet seç.");
        String iliskiSecimi = secimiDogrula(iliskiDurumu, ILISKI_DURUMLARI, "Listeden bir ilişki durumu seç.");
        String calismaEgitimSecimi = secimiDogrula(calismaEgitimDurumu, CALISMA_EGITIM_DURUMLARI,
                "Listeden bir çalışma / eğitim durumu seç.");
        String falNotu = bosuKaldir(not);
        if (duzenliSoyad != null && duzenliSoyad.length() > 80) {
            throw new FormHatasi("Soyad en çok 80 karakter olabilir.");
        }
        if (falNotu != null && falNotu.length() > 500) {
            throw new FormHatasi("Not en çok 500 karakter olabilir.");
        }
        degistirilecekHesabiBul(eposta).falProfiliniGuncelle(duzenliSoyad, dogumTarihi, dogumSaati,
                cinsiyetSecimi, iliskiSecimi, calismaEgitimSecimi, falKonusu, falNotu);
    }

    @Transactional
    public void falProfiliniAtla(String eposta) {
        degistirilecekHesabiBul(eposta).falProfiliniTamamla();
    }

    @Transactional
    public void profiliGuncelle(String eposta, String ad) {
        degistirilecekHesabiBul(eposta).adiGuncelle(adiDogrula(ad));
    }

    @Transactional
    public void parolayiDegistir(String eposta, String mevcut, String parola, String parolaTekrari) {
        yeniParolayiDogrula(parola, parolaTekrari);
        Kullanici kullanici = degistirilecekHesabiBul(eposta);
        mevcutParolayiDogrula(kullanici, mevcut);
        if (mevcut.equals(parola)) {
            throw new FormHatasi("Yeni parola mevcut paroladan farklı olmalı.");
        }
        kullanici.parolayiGuncelle(parolaKodlayici.encode(parola));
    }

    @Transactional
    public void hesabiSil(String eposta, String mevcutParola) {
        Kullanici kullanici = degistirilecekHesabiBul(eposta);
        mevcutParolayiDogrula(kullanici, mevcutParola);
        kullaniciDeposu.delete(kullanici);
    }

    @Override
    public UserDetails loadUserByUsername(String eposta) {
        Kullanici kullanici = kullaniciDeposu.epostaylaBul(epostayiStandartlastir(eposta))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı."));
        return User.withUsername(kullanici.getEposta())
                .password(kullanici.getParolaOzeti())
                .roles("KULLANICI")
                .build();
    }

    private LocalDate dogumTarihiniDogrula(String deger) {
        String tarih = bosuKaldir(deger);
        if (tarih == null) {
            return null;
        }
        try {
            LocalDate dogumTarihi = LocalDate.parse(tarih);
            if (dogumTarihi.getYear() < 1000 || dogumTarihi.isAfter(bugununTarihi())) {
                throw new FormHatasi("Geçmişteki bir tarih veya bugünün tarihini seç.");
            }
            return dogumTarihi;
        } catch (DateTimeParseException hata) {
            throw new FormHatasi("Geçerli bir doğum tarihi yaz.");
        }
    }

    private LocalTime dogumSaatiniDogrula(String deger) {
        String saat = bosuKaldir(deger);
        if (saat == null) {
            return null;
        }
        try {
            return LocalTime.parse(saat).withSecond(0).withNano(0);
        } catch (DateTimeParseException hata) {
            throw new FormHatasi("Geçerli bir doğum saati yaz.");
        }
    }

    private String bosuKaldir(String deger) {
        if (deger == null || deger.isBlank()) {
            return null;
        }
        return deger.strip();
    }

    private String secimiDogrula(String deger, List<String> secenekler, String hataMesaji) {
        String secim = bosuKaldir(deger);
        if (secim != null && !secenekler.contains(secim)) {
            throw new FormHatasi(hataMesaji);
        }
        return secim;
    }

    private Kullanici degistirilecekHesabiBul(String eposta) {
        return kullaniciDeposu.degistirmekIcinBul(eposta).orElseThrow(this::bulunamadi);
    }

    private void mevcutParolayiDogrula(Kullanici kullanici, String parola) {
        if (parola.isEmpty() || parola.getBytes(StandardCharsets.UTF_8).length > 72
                || !parolaKodlayici.matches(parola, kullanici.getParolaOzeti())) {
            throw new FormHatasi("Mevcut parola doğru değil.");
        }
    }

    private void yeniParolayiDogrula(String parola, String parolaTekrari) {
        if (parola.isBlank() || parola.length() < 8) {
            throw new FormHatasi("Parola en az 8 karakter olmalı.");
        }
        if (parola.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new FormHatasi("Parola 72 baytı aşmamalı. Daha kısa bir parola kullan.");
        }
        if (!parola.equals(parolaTekrari)) {
            throw new FormHatasi("Parolalar birbiriyle eşleşmiyor.");
        }
    }

    private String adiDogrula(String ad) {
        String deger = ad.strip();
        if (deger.isEmpty() || deger.length() > 80) {
            throw new FormHatasi("Ad 1 ile 80 karakter arasında olmalı.");
        }
        return deger;
    }

    private String epostayiStandartlastir(String eposta) {
        return eposta.strip().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException bulunamadi() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    public record Profil(String ad, String soyad, String eposta, LocalDate dogumTarihi, LocalTime dogumSaati,
                         String cinsiyet, String iliskiDurumu, String calismaEgitimDurumu,
                         String falKonusu, String falProfiliNotu, boolean falProfiliTamamlandi) {
    }
}
