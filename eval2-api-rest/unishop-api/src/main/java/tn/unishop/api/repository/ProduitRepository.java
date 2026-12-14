package tn.unishop.api.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tn.unishop.api.entity.Produit;

import java.util.List;
import java.util.Optional;

public interface ProduitRepository extends JpaRepository<Produit, Integer> {

    List<Produit> findAllByOrderByNom();

    List<Produit> findByNomContainingIgnoreCaseOrCategorieContainingIgnoreCaseOrderByNom(String nom, String categorie);

    /** Verrou de ligne (SELECT ... FOR UPDATE), comme dans le DAO d'origine. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Produit p where p.id = :id")
    Optional<Produit> verrouiller(Integer id);
}
