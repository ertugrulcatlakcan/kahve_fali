package tr.kahvefali.web;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tr.kahvefali.servis.FalServisi;
import tr.kahvefali.servis.FormHatasi;

import java.security.Principal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
public class FalKontrol {

    private static final DateTimeFormatter TARIH_BICIMI = DateTimeFormatter
            .ofPattern("d MMMM uuuu, HH:mm", Locale.forLanguageTag("tr-TR"))
            .withZone(ZoneId.of("Europe/Istanbul"));

    private final FalServisi falServisi;

    public FalKontrol(FalServisi falServisi) {
        this.falServisi = falServisi;
    }

    @GetMapping("/fal/yeni")
    public String falFormu(Model model) {
        formuHazirla(model, "", "");
        return "fal-yeni";
    }

    @PostMapping(path = "/fal/yeni", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String falKaydet(@RequestParam(name = "fotograflar", required = false) List<MultipartFile> fotograflar,
                            @RequestParam(defaultValue = "") String baslik,
                            @RequestParam(defaultValue = "") String notMetni,
                            Principal oturum, Model model,
                            RedirectAttributes yonlendirme) {
        try {
            Long id = falServisi.falOlustur(oturum.getName(), fotograflar, baslik, notMetni);
            yonlendirme.addFlashAttribute("bildirim", "Fal kaydı oluşturuldu.");
            return "redirect:/fal/" + id;
        } catch (FormHatasi hata) {
            model.addAttribute("hata", hata.getMessage());
            formuHazirla(model, baslik, notMetni);
            return "fal-yeni";
        }
    }

    @GetMapping({"/fallarim", "/fallerim"})
    public String fallarim(@RequestParam(defaultValue = "") String arama,
                          @RequestParam(defaultValue = "false") boolean favoriler,
                          @RequestParam(defaultValue = "0") int fotografAdedi,
                          @RequestParam(defaultValue = "1") int sayfa,
                          Principal oturum, Model model, RedirectAttributes yonlendirme) {
        String eposta = oturum.getName();
        String aranan = arama.strip();
        if (aranan.length() > 80) {
            aranan = aranan.substring(0, 80);
        }
        int secilenAdet = fotografAdedi >= 1 && fotografAdedi <= FalServisi.EN_COK_FOTOGRAF ? fotografAdedi : 0;
        int sayfaNumarasi = Math.clamp(sayfa, 1, 1000);
        var sonuc = falServisi.falGecmisiniGetir(eposta, aranan, favoriler, secilenAdet, sayfaNumarasi - 1);
        int sonSayfa = Math.max(1, sonuc.getTotalPages());
        if (sayfaNumarasi > sonSayfa) {
            yonlendirme.addAttribute("arama", aranan);
            yonlendirme.addAttribute("favoriler", favoriler);
            yonlendirme.addAttribute("fotografAdedi", secilenAdet);
            yonlendirme.addAttribute("sayfa", sonSayfa);
            return "redirect:/fallarim";
        }
        var gecmis = sonuc.map(fal -> new GecmisSatiri(fal.getId(), fal.getBaslik(),
                tarihiBicimlendir(fal.getOlusturmaZamani()), fal.getFotografSayisi(), fal.getKapakId(),
                fal.getFavori())).getContent();
        model.addAttribute("fallar", gecmis);
        model.addAttribute("arsiv", falServisi.arsivOzetiGetir(eposta));
        model.addAttribute("fotografSiniri", FalServisi.EN_COK_FOTOGRAF);
        model.addAttribute("arama", aranan);
        model.addAttribute("fotografAdedi", secilenAdet);
        model.addAttribute("favoriler", favoriler);
        model.addAttribute("sayfa", sayfaNumarasi);
        model.addAttribute("sonSayfa", sonSayfa);
        model.addAttribute("eslesmeSayisi", sonuc.getTotalElements());
        return "fallarim";
    }

    @GetMapping("/fal/{id}")
    public String falDetayi(@PathVariable long id, Principal oturum, Model model) {
        var detay = falServisi.falDetayiniGetir(id, oturum.getName());
        model.addAttribute("fal", detay);
        model.addAttribute("tarih", tarihiBicimlendir(detay.olusturmaZamani()));
        return "fal-detay";
    }

    @PostMapping("/fal/{id}/duzenle")
    public String faliDuzenle(@PathVariable long id, @RequestParam(defaultValue = "") String baslik,
                              @RequestParam(defaultValue = "") String notMetni, Principal oturum,
                              RedirectAttributes yonlendirme) {
        try {
            falServisi.gunluguGuncelle(id, oturum.getName(), baslik, notMetni);
            yonlendirme.addFlashAttribute("bildirim", "Günlük bilgileri güncellendi.");
        } catch (FormHatasi hata) {
            yonlendirme.addFlashAttribute("hata", hata.getMessage());
        }
        return "redirect:/fal/" + id;
    }

    @PostMapping("/fal/{id}/favori")
    public String favoriyiGuncelle(@PathVariable long id, @RequestParam boolean favori, Principal oturum,
                                  RedirectAttributes yonlendirme) {
        falServisi.favoriyiGuncelle(id, oturum.getName(), favori);
        yonlendirme.addFlashAttribute("bildirim", favori ? "Favorilere eklendi." : "Favorilerden çıkarıldı.");
        return "redirect:/fal/" + id;
    }

    @PostMapping("/fal/{id}/sil")
    public String faliSil(@PathVariable long id, @RequestParam(defaultValue = "false") boolean onay,
                          Principal oturum, RedirectAttributes yonlendirme) {
        if (!onay) {
            yonlendirme.addFlashAttribute("hata", "Silme işlemini onayla.");
            return "redirect:/fal/" + id;
        }
        falServisi.faliSil(id, oturum.getName());
        yonlendirme.addFlashAttribute("bildirim", "Fal kaydı ve fotoğrafları silindi.");
        return "redirect:/fallarim";
    }

    @GetMapping("/fal/{falId}/fotograf/{fotografId}")
    public ResponseEntity<byte[]> falFotografi(@PathVariable long falId, @PathVariable long fotografId,
                                               @RequestParam(defaultValue = "false") boolean indir, Principal oturum) {
        byte[] icerik = falServisi.fotografiGetir(falId, fotografId, oturum.getName());
        var cevap = ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore());
        if (indir) {
            cevap.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                    .filename("kahve-fali-" + falId + "-" + fotografId + ".jpg").build().toString());
        }
        return cevap.body(icerik);
    }

    private void formuHazirla(Model model, String baslik, String notMetni) {
        model.addAttribute("fotografSiniri", FalServisi.EN_COK_FOTOGRAF);
        model.addAttribute("baslik", baslik);
        model.addAttribute("notMetni", notMetni);
    }

    private String tarihiBicimlendir(Instant zaman) {
        return TARIH_BICIMI.format(zaman);
    }

    public record GecmisSatiri(Long id, String baslik, String tarih, long fotografSayisi, Long kapakId,
                             boolean favori) {
    }
}
