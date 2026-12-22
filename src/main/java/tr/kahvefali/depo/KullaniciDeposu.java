package tr.kahvefali.depo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tr.kahvefali.model.Kullanici;

import java.util.Optional;

public interface KullaniciDeposu extends JpaRepository<Kullanici, Long> {

    @Query("select k from Kullanici k where k.eposta = :eposta")
    Optional<Kullanici> epostaylaBul(String eposta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from Kullanici k where k.eposta = :eposta")
    Optional<Kullanici> degistirmekIcinBul(String eposta);

    @Query("select k.falProfiliTamamlandi from Kullanici k where k.eposta = :eposta")
    Optional<Boolean> falProfiliTamamlandiMi(String eposta);
}
