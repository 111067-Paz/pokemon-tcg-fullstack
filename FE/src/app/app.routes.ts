import { Routes } from '@angular/router';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';
import { LobbyPage } from './features/lobby/pages/lobby-page/lobby-page';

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
    path: '**',
    redirectTo: ''
  }
];
