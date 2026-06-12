import { TestBed } from '@angular/core/testing';
import { HeaderComponent } from './header';
import { AuthService } from '../../../core/services/auth.service';
import { LobbyMockService } from '../../../features/lobby/data-access/lobby-mock.service';
import { AvatarService } from '../../../core/services/avatar.service';
import { Router } from '@angular/router';
import { signal } from '@angular/core';
import { of } from 'rxjs';

describe('HeaderComponent', () => {
  let mockAuthService: any;
  let mockLobbyService: any;
  let mockRouter: any;
  let mockAvatarService: any;

  beforeEach(async () => {
    mockAuthService = {
      currentPlayer: signal({ userId: 1, username: 'testuser', email: 'test@example.com' })
    };

    mockLobbyService = {
      connectionState$: of({ status: 'connected' })
    };

    mockRouter = {
      events: of(),
      url: '/dashboard'
    };

    mockAvatarService = {
      selectedAvatar: signal('/pokeball_logo.png'),
      avatars: [
        { id: 'gengar', name: 'Gengar', path: '/gengar_avatar.png' },
        { id: 'charizard', name: 'Charizard', path: '/charizard_avatar.png' }
      ],
      setAvatar: jasmine.createSpy('setAvatar').and.callFake((path: string) => {
        mockAvatarService.selectedAvatar.set(path);
      })
    };

    await TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: LobbyMockService, useValue: mockLobbyService },
        { provide: Router, useValue: mockRouter },
        { provide: AvatarService, useValue: mockAvatarService }
      ]
    }).compileComponents();
  });

  it('should create the component', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;
    expect(component).toBeTruthy();
  });

  it('should compute page titles based on active route', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;

    // Test dashboard route
    expect(component.pageTitle()).toBe('Dashboard');

    // Override route URL locally to test other computed branches
    Object.defineProperty(component, 'currentUrl', {
      value: signal('/pokedex')
    });
    expect(component.pageTitle()).toBe('Pokédex');

    Object.defineProperty(component, 'currentUrl', {
      value: signal('/decks')
    });
    expect(component.pageTitle()).toBe('Decks');

    Object.defineProperty(component, 'currentUrl', {
      value: signal('/decks/123')
    });
    expect(component.pageTitle()).toBe('Deck Builder');

    Object.defineProperty(component, 'currentUrl', {
      value: signal('/lobby')
    });
    expect(component.pageTitle()).toBe('Lobby');
  });

  it('should resolve computed trainer rank', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;
    expect(component.trainerRank()).toBeDefined();
    expect(typeof component.trainerRank()).toBe('string');
  });

  it('should handle avatar selection modal flows', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;

    expect(component.isAvatarModalOpen()).toBeFalse();

    // Open modal
    component.openAvatarModal();
    expect(component.isAvatarModalOpen()).toBeTrue();

    // Close modal
    component.closeAvatarModal();
    expect(component.isAvatarModalOpen()).toBeFalse();

    // Select avatar
    component.openAvatarModal();
    component.selectAvatar('/gengar_avatar.png');
    expect(mockAvatarService.setAvatar).toHaveBeenCalledWith('/gengar_avatar.png');
    expect(component.isAvatarModalOpen()).toBeFalse();
  });
});
