package fr.scolaria.depot;

import fr.scolaria.entite.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByJetonHash(String jetonHash);

    @Modifying
    @Query("update RefreshToken t set t.revoque = true, t.revoqueLe = :now where t.famille = :famille and t.revoque = false")
    void revoquerFamille(@Param("famille") UUID famille, @Param("now") Instant now);

    @Modifying
    @Query("update RefreshToken t set t.revoque = true, t.revoqueLe = :now where t.utilisateurId = :uid and t.revoque = false")
    void revoquerToutUtilisateur(@Param("uid") Long uid, @Param("now") Instant now);
}
