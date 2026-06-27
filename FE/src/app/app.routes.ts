import { Routes } from '@angular/router';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';
import { LobbyPage } from './features/lobby/pages/lobby-page/lobby-page';
import { LoginComponent } from './features/auth/pages/login/login';
import { DeckListComponent } from './features/deck-builder/pages/deck-list/deck-list';
import { DeckBuilderComponent } from './features/deck-builder/pages/deck-builder/deck-builder';
import { HomePage } from './features/home/pages/home-page/home-page';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: '/home',
    pathMatch: 'full'
  },
  {
    path: 'home',
    component: HomePage
  },
  {
    path: 'login',
    component: LoginComponent

  },
  {
    path: 'dashboard',
    loadComponent: () => import('./features/dashboard/pages/dashboard-page/dashboard-page').then(m => m.DashboardPageComponent),
    canActivate: [authGuard]
  },
  {
    path: 'stats',
    loadComponent: () => import('./features/stats/pages/stats-page/stats-page').then(m => m.StatsPage),
    canActivate: [authGuard]
  },
  {
    path: 'decks',
    component: DeckListComponent,
    canActivate: [authGuard]
  },
  {
    path: 'decks/:id',
    component: DeckBuilderComponent,
    canActivate: [authGuard]
  },
  {
    path: 'pokedex',
    loadComponent: () => import('./features/pokedex/pages/pokedex-page/pokedex-page').then(m => m.PokedexPage),
    canActivate: [authGuard]
  },
  {
    path: 'lobby',
    component: LobbyPage,
    canActivate: [authGuard]
  },
  {
    path: 'game/:matchId',
    loadComponent: () => import('./features/game/pages/board/board-page').then(m => m.BoardPage),
    canActivate: [authGuard]
  },
  // {
  //   path: 'effects-demo',
  //   loadComponent: () => import('./features/game/pages/effects-demo/effects-demo').then(m => m.EffectsDemoPage)
  // },
  {
    path: '**',
    loadComponent: () => import('./features/home/pages/not-found-page/not-found-page').then(m => m.NotFoundPage)
  }
];
