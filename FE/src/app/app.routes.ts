import { Routes } from '@angular/router';
import { PokedexPage } from './features/pokedex/pages/pokedex-page/pokedex-page';
import { LoginComponent } from './features/auth/pages/login/login';
import { DeckListComponent } from './features/deck-builder/pages/deck-list/deck-list';
import { DeckBuilderComponent } from './features/deck-builder/pages/deck-builder/deck-builder';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    component: LoginComponent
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
    component: PokedexPage,
    canActivate: [authGuard]
  },
  {
    path: '',
    redirectTo: 'decks',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'decks'
  }
];
