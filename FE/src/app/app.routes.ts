import { Routes } from '@angular/router';
import { HomePage } from './features/home/pages/home-page/home-page';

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
    path: 'pokedex',
    loadComponent: () => import('./features/pokedex/pages/pokedex-page/pokedex-page').then(m => m.PokedexPage)
  },

  {
    path: '**',
    loadComponent: () => import('./features/home/pages/not-found-page/not-found-page').then(m => m.NotFoundPage)
  }
];
