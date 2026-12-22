package tr.kahvefali.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

@ControllerAdvice
public class SayfaBilgileri {

    @ModelAttribute("oturumAcik")
    public boolean oturumAcikMi(Principal oturum) {
        return oturum != null;
    }

    @ModelAttribute("menuBolumu")
    public String menuBolumunuGetir(HttpServletRequest istek) {
        String yol = istek.getRequestURI().substring(istek.getContextPath().length());
        if (yol.startsWith("/hesabim")) {
            return "hesap";
        }
        return switch (yol) {
            case "/" -> "ana-sayfa";
            case "/fal/yeni" -> "yeni-fal";
            case "/fallarim", "/fallerim" -> "arsiv";
            case "/giris" -> "giris";
            case "/kayit" -> "kayit";
            default -> yol.startsWith("/fal/") ? "arsiv" : "";
        };
    }
}
