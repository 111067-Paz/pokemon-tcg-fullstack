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
  imports: [NgClass],
  templateUrl: './action-bar.html',
  styleUrl: './action-bar.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActionBarComponent {
  private readonly router = inject(Router);
  readonly gameStateService = inject(GameStateService);
  private readonly wsService = inject(WebsocketService);
  private readonly actionService = inject(ActionService);
  private readonly alertService = inject(AlertService);

  // Derived reactive signals
  readonly gameState = this.gameStateService.gameState;
  readonly isMyTurn = this.gameStateService.isMyTurn;
  readonly currentPhase = this.gameStateService.currentPhase;
  readonly setupStep = this.gameStateService.setupStep;

  // Log and Chat panel states (inputs)
  readonly isLogOpen = input<boolean>(false);
  readonly isChatOpen = input<boolean>(false);

  // Log and Chat output events
  readonly toggleLog = output<void>();
  readonly toggleChat = output<void>();

  // Retreat output event
  readonly openRetreat = output<any[]>();

  // Attack selection output event (emitted when there's more than one attack to choose from)
  readonly openAttackSelection = output<{ index: number; name: string; damage: string; cost: string }[]>();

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

  // Name of the active Pokémon's Ability, used as the button label (empty if it has none)
  readonly activeAbilityName = computed(() => {
    const abilities = this.gameState().player.active?.card.abilities;
    return abilities && abilities.length > 0 ? abilities[0].name : '';
  });

  // Bridge methods delegating to GameStateService or dispatching to backend
  drawCard(): void {
    if (this.wsService.isConnected()) {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'DRAW_CARD',
        playerId: this.gameState().player.id
      });
    } else {
      this.gameStateService.executeDrawCard();
    }
  }

  attachEnergy(): void {
    if (this.wsService.isConnected()) {
      const energyCard = this.gameState().player.hand.find(c => c.supertype === 'Energy');
      const active = this.gameState().player.active;
      if (energyCard && active) {
        this.actionService.dispatch(this.gameState().matchId, {
          type: 'ATTACH_ENERGY',
          playerId: this.gameState().player.id,
          pokemonId: active.uuid,
          energyCardId: energyCard.id
        });
      } else {
        this.alertService.showWarning('No energy card in hand or no active Pokémon.', 'ENERGY ATTACHMENT');
      }
    } else {
      this.gameStateService.executeAttachEnergy();
    }
  }

  useAbility(): void {
    const active = this.gameState().player.active;
    if (!active || !active.card.abilities || active.card.abilities.length === 0) {
      return;
    }

    const ability = active.card.abilities[0];

    if (this.wsService.isConnected()) {
      this.openAbilitySelection.emit({
        pokemonId: active.uuid,
        abilityIndex: 0,
        abilityName: ability.name
      });
    } else {
      this.alertService.showInfo('Las habilidades no están disponibles en modo offline (mock).', 'USE ABILITY');
    }
  }

  retreat(): void {
    if (this.wsService.isConnected()) {
      const bench = this.gameState().player.bench.filter(p => p !== null);
      if (bench.length === 0) {
        this.alertService.showWarning('You do not have any Pokémon on the Bench to retreat.', 'RETREAT FAILED');
        return;
      }

      if (bench.length === 1) {
        this.selectRetreatTarget(bench[0]);
      } else {
        // Emit output event to open the modal in the parent component
        this.openRetreat.emit(bench);
      }
    } else {
      this.gameStateService.executeRetreat();
    }
  }

  selectRetreatTarget(target: any): void {
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'RETREAT',
      playerId: this.gameState().player.id,
      replacementPokemonId: target.uuid
    });
  }

  attack(): void {
    const active = this.gameState().player.active;
    if (!active || !active.card || !active.card.attacks || active.card.attacks.length === 0) {
      this.alertService.showWarning('Tu Pokémon Activo no tiene ataques disponibles.', 'SIN ATAQUES');
      return;
    }

    const attacks = active.card.attacks;

    if (this.wsService.isConnected()) {
      if (attacks.length > 1) {
        const options = attacks.map((a: any, idx: number) => ({
          index: idx,
          name: a.name,
          damage: String(a.baseDamage ?? 0),
          cost: (a.energyCost ?? []).join(', ')
        }));
        this.openAttackSelection.emit(options);
        return;
      }

      if (this.ATTACKS_REQUIRING_SWITCH_TARGET.has(attacks[0].name)) {
        this.openSwitchTargetSelection.emit(0);
        return;
      }

      this.actionService.dispatch(this.gameState().matchId, {
        type: 'DECLARE_ATTACK',
        playerId: this.gameState().player.id,
        attackIndex: 0
      });
    } else {
      this.gameStateService.executeAttack();
    }
  }

  nextPhase(): void {
    this.gameStateService.nextPhase();
  }

  endTurn(): void {
    if (this.wsService.isConnected()) {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'END_TURN',
        playerId: this.gameState().player.id
      });
    } else {
      this.gameStateService.switchTurn();
    }
  }
}
