package tr.kahvefali.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tr.kahvefali.depo.KullaniciDeposu;
import tr.kahvefali.depo.TestOdemeDeposu;
import tr.kahvefali.depo.TestOdemeDeposu.Odeme;
import tr.kahvefali.servis.FormHatasi;
import tr.kahvefali.servis.IyzicoTestOdemeServisi;

@Controller
public class TestOdemeKontrol {

    private final IyzicoTestOdemeServisi iyzico;
    private final TestOdemeDeposu odemeler;
    private final KullaniciDeposu kullanicilar;

    public TestOdemeKontrol(IyzicoTestOdemeServisi iyzico, TestOdemeDeposu odemeler, KullaniciDeposu kullanicilar) {
        this.iyzico = iyzico;
        this.odemeler = odemeler;
        this.kullanicilar = kullanicilar;
    }

    @GetMapping("/odeme")
    public String odeme(Authentication oturum, Model model) {
        model.addAttribute("hazir", iyzico.hazirMi());
        model.addAttribute("testTutari", IyzicoTestOdemeServisi.TEST_TUTARI);
        model.addAttribute("odemeler", odemeler.sonOdemeler(kullaniciId(oturum)));
        return "odeme";
    }

    @PostMapping("/odeme")
    public String baslat(Authentication oturum, HttpServletRequest istek, RedirectAttributes yonlendirme) {
        try {
            return "redirect:/odeme/" + iyzico.baslat(kullaniciId(oturum), istek.getRemoteAddr());
        } catch (FormHatasi hata) {
            yonlendirme.addFlashAttribute("hata", hata.getMessage());
            return "redirect:/odeme";
        }
    }

    @GetMapping("/odeme/{id}")
    public String sonuc(@PathVariable UUID id, Authentication oturum, Model model) {
        model.addAttribute("hazir", iyzico.hazirMi());
        model.addAttribute("odeme", odemeyiGetir(id, oturum));
        return "odeme";
    }

    @PostMapping("/odeme/{id}/sorgula")
    public String sorgula(@PathVariable UUID id, Authentication oturum) {
        iyzico.sonucuDogrula(odemeyiGetir(id, oturum));
        return "redirect:/odeme/" + id;
    }

    @PostMapping(path = "/odeme/iyzico-donus", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> iyzicoDonus(@RequestParam String token, HttpServletRequest istek) {
        if (!IyzicoTestOdemeServisi.gecerliToken(token)) {
            return ResponseEntity.badRequest().build();
        }
        Odeme odeme = odemeler.tokenIleBul(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        iyzico.sonucuDogrula(odeme);
        return ResponseEntity.status(HttpStatus.SEE_OTHER)
                .location(URI.create(istek.getContextPath() + "/odeme/" + odeme.id()))
                .build();
    }

    private Odeme odemeyiGetir(UUID id, Authentication oturum) {
        return odemeler.kullanicininOdemesi(id.toString(), kullaniciId(oturum))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private long kullaniciId(Authentication oturum) {
        return kullanicilar.epostaylaBul(oturum.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)).getId();
    }
}
