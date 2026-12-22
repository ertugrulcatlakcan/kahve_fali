package tr.kahvefali.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import tr.kahvefali.servis.FormHatasi;
import tr.kahvefali.servis.KullaniciServisi;

import java.security.Principal;

@Controller
public class UyelikKontrol {

    private final KullaniciServisi kullaniciServisi;

    public UyelikKontrol(KullaniciServisi kullaniciServisi) {
        this.kullaniciServisi = kullaniciServisi;
    }

    @GetMapping("/")
    public String anaSayfa() {
        return "ana-sayfa";
    }

    @GetMapping("/gizlilik")
    public String gizlilikSayfasi() {
        return "gizlilik";
    }

    @GetMapping("/kayit")
    public String kayitSayfasi(Model model, Principal oturum) {
        if (oturum != null) {
            return "redirect:/fal/yeni";
        }
        model.addAttribute("kayitFormu", new KayitFormu("", "", "", ""));
        return "kayit";
    }

    @PostMapping("/kayit")
    public String kaydol(@Valid @ModelAttribute KayitFormu kayitFormu, BindingResult sonuc, Principal oturum) {
        if (oturum != null) {
            return "redirect:/fal/yeni";
        }
        if (sonuc.hasErrors()) {
            return "kayit";
        }
        try {
            kullaniciServisi.kayitOlustur(kayitFormu.ad(), kayitFormu.eposta(),
                    kayitFormu.parola(), kayitFormu.parolaTekrari());
            return "redirect:/giris?kayit";
        } catch (FormHatasi hata) {
            sonuc.reject("kayit.gecersiz", hata.getMessage());
            return "kayit";
        }
    }

    @GetMapping("/giris")
    public String girisSayfasi(Principal oturum) {
        return oturum == null ? "giris" : "redirect:/fal/yeni";
    }
}
