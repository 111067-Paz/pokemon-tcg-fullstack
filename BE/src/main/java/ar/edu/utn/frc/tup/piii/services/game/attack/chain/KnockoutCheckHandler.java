package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KnockoutCheckHandler extends AttackHandler {
    private final KnockoutService knockoutService;

    @Override
    public void process(AttackContext context) {
        knockoutService.checkAndProcessKnockouts(context.getGameState());
        handleNext(context);
    }
}

