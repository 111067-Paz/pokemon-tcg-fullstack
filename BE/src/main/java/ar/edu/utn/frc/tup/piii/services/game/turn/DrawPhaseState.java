package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;

public class DrawPhaseState implements TurnPhaseState {

    @Override
    public void onEnter(GameState state) {
        Long activePlayerId = state.getActivePlayerId();
        if (activePlayerId != null) {
            PlayerState activePlayer = state.getPlayer1State().getUserId().equals(activePlayerId) ? state.getPlayer1State() : state.getPlayer2State();
            // Actually new PlayerState doesn't have drawCard() so let's just make sure we don't call it if it doesn't exist, wait, the file states `drawCard()` wasn't added effectively since I added it to the old model!
            if (!activePlayer.getDeck().isEmpty()) {
                activePlayer.getHand().add(activePlayer.getDeck().poll());
            }
        }
    }

    @Override
    public TurnPhaseState nextPhase() {
        // La siguiente fase es la fase principal.
        return new MainPhaseState();
    }

    @Override
    public String getPhaseName() {
        return "DRAW_PHASE";
    }
}
