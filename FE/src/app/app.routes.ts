import { Routes } from '@angular/router';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';
import { LobbyPage } from './features/lobby/pages/lobby-page/lobby-page';
import { GamePage } from './features/game/pages/game-page/game-page';

export const routes: Routes = [
  {
    path: '',
    component: PokedexPage
  },
  {
    path: 'lobby',
    component: LobbyPage
  },
  {
    path: 'game/:matchId',
    component: GamePage
  },
  {
    path: '**',
    redirectTo: ''
  }
];
