package ar.edu.utn.frc.tup.piii.services.game.engine.context;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AttackResult {
    private final AttackContext context;
    private final boolean isAttackerWinner;
    private final boolean isDefenderWinner;
}

