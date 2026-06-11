package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Se lanza cuando se intenta operar sobre una carta que no existe en el mazo indicado.
 * Usada en DeckService.removeCard().
 */
public class CardNotInDeckException extends RuntimeException {
    public CardNotInDeckException(String cardApiId, Long deckId) {
        super("La carta '" + cardApiId + "' no se encuentra en el mazo con id: " + deckId);
    }
}
