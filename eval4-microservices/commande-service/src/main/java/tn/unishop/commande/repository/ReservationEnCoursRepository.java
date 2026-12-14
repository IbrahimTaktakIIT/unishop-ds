package tn.unishop.commande.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import tn.unishop.commande.entity.ReservationEnCours;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationEnCoursRepository extends JpaRepository<ReservationEnCours, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReservationEnCours r where r.reference = :reference")
    Optional<ReservationEnCours> verrouiller(String reference);

    /** Renvoie 0 si la reprise a déjà annulé cette réservation. */
    @Modifying
    @Query("delete from ReservationEnCours r where r.reference = :reference")
    int supprimer(String reference);

    List<ReservationEnCours> findByCreeeLeBefore(LocalDateTime limite);
}
