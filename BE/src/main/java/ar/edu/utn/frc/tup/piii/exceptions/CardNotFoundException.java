package ar.edu.utn.frc.tup.piii.exceptions;

public class CardNotFoundException extends RuntimeException {
    public CardNotFoundException(String apiId) {
        super("Card not found with apiId: " + apiId);
    }
}
