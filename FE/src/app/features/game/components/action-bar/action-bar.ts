import { ChangeDetectionStrategy, Component, computed, inject, signal, output, input } from '@angular/core';
import { Router } from '@angular/router';
import { GameStateService } from '../../services/game-state.service';
import { TurnPhase } from '../../models/game.model';
import { ActionService } from '../../../../core/services/action.service';
import { WebsocketService } from '../../../../core/services/websocket.service';
import { AlertService } from '../../../../core/services/alert.service';
import { NgClass } from '@angular/common';

@Component({
  selector: 'app-action-bar',
  standalone: true,
  imports: [NgClass],
  templateUrl: './action-bar.html',
  styleUrl: './action-bar.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActionBarComponent {
  readonly gameStateService = inject(GameStateService);

  // Derived reactive signals
  readonly gameState = this.gameStateService.gameState;
  readonly isMyTurn = this.gameStateService.isMyTurn;
  readonly currentPhase = this.gameStateService.currentPhase;
  readonly setupStep = this.gameStateService.setupStep;

  // Log and Chat panel states (inputs)
  readonly isLogOpen = input<boolean>(false);
  readonly isChatOpen = input<boolean>(false);
  readonly hasUnreadMessages = input<boolean>(false);

  // Log and Chat output events
  readonly toggleLog = output<void>();
  readonly toggleChat = output<void>();

  // Retreat output event
  readonly openRetreat = output<any[]>();

  // Attack selection output event (emitted when there's more than one attack to choose from)
  readonly openAttackSelection = output<{ index: number; name: string; damage: string; cost: string[] }[]>();

  // Forced-switch target selection output event (emitted when the single available attack requires choosing an opponent's Benched Pokémon)
  readonly openSwitchTargetSelection = output<number>();

  // Ability selection output event
  readonly openAbilitySelection = output<{ pokemonId: string; abilityIndex: number; abilityName: string }>();

  // Attacks whose effect requires choosing one of the opponent's Benched Pokémon
  private readonly ATTACKS_REQUIRING_SWITCH_TARGET = new Set(['Luring Glow']);

  // Time formatting: mm:ss
  readonly formattedTime = computed(() => {
    const time = this.gameState().timeRemaining;
    const mins = Math.floor(time / 60);
    const secs = time % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  });
}
