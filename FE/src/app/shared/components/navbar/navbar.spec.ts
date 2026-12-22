import { TestBed } from '@angular/core/testing';
import { NavbarComponent } from './navbar';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { LOBBY_TRANSPORT } from '../../../features/lobby/models/lobby.transport';
import { GameStateService } from '../../../features/game/services/game-state.service';
import { ActionService } from '../../../core/services/action.service';
import { WebsocketService } from '../../../core/services/websocket.service';
import { TranslationService } from '../../../core/services/translation.service';
import { signal } from '@angular/core';
import { of } from 'rxjs';

describe('NavbarComponent', () => {
  let mockAuthService: any;
  let mockLobbyService: any;
  let mockRouter: any;
  let mockGameStateService: any;
  let mockActionService: any;
  let mockWebsocketService: any;
  let mockTranslationService: any;

  beforeEach(async () => {
    mockAuthService = {
      currentPlayer: signal({ userId: 1, username: 'test', email: 'test@example.com' }),
      logout: jasmine.createSpy('logout')
    };

    mockLobbyService = {
      leaveRoom: jasmine.createSpy('leaveRoom').and.returnValue(Promise.resolve())
    };

    mockRouter = {
      events: of(),
      url: '/dashboard',
      navigate: jasmine.createSpy('navigate')
    };

    mockGameStateService = {
      gameState: signal({ status: 'ACTIVE' }),
      myPlayerId: () => 'player-1'
    };

    mockActionService = {
      dispatch: jasmine.createSpy('dispatch')
    };

    mockWebsocketService = {
      isConnected: () => true
    };

    mockTranslationService = {
      currentLang: signal('en'),
      setLanguage: jasmine.createSpy('setLanguage').and.returnValue(Promise.resolve()),
      translate: (key: string) => key
    };

    await TestBed.configureTestingModule({
      imports: [NavbarComponent],
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: LOBBY_TRANSPORT, useValue: mockLobbyService },
        { provide: Router, useValue: mockRouter },
        { provide: GameStateService, useValue: mockGameStateService },
        { provide: ActionService, useValue: mockActionService },
        { provide: WebsocketService, useValue: mockWebsocketService },
        { provide: TranslationService, useValue: mockTranslationService }
      ]
    }).compileComponents();
  });

  it('should create the component', () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;
    expect(component).toBeTruthy();
  });

  it('should detect when not in game', () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;
    expect(component.isInGame()).toBeFalse();
  });

  it('should navigate to lobby on exit click if not in game', () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;
    component.onExitClick();
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/lobby']);
  });

  it('should trigger confirm modals on exit click if in game', async () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;
    
    // Simulate being in-game by overriding URL computed value locally
    Object.defineProperty(component, 'currentUrl', {
      value: signal('/game/123')
    });
    
    expect(component.isInGame()).toBeTrue();
    
    component.onExitClick();
    expect(component.isConfirmModal1Open()).toBeTrue();
    expect(component.isConfirmModal2Open()).toBeFalse();

    component.confirmExit1();
    expect(component.isConfirmModal1Open()).toBeFalse();
    expect(component.isConfirmModal2Open()).toBeTrue();

    await component.confirmExit2();
    expect(component.isConfirmModal2Open()).toBeFalse();
    expect(mockActionService.dispatch).toHaveBeenCalledWith('123', {
      type: 'SURRENDER',
      playerId: 'player-1'
    });
    expect(mockLobbyService.leaveRoom).toHaveBeenCalledWith('123');
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/lobby']);
  });

  it('should return to lobby without surrendering on back-to-lobby click in game', async () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;

    Object.defineProperty(component, 'currentUrl', {
      value: signal('/game/123')
    });

    await component.onBackToLobbyClick();

    expect(component.isConfirmModal1Open()).toBeFalse();
    expect(component.isConfirmModal2Open()).toBeFalse();
    expect(mockActionService.dispatch).not.toHaveBeenCalled();
    expect(mockLobbyService.leaveRoom).toHaveBeenCalledWith('123');
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/lobby']);
  });

  it('should strip query parameters and hash fragments when extracting matchId on back-to-lobby click', async () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;

    Object.defineProperty(component, 'currentUrl', {
      value: signal('/game/123?reconnect=true#board')
    });

    await component.onBackToLobbyClick();

    expect(mockLobbyService.leaveRoom).toHaveBeenCalledWith('123');
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/lobby']);
  });

  it('should still navigate to lobby if leaveRoom rejects on back-to-lobby click', async () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;
    mockLobbyService.leaveRoom.and.returnValue(Promise.reject(new Error('network error')));

    Object.defineProperty(component, 'currentUrl', {
      value: signal('/game/123')
    });

    await component.onBackToLobbyClick();

    expect(mockActionService.dispatch).not.toHaveBeenCalled();
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/lobby']);
  });

  it('should require double confirmation to logout and redirect to home', () => {
    const fixture = TestBed.createComponent(NavbarComponent);
    const component = fixture.componentInstance;

    expect(component.isLogoutConfirm1Open()).toBeFalse();
    expect(component.isLogoutConfirm2Open()).toBeFalse();

    // Trigger logout click (opens first confirmation modal)
    component.onLogoutClick();
    expect(component.isLogoutConfirm1Open()).toBeTrue();
    expect(component.isLogoutConfirm2Open()).toBeFalse();
    expect(mockAuthService.logout).not.toHaveBeenCalled();

    // Confirm first modal (closes first, opens second)
    component.confirmLogout1();
    expect(component.isLogoutConfirm1Open()).toBeFalse();
    expect(component.isLogoutConfirm2Open()).toBeTrue();
    expect(mockAuthService.logout).not.toHaveBeenCalled();

    // Confirm second modal (closes second, performs logout, redirects)
    component.confirmLogout2();
    expect(component.isLogoutConfirm2Open()).toBeFalse();
    expect(mockAuthService.logout).toHaveBeenCalled();
    expect(mockRouter.navigate).toHaveBeenCalledWith(['/home']);
  });
});
