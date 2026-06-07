import { Routes } from '@angular/router';
import { HomePage } from './features/home/pages/home-page/home-page';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';
import { NotFoundPage } from './features/home/pages/not-found-page/not-found-page';

export const routes: Routes = [
  {
    path: '',
    component: HomePage
  },
  {
    path: 'pokedex',
    component: PokedexPage
    // canActivate: [authGuard]
  },
  {
    path: 'board',
    loadComponent: () => import('./features/game/pages/board/board-page').then(m => m.BoardPage)
  },
  {
    path: '**',
    component: NotFoundPage
  }
];
