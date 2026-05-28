package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeckCardRepository extends JpaRepository<DeckCard, Long> {

    List<DeckCard> findByDeck(Deck deck);

    Optional<DeckCard> findByDeckAndCardApiId(Deck deck, String cardApiId);

    // Elimina todas las cartas de un mazo — usado en update() para reemplazar
    @Modifying
    @Query("DELETE FROM DeckCard dc WHERE dc.deck = :deck")
    void deleteAllByDeck(@Param("deck") Deck deck);

    // Total de cartas (suma de quantities) — usado por Member 3 (DeckValidatorService)
    @Query("SELECT COALESCE(SUM(dc.quantity), 0) FROM DeckCard dc WHERE dc.deck.id = :deckId")
    int sumQuantityByDeckId(@Param("deckId") Long deckId);

    // Copias de una carta específica — usado por Member 3 para validar máx 4 copias
    @Query("SELECT COALESCE(SUM(dc.quantity), 0) FROM DeckCard dc " +
            "WHERE dc.deck.id = :deckId AND dc.cardApiId = :cardApiId")
    int countCopiesByDeckIdAndCardApiId(@Param("deckId") Long deckId,
                                        @Param("cardApiId") String cardApiId);
}
