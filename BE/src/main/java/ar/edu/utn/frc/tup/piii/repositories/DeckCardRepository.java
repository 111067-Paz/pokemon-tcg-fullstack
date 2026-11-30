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

    Optional<DeckCard> findByDeckAndCard_ApiId(Deck deck, String apiId);

    // Deletes all cards belonging to a deck; used when replacing deck contents on update
    @Modifying
    @Query("DELETE FROM DeckCard dc WHERE dc.deck = :deck")
    void deleteAllByDeck(@Param("deck") Deck deck);

    // Total number of cards (sum of quantities); used by DeckValidatorService
    @Query("SELECT COALESCE(SUM(dc.quantity), 0) FROM DeckCard dc WHERE dc.deck.id = :deckId")
    int sumQuantityByDeckId(@Param("deckId") Long deckId);

    // Number of copies of a specific card in a deck; used by DeckValidatorService to enforce the 4-copy limit
    @Query("SELECT COALESCE(SUM(dc.quantity), 0) FROM DeckCard dc " +
            "WHERE dc.deck.id = :deckId AND dc.card.apiId = :apiId")
    int countCopiesByDeckIdAndCardApiId(@Param("deckId") Long deckId,
                                        @Param("apiId") String apiId);
}
