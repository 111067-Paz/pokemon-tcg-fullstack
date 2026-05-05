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

    List<Deck> findByOwnerId(Long ownerId);

    // Mazo por id verificando que pertenece al jugador (evita acceso cruzado)
    Optional<Deck> findByIdAndOwner(Long id, User owner);

    Optional<Deck> findByIdAndOwnerId(Long id, Long ownerId);

    // Verificar nombre duplicado para un mismo jugador
    boolean existsByNameAndOwner(String name, User owner);

    // Mazos válidos de un jugador (para seleccionar al crear partida)
    List<Deck> findByOwnerAndIsValidTrue(User owner);

    // Conteo de mazos del jugador
    long countByOwner(User owner);

    // Fetch con cartas en una sola query (evita N+1)
    // JOIN FETCH d.owner incluido para que DeckMapper acceda a owner.getId() y owner.getUsername() sin LazyInitializationException
    @Query("SELECT DISTINCT d FROM Deck d LEFT JOIN FETCH d.cards LEFT JOIN FETCH d.owner WHERE d.owner = :owner")
    List<Deck> findByOwnerWithCards(@Param("owner") User owner);

    // JOIN FETCH d.owner incluido para que DeckMapper acceda a owner.getId() y owner.getUsername() sin LazyInitializationException
    @Query("SELECT DISTINCT d FROM Deck d LEFT JOIN FETCH d.cards LEFT JOIN FETCH d.owner WHERE d.id = :id")
    Optional<Deck> findByIdWithCards(@Param("id") Long id);
}

