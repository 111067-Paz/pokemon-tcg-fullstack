import { Routes } from '@angular/router';
import { HomePage } from './features/home/pages/home-page/home-page';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';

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
    path: '**',
    redirectTo: ''
  }
];
