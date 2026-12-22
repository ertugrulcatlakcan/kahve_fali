package tr.kahvefali.guvenlik;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.stereotype.Component;
import tr.kahvefali.servis.KullaniciServisi;

import java.io.IOException;

@Component
public class GirisYonlendirmesi extends SavedRequestAwareAuthenticationSuccessHandler {

    private final KullaniciServisi kullaniciServisi;
    private final HttpSessionRequestCache istekOnbellegi = new HttpSessionRequestCache();

    public GirisYonlendirmesi(KullaniciServisi kullaniciServisi) {
        this.kullaniciServisi = kullaniciServisi;
        setDefaultTargetUrl("/fal/yeni");
        setRequestCache(istekOnbellegi);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest istek, HttpServletResponse yanit,
                                        Authentication oturum) throws IOException, ServletException {
        if (kullaniciServisi.falProfiliniTamamlamali(oturum.getName())) {
            istekOnbellegi.removeRequest(istek, yanit);
            clearAuthenticationAttributes(istek);
            new DefaultRedirectStrategy().sendRedirect(istek, yanit, "/hesabim/fal-profili");
            return;
        }
        super.onAuthenticationSuccess(istek, yanit, oturum);
    }
}
