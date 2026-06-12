import { Injectable, signal } from '@angular/core';

export interface AvatarInfo {
  id: string;
  name: string;
  path: string;
}

@Injectable({
  providedIn: 'root'
})
export class AvatarService {
  private readonly storageKey = 'pokemon_tcg_avatar';

  readonly avatars: AvatarInfo[] = [
    { id: 'gengar', name: 'Gengar', path: '/gengar_avatar.png' },
    { id: 'charizard', name: 'Charizard', path: '/charizard_avatar.png' },
    { id: 'trainer', name: 'Retro Trainer', path: '/trainer_avatar.png' },
    { id: 'pokeball', name: 'Pokéball', path: '/pokeball_logo.png' },
    { id: 'pikachu', name: 'Pikachu', path: '/pikachu.png' },
    { id: 'venusaur', name: 'Venusaur', path: '/venusaur.png' },
    { id: 'xerneas', name: 'Xerneas', path: '/xerneas.png' },
    { id: 'yveltal', name: 'Yveltal', path: '/yveltal.png' }
  ];

  private readonly selectedAvatarSignal = signal<string>(this.loadSelectedAvatar());

  readonly selectedAvatar = this.selectedAvatarSignal.asReadonly();

  setAvatar(path: string): void {
    localStorage.setItem(this.storageKey, path);
    this.selectedAvatarSignal.set(path);
  }

  private loadSelectedAvatar(): string {
    return localStorage.getItem(this.storageKey) || '/pokeball_logo.png';
  }
}
