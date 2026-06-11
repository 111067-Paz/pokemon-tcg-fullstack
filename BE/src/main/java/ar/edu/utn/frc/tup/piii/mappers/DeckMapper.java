package ar.edu.utn.frc.tup.piii.mappers;


import ar.edu.utn.frc.tup.piii.dtos.response.DeckCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeckMapper {

    public DeckCardDTO toCardDTO(DeckCard dc) {
        Card card = dc.getCard();
        String cardApiId = dc.getCardApiId();
        String cardName;
        String imageUrlSmall;
        CardSupertype supertype;
        List<String> subtypes;

        if (card != null) {
            cardName = card.getName();
            imageUrlSmall = card.getImageUrlSmall();
            supertype = card.getSupertype();
            subtypes = card.getSubtypes();
        } else {
            cardName = cardApiId;
            imageUrlSmall = null;
            supertype = null;
            subtypes = null;
        }

        return new DeckCardDTO(
                dc.getId(),
                cardApiId,
                cardName,
                imageUrlSmall,
                supertype,
                subtypes,
                dc.getQuantity()
        );
    }

    public DeckResponse toResponse(Deck deck) {
        List<DeckCardDTO> cards = deck.getCards().stream()
                .map(this::toCardDTO)
                .toList();

        return new DeckResponse(
                deck.getId(),
                deck.getName(),
                deck.getDescription(),
                deck.getOwner().getId(),
                deck.getOwner().getUsername(),
                deck.totalCards(),
                deck.isValid(),
                cards,
                deck.getCreatedAt(),
                deck.getUpdatedAt()
        );
    }

    public DeckSummaryDTO toSummary(Deck deck) {
        return new DeckSummaryDTO(
                deck.getId(),
                deck.getName(),
                deck.getDescription(),
                deck.totalCards(),
                deck.isValid(),
                deck.getCreatedAt()
        );
    }
}
