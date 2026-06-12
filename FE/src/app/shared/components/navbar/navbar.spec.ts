import { TestBed } from '@angular/core/testing';
import { NavbarComponent } from './navbar';
import { AuthService } from '../../../core/services/auth.service';
import { LobbyMockService } from '../../../features/lobby/data-access/lobby-mock.service';
import { Router } from '@angular/router';
import { signal } from '@angular/core';
import { of } from 'rxjs';

describe('NavbarComponent', () => {
  let mockAuthService: any;
  let mockLobbyService: any;
  let mockRouter: any;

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

    await TestBed.configureTestingModule({
      imports: [NavbarComponent],
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: LobbyMockService, useValue: mockLobbyService },
        { provide: Router, useValue: mockRouter }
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
