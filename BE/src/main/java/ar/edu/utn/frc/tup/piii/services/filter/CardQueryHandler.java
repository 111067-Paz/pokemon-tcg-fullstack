package ar.edu.utn.frc.tup.piii.services.filter;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;

import java.util.List;

/**
 * Strategy contract for card search queries.
 */
public interface CardQueryHandler {

    boolean canHandle(CardSearchRequest request);

    List<Card> execute(CardSearchRequest request);
}
