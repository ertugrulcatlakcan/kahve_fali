package tr.kahvefali.web;

import jakarta.validation.constraints.Size;
import tr.kahvefali.servis.KullaniciServisi.Profil;

public record FalProfilFormu(
        @Size(max = 80, message = "Soyad en çok 80 karakter olabilir.") String soyad,
        @Size(max = 10, message = "Geçerli bir doğum tarihi yaz.") String dogumTarihi,
        @Size(max = 12, message = "Geçerli bir doğum saati yaz.") String dogumSaati,
        @Size(max = 40, message = "Listeden bir cinsiyet seç.") String cinsiyet,
        @Size(max = 40, message = "Listeden bir ilişki durumu seç.") String iliskiDurumu,
        @Size(max = 40, message = "Listeden bir çalışma / eğitim durumu seç.") String calismaEgitimDurumu,
        @Size(max = 40, message = "Listeden bir fal konusu seç.") String falKonusu,
        @Size(max = 500, message = "Not en çok 500 karakter olabilir.") String falProfiliNotu
) {
    public static FalProfilFormu profildenOlustur(Profil profil) {
        return new FalProfilFormu(
                profil.soyad(),
                profil.dogumTarihi() == null ? "" : profil.dogumTarihi().toString(),
                profil.dogumSaati() == null ? "" : profil.dogumSaati().toString(),
                profil.cinsiyet(), profil.iliskiDurumu(), profil.calismaEgitimDurumu(),
                profil.falKonusu(), profil.falProfiliNotu());
    }
}
