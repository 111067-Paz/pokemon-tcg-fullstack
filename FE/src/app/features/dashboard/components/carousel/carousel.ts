import { Component, computed, signal, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';

export interface CarouselItem {
  id: string;
  title: string;
  subtitle: string;
  icon: string;
  route: string;
  colorClass: string;
  shadowClass: string;
  imageUrl: string;
}

@Component({
  selector: 'app-carousel',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './carousel.html',
  styleUrls: ['./carousel.css']
})
export class CarouselComponent {
  private readonly router = inject(Router);

  // Data
  readonly items = signal<CarouselItem[]>([
    {
      id: 'pokedex',
      title: 'Pokédex',
      subtitle: 'Explore the XY1 card catalog',
      icon: '📖',
      route: '/pokedex',
      colorClass: 'text-neon-emerald',
      shadowClass: 'shadow-emerald-glow',
      imageUrl: 'assets/pokedex-bg.jpg'
    },
    {
      id: 'play',
      title: 'Play Match',
      subtitle: 'Join the arena and battle',
      icon: '⚔️',
      route: '/lobby',
      colorClass: 'text-cyber-indigo',
      shadowClass: 'shadow-indigo-glow',
      imageUrl: 'assets/arena-bg.jpg'
    },
    {
      id: 'decks',
      title: 'My Decks',
      subtitle: 'Build and manage your decks',
      icon: '🃏',
      route: '/decks',
      colorClass: 'text-electric-purple',
      shadowClass: 'shadow-purple-glow',
      imageUrl: 'assets/decks-bg.jpg'
    }
  ]);

  // State
  readonly activeIndex = signal(1); // Default to center (Play Match)

  // Methods
  next(): void {
    this.activeIndex.update(index => 
      index === this.items().length - 1 ? 0 : index + 1
    );
  }

  prev(): void {
    this.activeIndex.update(index => 
      index === 0 ? this.items().length - 1 : index - 1
    );
  }

  select(index: number): void {
    if (this.activeIndex() === index) {
      // If clicking the active card, navigate to the route
      this.router.navigate([this.items()[index].route]);
    } else {
      // Otherwise, bring it to the front
      this.activeIndex.set(index);
    }
  }

  handleKeydown(event: KeyboardEvent): void {
    if (event.key === 'ArrowRight') {
      this.next();
    } else if (event.key === 'ArrowLeft') {
      this.prev();
    }
  }

  // 3D Math Logic
  getTransform(index: number): string {
    const active = this.activeIndex();
    const length = this.items().length;
    
    // Distancia relativa (-1, 0, 1)
    let diff = index - active;
    
    // Ajustar para carrusel infinito (si hay 3 elementos, -2 es en realidad +1)
    if (diff < -1) diff += length;
    if (diff > 1) diff -= length;

    // Si es el activo
    if (diff === 0) {
      return 'translateX(0) translateZ(50px) scale(1.05)';
    }

    // Si está a la izquierda
    if (diff === -1) {
      return 'translateX(-150px) translateZ(-100px) rotateY(15deg) scale(0.85)';
    }

    // Si está a la derecha
    if (diff === 1) {
      return 'translateX(150px) translateZ(-100px) rotateY(-15deg) scale(0.85)';
    }

    // Oculto atrás
    return 'translateZ(-300px) scale(0.5)';
  }

  getOpacity(index: number): string {
    const active = this.activeIndex();
    const length = this.items().length;
    
    let diff = Math.abs(index - active);
    if (diff > 1) diff = length - diff;

    if (diff === 0) return '1';
    if (diff === 1) return '0.5';
    return '0';
  }
}
