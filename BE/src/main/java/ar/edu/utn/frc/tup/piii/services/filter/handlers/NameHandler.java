package ar.edu.utn.frc.tup.piii.services.filter.handlers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.filter.CardQueryHandler;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
public class NameHandler implements CardQueryHandler {

    private final CardRepository cardRepository;

    public NameHandler(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    @Override
    public boolean canHandle(CardSearchRequest request) {
        return request != null
            && request.getName() != null
            && !request.getName().isBlank();
    }

    @Override
    public List<Card> execute(CardSearchRequest request) {
        return cardRepository.findByNameContainingIgnoreCase(request.getName());
    }
}
