package tr.kahvefali.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tr.kahvefali.servis.FormHatasi;
import tr.kahvefali.servis.KullaniciServisi;

@Controller
public class HesapKontrol {

    private final KullaniciServisi kullaniciServisi;
    private final SessionRegistry oturumKayitlari;

    public HesapKontrol(KullaniciServisi kullaniciServisi, SessionRegistry oturumKayitlari) {
        this.kullaniciServisi = kullaniciServisi;
        this.oturumKayitlari = oturumKayitlari;
    }

    @GetMapping("/hesabim")
    public String hesabim(Authentication oturum, Model model) {
        model.addAttribute("profil", kullaniciServisi.profiliGetir(oturum.getName()));
        return "hesabim";
    }

    @GetMapping("/hesabim/fal-profili")
    public String falProfili(Authentication oturum, Model model) {
        var profil = kullaniciServisi.profiliGetir(oturum.getName());
        model.addAttribute("falProfilFormu", FalProfilFormu.profildenOlustur(profil));
        return falProfiliGorunumu(model, !profil.falProfiliTamamlandi());
    }

    @PostMapping("/hesabim/fal-profili")
    public String falProfiliniKaydet(@Valid @ModelAttribute("falProfilFormu") FalProfilFormu form,
                                    BindingResult sonuc, Authentication oturum, Model model,
                                    RedirectAttributes yonlendirme) {
        if (!sonuc.hasErrors()) {
            try {
                kullaniciServisi.falProfiliniGuncelle(oturum.getName(), form.soyad(), form.dogumTarihi(),
                        form.dogumSaati(), form.cinsiyet(), form.iliskiDurumu(), form.calismaEgitimDurumu(),
                        form.falKonusu(), form.falProfiliNotu());
                yonlendirme.addFlashAttribute("bildirim", "Fal profilin kaydedildi.");
                return "redirect:/hesabim#fal-profili";
            } catch (FormHatasi hata) {
                sonuc.reject("falProfili.gecersiz", hata.getMessage());
            }
        }
        return falProfiliGorunumu(model, kullaniciServisi.falProfiliniTamamlamali(oturum.getName()));
    }

    @PostMapping("/hesabim/fal-profili/atla")
    public String falProfiliniAtla(Authentication oturum) {
        kullaniciServisi.falProfiliniAtla(oturum.getName());
        return "redirect:/fal/yeni";
    }

    private String falProfiliGorunumu(Model model, boolean ilkKurulum) {
        model.addAttribute("ilkKurulum", ilkKurulum);
        model.addAttribute("falKonulari", kullaniciServisi.falKonulariniListele());
        model.addAttribute("cinsiyetSecenekleri", kullaniciServisi.cinsiyetSecenekleri());
        model.addAttribute("iliskiDurumlari", kullaniciServisi.iliskiDurumlari());
        model.addAttribute("calismaEgitimDurumlari", kullaniciServisi.calismaEgitimDurumlari());
        model.addAttribute("bugun", kullaniciServisi.bugununTarihi());
        return "fal-profili";
    }

    @PostMapping("/hesabim/profil")
    public String profiliKaydet(@RequestParam String ad, Authentication oturum, RedirectAttributes yonlendirme) {
        try {
            kullaniciServisi.profiliGuncelle(oturum.getName(), ad);
            yonlendirme.addFlashAttribute("bildirim", "Profilin güncellendi.");
        } catch (FormHatasi hata) {
            yonlendirme.addFlashAttribute("hata", hata.getMessage());
        }
        return "redirect:/hesabim";
    }

    @PostMapping("/hesabim/parola")
    public String parolayiDegistir(@RequestParam String mevcutParola, @RequestParam String parola,
                                   @RequestParam String parolaTekrari, Authentication oturum,
                                   HttpServletRequest istek, HttpServletResponse yanit,
                                   RedirectAttributes yonlendirme) {
        try {
            kullaniciServisi.parolayiDegistir(oturum.getName(), mevcutParola, parola, parolaTekrari);
            oturumlariKapat(istek, yanit, oturum);
            return "redirect:/giris?parolaDegisti";
        } catch (FormHatasi hata) {
            yonlendirme.addFlashAttribute("hata", hata.getMessage());
            return "redirect:/hesabim#parola";
        }
    }

    @PostMapping("/hesabim/sil")
    public String hesabiSil(@RequestParam String mevcutParola, @RequestParam(defaultValue = "false") boolean onay,
                            Authentication oturum, HttpServletRequest istek, HttpServletResponse yanit,
                            RedirectAttributes yonlendirme) {
        try {
            if (!onay) {
                throw new FormHatasi("Hesabını silmek için onay kutusunu işaretle.");
            }
            kullaniciServisi.hesabiSil(oturum.getName(), mevcutParola);
            oturumlariKapat(istek, yanit, oturum);
            return "redirect:/giris?hesapSilindi";
        } catch (FormHatasi hata) {
            yonlendirme.addFlashAttribute("hata", hata.getMessage());
            return "redirect:/hesabim#hesap-sil";
        }
    }

    private void oturumlariKapat(HttpServletRequest istek, HttpServletResponse yanit, Authentication oturum) {
        oturumKayitlari.getAllSessions(oturum.getPrincipal(), false).forEach(SessionInformation::expireNow);
        new SecurityContextLogoutHandler().logout(istek, yanit, oturum);
    }
}
