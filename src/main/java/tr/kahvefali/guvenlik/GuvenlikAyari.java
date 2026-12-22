package tr.kahvefali.guvenlik;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
public class GuvenlikAyari {

    @Bean
    SecurityFilterChain guvenlikKurallariniTanimla(HttpSecurity http, SessionRegistry oturumKayitlari,
                                                 GirisYonlendirmesi girisYonlendirmesi)
            throws Exception {
        return http
                .authorizeHttpRequests(istekler -> istekler
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/odeme/iyzico-donus").permitAll()
                        .requestMatchers("/", "/kayit", "/giris", "/gizlilik", "/css/**", "/js/**",
                                "/gorsel/**", "/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathPatternRequestMatcher.withDefaults()
                        .matcher(HttpMethod.POST, "/odeme/iyzico-donus")))
                .formLogin(giris -> giris
                        .loginPage("/giris")
                        .usernameParameter("eposta")
                        .passwordParameter("parola")
                        .successHandler(girisYonlendirmesi)
                        .failureUrl("/giris?hata"))
                .logout(cikis -> cikis.logoutUrl("/cikis").logoutSuccessUrl("/giris?cikis"))
                .sessionManagement(oturum -> oturum
                        .maximumSessions(-1)
                        .sessionRegistry(oturumKayitlari)
                        .expiredUrl("/giris?oturumBitti"))
                .headers(basliklar -> basliklar
                        .contentSecurityPolicy(ayar -> ayar.policyDirectives(
                                "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self'; img-src 'self' blob:; "
                                        + "form-action 'self'; base-uri 'none'; frame-ancestors 'none'"))
                        .referrerPolicy(ayar -> ayar.policy(ReferrerPolicy.NO_REFERRER))
                        .frameOptions(ayar -> ayar.deny()))
                .build();
    }

    @Bean
    SessionRegistry oturumKayitlari() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher oturumOlaylari() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    PasswordEncoder parolaKodlayici() {
        return new BCryptPasswordEncoder();
    }
}
