package tr.kahvefali.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KayitFormu(
        @NotBlank(message = "Adını yaz.") @Size(max = 80, message = "Ad en çok 80 karakter olabilir.")
        String ad,

        @NotBlank(message = "E-posta adresini yaz.")
        @Email(message = "Geçerli bir e-posta adresi yaz.")
        @Size(max = 254, message = "E-posta adresi çok uzun.")
        String eposta,

        @NotBlank(message = "Bir parola belirle.")
        @Size(min = 8, max = 72, message = "Parola 8 ile 72 karakter arasında olmalı.")
        String parola,

        @NotBlank(message = "Parolanı tekrar yaz.")
        @Size(max = 72, message = "Parola en çok 72 karakter olabilir.")
        String parolaTekrari
) {
}
