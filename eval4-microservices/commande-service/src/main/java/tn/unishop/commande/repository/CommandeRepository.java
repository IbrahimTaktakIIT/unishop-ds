package tn.unishop.commande.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tn.unishop.commande.entity.Commande;

import java.util.Optional;

public interface CommandeRepository extends JpaRepository<Commande, Integer> {

    /** Verrou de ligne (SELECT ... FOR UPDATE) avant de changer le statut. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commande c where c.id = :id")
    Optional<Commande> verrouiller(Integer id);
}
