package ar.edu.utn.frc.tup.piii.mapper;


import ar.edu.utn.frc.tup.piii.dtos.response.DeckCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeckMapper {

    public DeckCardDTO toCardDTO(DeckCard dc) {
        return new DeckCardDTO(
                dc.getId(),
                dc.getCard() != null ? dc.getCard().getApiId() : dc.getCardApiId(),
                dc.getCardName(),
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
