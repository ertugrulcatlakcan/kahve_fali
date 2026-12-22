package tr.kahvefali.servis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tr.kahvefali.depo.FalFotografiDeposu;
import tr.kahvefali.depo.FalKaydiDeposu;
import tr.kahvefali.depo.FalKaydiDeposu.ArsivOzeti;
import tr.kahvefali.depo.FalKaydiDeposu.FalOzeti;
import tr.kahvefali.depo.KullaniciDeposu;
import tr.kahvefali.model.FalKaydi;

import java.time.Instant;
import java.util.List;

@Service
public class FalServisi {

    public static final int EN_COK_FOTOGRAF = 5;
    private static final int SAYFA_BOYUTU = 9;

    private final KullaniciDeposu kullaniciDeposu;
    private final FalKaydiDeposu falKaydiDeposu;
    private final FalFotografiDeposu falFotografiDeposu;
    private final FotografHazirlayici fotografHazirlayici;
    private final int kayitSiniri;

    public FalServisi(KullaniciDeposu kullaniciDeposu,
                      FalKaydiDeposu falKaydiDeposu, FalFotografiDeposu falFotografiDeposu,
                      FotografHazirlayici fotografHazirlayici,
                      @Value("${fal.kayit-siniri}") int kayitSiniri) {
        if (kayitSiniri < 1 || kayitSiniri > 9000) {
            throw new IllegalArgumentException("Fal kayıt sınırı 1 ile 9000 arasında olmalı.");
        }
        this.kullaniciDeposu = kullaniciDeposu;
        this.falKaydiDeposu = falKaydiDeposu;
        this.falFotografiDeposu = falFotografiDeposu;
        this.fotografHazirlayici = fotografHazirlayici;
        this.kayitSiniri = kayitSiniri;
    }

    @Transactional
    public Long falOlustur(String eposta, List<MultipartFile> fotograflar, String baslik, String notMetni) {
        if (fotograflar == null || fotograflar.isEmpty()
                || (fotograflar.size() == 1 && fotograflar.getFirst().isEmpty())) {
            throw new FormHatasi("En az bir fotoğraf ekleyiniz.");
        }
        if (fotograflar.size() > EN_COK_FOTOGRAF) {
            throw new FormHatasi("En fazla " + EN_COK_FOTOGRAF + " fotoğraf ekleyebilirsiniz.");
        }

        String duzenliBaslik = gunlukAlaniniDogrula(baslik, 80, "Başlık");
        String duzenliNot = gunlukAlaniniDogrula(notMetni, 500, "Not");
        var kullanici = kullaniciDeposu.degistirmekIcinBul(eposta).orElseThrow(this::bulunamadi);
        if (falKaydiDeposu.countByKullanici_Id(kullanici.getId()) >= kayitSiniri) {
            throw new FormHatasi("Arşivin " + kayitSiniri + " kayıt sınırına ulaştı. Yer açmak için eski bir kaydı sil.");
        }

        FalKaydi fal = new FalKaydi(kullanici, Instant.now(), duzenliBaslik, duzenliNot);
        for (int sira = 0; sira < fotograflar.size(); sira++) {
            MultipartFile dosya = fotograflar.get(sira);
            String fotografAdi = (sira + 1) + ". fotoğraf";
            if (dosya.isEmpty()) {
                throw new FormHatasi(fotografAdi + " boş. Başka bir dosya ekleyiniz.");
            }
            fal.fotografEkle(fotografHazirlayici.fotografiHazirla(dosya, fotografAdi));
        }
        return falKaydiDeposu.save(fal).getId();
    }

    @Transactional(readOnly = true)
    public Page<FalOzeti> falGecmisiniGetir(String eposta, String arama, boolean favoriler, int fotografAdedi, int sayfa) {
        return falKaydiDeposu.kullanicininFallariniListele(eposta, arama, favoriler, fotografAdedi,
                PageRequest.of(sayfa, SAYFA_BOYUTU));
    }

    @Transactional(readOnly = true)
    public ArsivOzeti arsivOzetiGetir(String eposta) {
        return falKaydiDeposu.arsivOzetiGetir(eposta);
    }

    @Transactional(readOnly = true)
    public FalDetayi falDetayiniGetir(long id, String eposta) {
        FalKaydi fal = falKaydiDeposu.kullanicininFaliniBul(id, eposta).orElseThrow(this::bulunamadi);
        return new FalDetayi(fal.getId(), fal.getOlusturmaZamani(), fal.getBaslik(),
                fal.getNotMetni(), fal.isFavori(), falFotografiDeposu.fotografKimlikleriniListele(id, eposta));
    }

    @Transactional
    public void gunluguGuncelle(long id, String eposta, String baslik, String notMetni) {
        FalKaydi fal = sahibiyleKilitle(id, eposta);
        fal.gunluguGuncelle(gunlukAlaniniDogrula(baslik, 80, "Başlık"),
                gunlukAlaniniDogrula(notMetni, 500, "Not"));
    }

    @Transactional
    public void favoriyiGuncelle(long id, String eposta, boolean favori) {
        sahibiyleKilitle(id, eposta).favoriyiGuncelle(favori);
    }

    @Transactional
    public void faliSil(long id, String eposta) {
        falKaydiDeposu.delete(sahibiyleKilitle(id, eposta));
    }

    @Transactional(readOnly = true)
    public byte[] fotografiGetir(long falId, long fotografId, String eposta) {
        return falFotografiDeposu.fotografIceriginiGetir(falId, fotografId, eposta)
                .orElseThrow(this::bulunamadi);
    }

    private FalKaydi sahibiyleKilitle(long id, String eposta) {
        var kullanici = kullaniciDeposu.degistirmekIcinBul(eposta).orElseThrow(this::bulunamadi);
        return falKaydiDeposu.duzenlenecekFaliBul(id, kullanici.getId()).orElseThrow(this::bulunamadi);
    }

    private String gunlukAlaniniDogrula(String deger, int sinir, String alan) {
        String metin = deger.strip();
        if (metin.length() > sinir) {
            throw new FormHatasi(alan + " en çok " + sinir + " karakter olabilir.");
        }
        return metin.isEmpty() ? null : metin;
    }

    private ResponseStatusException bulunamadi() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    public record FalDetayi(Long id, Instant olusturmaZamani, String baslik, String notMetni,
                           boolean favori, List<Long> fotograflar) {
    }
}
