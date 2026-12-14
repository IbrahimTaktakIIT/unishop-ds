package tn.unishop.commande.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.unishop.commande.entity.Client;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Integer> {
    Optional<Client> findFirstByEmailIgnoreCaseAndNomIgnoreCase(String email, String nom);
}
