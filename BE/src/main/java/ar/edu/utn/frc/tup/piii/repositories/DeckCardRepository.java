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

    List<DeckCard> findByDeckId(Long deckId);

    Optional<DeckCard> findByDeckAndCardApiId(Deck deck, String cardApiId);

    Optional<DeckCard> findByDeckIdAndCardApiId(Long deckId, String cardApiId);

    // Eliminar todas las cartas de un mazo (usado al reemplazar el mazo completo)
    @Modifying
    @Query("DELETE FROM DeckCard dc WHERE dc.deck = :deck")
    void deleteAllByDeck(@Param("deck") Deck deck);

    // Total de cartas (suma de cantidades) en un mazo
    @Query("SELECT COALESCE(SUM(dc.quantity), 0) FROM DeckCard dc WHERE dc.deck.id = :deckId")
    int sumQuantityByDeckId(@Param("deckId") Long deckId);

    // Cantidad de copias de una carta específica en un mazo
    @Query("SELECT COALESCE(SUM(dc.quantity), 0) FROM DeckCard dc " +
            "WHERE dc.deck.id = :deckId AND dc.cardApiId = :cardApiId")
    int countCopiesByDeckIdAndCardApiId(@Param("deckId") Long deckId,
                                        @Param("cardApiId") String cardApiId);
}
