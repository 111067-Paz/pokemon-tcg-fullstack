package ar.edu.utn.frc.tup.piii.services.filter.handlers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.filter.CardQueryHandler;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(3)
public class SupertypeHandler implements CardQueryHandler {

    private final CardRepository cardRepository;

    public SupertypeHandler(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    @Override
    public boolean canHandle(CardSearchRequest request) {
        return request != null && request.getSupertype() != null;
    }

    @Override
    public List<Card> execute(CardSearchRequest request) {
        return cardRepository.findBySupertype(request.getSupertype());
    }
}
