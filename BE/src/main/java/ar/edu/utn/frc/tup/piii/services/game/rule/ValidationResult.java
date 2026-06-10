package ar.edu.utn.frc.tup.piii.services.game.rule;

public record ValidationResult(boolean valid, RuleViolation errorCode, String message) {

    public static ValidationResult ok() {
        return new ValidationResult(true, null, null);
    }

    public static ValidationResult fail(RuleViolation errorCode, String message) {
        return new ValidationResult(false, errorCode, message);
    }
}
