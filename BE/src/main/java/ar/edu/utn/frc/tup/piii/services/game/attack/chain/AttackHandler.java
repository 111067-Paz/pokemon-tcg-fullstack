package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;

public abstract class AttackHandler {
    protected AttackHandler nextHandler;

    public void setNextHandler(AttackHandler nextHandler) {
        this.nextHandler = nextHandler;
    }

    public abstract void process(AttackContext context);

    protected void handleNext(AttackContext context) {
        if (nextHandler != null && !context.isTurnEnded()) {
            nextHandler.process(context);
        }
    }
}

