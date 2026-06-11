package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeckRepository extends JpaRepository<Deck, Long> {

    // Todos los mazos de un jugador
    List<Deck> findByOwner(User owner);

    List<Deck> findByOwnerAndIsValidTrue(User owner);

    boolean existsByNameAndOwner(String name, User owner);

    long countByOwner(User owner);

    // JOIN FETCH cards + owner para evitar LazyInitializationException en DeckMapper
    @Query("SELECT DISTINCT d FROM Deck d " +
            "LEFT JOIN FETCH d.cards dc " +
            "LEFT JOIN FETCH dc.card " +
            "LEFT JOIN FETCH d.owner " +
            "WHERE d.owner = :owner")
    List<Deck> findByOwnerWithCards(@Param("owner") User owner);

    // JOIN FETCH cards + owner — evita N+1 al mapear a DeckResponse
    @Query("SELECT DISTINCT d FROM Deck d " +
            "LEFT JOIN FETCH d.cards dc " +
            "LEFT JOIN FETCH dc.card " +
            "LEFT JOIN FETCH d.owner " +
            "WHERE d.id = :id")
    Optional<Deck> findByIdWithCards(@Param("id") Long id);
}
