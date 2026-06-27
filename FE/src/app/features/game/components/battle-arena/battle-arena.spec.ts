import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BattleArenaComponent } from './battle-arena';
import { GameStateService } from '../../services/game-state.service';
import { ActionService } from '../../../../core/services/action.service';
import { AlertService } from '../../../../core/services/alert.service';
import { WebsocketService } from '../../../../core/services/websocket.service';
import { signal } from '@angular/core';
import { CardDTO, PokemonState } from '../../models/game.model';

describe('BattleArenaComponent', () => {
  let component: BattleArenaComponent;
  let fixture: ComponentFixture<BattleArenaComponent>;
  let mockGameStateService: any;
  let mockActionService: any;
  let mockAlertService: any;
  let mockWebsocketService: any;

  const mockBasicPokemon: CardDTO = {
    id: 'card-pikachu',
    name: 'Pikachu',
    supertype: 'Pokémon',
    subtypes: ['Basic'],
    hp: '60',
    imageUrl: '',
    imageUrlSmall: '',
    imageUrlHiRes: ''
  };

  const mockEvolutionPokemon: CardDTO = {
    id: 'card-raichu',
    name: 'Raichu',
    supertype: 'Pokémon',
    subtypes: ['Stage 1'],
    hp: '90',
    evolvesFrom: 'Pikachu',
    imageUrl: '',
    imageUrlSmall: '',
    imageUrlHiRes: ''
  };

  const mockEnergyCard: CardDTO = {
    id: 'card-energy',
    name: 'Lightning Energy',
    supertype: 'Energy',
    subtypes: ['Basic'],
    imageUrl: '',
    imageUrlSmall: '',
    imageUrlHiRes: ''
  };

  const mockTrainerCard: CardDTO = {
    id: 'card-item',
    name: 'Roller Skates',
    supertype: 'Trainer',
    subtypes: ['Item'],
    imageUrl: '',
    imageUrlSmall: '',
    imageUrlHiRes: ''
  };

  const mockActiveState: PokemonState = {
    uuid: 'active-uuid',
    card: mockBasicPokemon,
    damageCounters: 0,
    specialConditions: [],
    attachedEnergies: [],
    isRevealed: true
  };

  const mockBenchState: PokemonState = {
    uuid: 'bench-uuid',
    card: mockBasicPokemon,
    damageCounters: 1,
    specialConditions: [],
    attachedEnergies: [],
    isRevealed: true
  };

  beforeEach(async () => {
    mockGameStateService = {
      gameState: signal({
        matchId: 'match-123',
        status: 'ACTIVE',
        player: {
          id: 'player-1',
          name: 'Player 1',
          hand: [mockBasicPokemon, mockEnergyCard, mockTrainerCard, mockEvolutionPokemon],
          bench: [mockBenchState, null, null, null, null],
          active: mockActiveState,
          prizes: [],
          discardPile: []
        },
        opponent: {
          id: 'player-2',
          name: 'Player 2',
          handCount: 0,
          bench: [null, null, null, null, null],
          active: null,
          prizesCount: 6,
          deckCount: 60,
          discardPile: []
        },
        turnFlags: {
          canAttachEnergy: true,
          canPlayTrainer: true,
          canEvolvePokemon: true
        }
      }),
      isMyTurn: signal(true),
      currentPhase: signal('MAIN')
    };

    mockActionService = {
      dispatch: jasmine.createSpy('dispatch')
    };

    mockAlertService = {
      showWarning: jasmine.createSpy('showWarning'),
      showInfo: jasmine.createSpy('showInfo')
    };

    mockWebsocketService = {
      isConnected: signal(true)
    };

    await TestBed.configureTestingModule({
      imports: [BattleArenaComponent],
      providers: [
        { provide: GameStateService, useValue: mockGameStateService },
        { provide: ActionService, useValue: mockActionService },
        { provide: AlertService, useValue: mockAlertService },
        { provide: WebsocketService, useValue: mockWebsocketService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(BattleArenaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the component', () => {
    expect(component).toBeTruthy();
  });

  it('should set draggedCard signal when starting drag', () => {
    const mockDragEvent = new DragEvent('dragstart', {
      dataTransfer: new DataTransfer()
    });
    spyOn(mockDragEvent, 'preventDefault');

    component.onDragStart(mockDragEvent, mockBasicPokemon);
    expect(component.draggedCard()).toEqual(mockBasicPokemon);
  });

  it('should reset signals on dragend', () => {
    component.draggedCard.set(mockBasicPokemon);
    component.hoveredSlotIndex.set(2);
    component.isHoveredActive.set(true);
    component.isHoveredBoard.set(true);

    component.onDragEnd();

    expect(component.draggedCard()).toBeNull();
    expect(component.hoveredSlotIndex()).toBeNull();
    expect(component.isHoveredActive()).toBeFalse();
    expect(component.isHoveredBoard()).toBeFalse();
  });

  it('should dispatch PLAY_BASIC_POKEMON when dropping basic pokemon on empty bench slot', () => {
    component.draggedCard.set(mockBasicPokemon);

    const mockDropEvent = new DragEvent('drop');
    component.onDropBench(mockDropEvent, 1); // slot 1 is empty in our mock state

    expect(mockActionService.dispatch).toHaveBeenCalledWith('match-123', {
      type: 'PLAY_BASIC_POKEMON',
      playerId: 'player-1',
      pokemonCardId: 'card-pikachu'
    });
  });

  it('should dispatch ATTACH_ENERGY when dropping energy on active pokemon', () => {
    component.draggedCard.set(mockEnergyCard);

    const mockDropEvent = new DragEvent('drop');
    component.onDropActive(mockDropEvent);

    expect(mockActionService.dispatch).toHaveBeenCalledWith('match-123', {
      type: 'ATTACH_ENERGY',
      playerId: 'player-1',
      pokemonId: 'active-uuid',
      energyCardId: 'card-energy'
    });
  });

  it('should dispatch EVOLVE_POKEMON when dropping valid evolution on active pokemon', () => {
    component.draggedCard.set(mockEvolutionPokemon);

    const mockDropEvent = new DragEvent('drop');
    component.onDropActive(mockDropEvent);

    expect(mockActionService.dispatch).toHaveBeenCalledWith('match-123', {
      type: 'EVOLVE_POKEMON',
      playerId: 'player-1',
      pokemonInPlayId: 'active-uuid',
      evolutionCardId: 'card-raichu'
    });
  });

  it('should show warning when dropping invalid evolution on active pokemon', () => {
    const invalidEvolution: CardDTO = {
      ...mockEvolutionPokemon,
      evolvesFrom: 'Bulbasaur'
    };
    component.draggedCard.set(invalidEvolution);

    const mockDropEvent = new DragEvent('drop');
    component.onDropActive(mockDropEvent);

    expect(mockActionService.dispatch).not.toHaveBeenCalled();
    expect(mockAlertService.showWarning).toHaveBeenCalledWith(
      'This Pokémon evolves from Bulbasaur, not from Pikachu.',
      'INVALID EVOLUTION'
    );
  });

  it('should dispatch PLAY_ITEM when dropping item on board', () => {
    component.draggedCard.set(mockTrainerCard);

    const mockDropEvent = new DragEvent('drop');
    component.onDropBoard(mockDropEvent);

    expect(mockActionService.dispatch).toHaveBeenCalledWith('match-123', {
      type: 'PLAY_ITEM',
      playerId: 'player-1',
      itemCardId: 'card-item',
      targetPokemonId: undefined
    });
  });
});
