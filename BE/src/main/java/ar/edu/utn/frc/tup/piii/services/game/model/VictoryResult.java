package ar.edu.utn.frc.tup.piii.services.game.model;

import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class VictoryResult {
    private final Long winnerId;
    private final VictoryType victoryType;
}

