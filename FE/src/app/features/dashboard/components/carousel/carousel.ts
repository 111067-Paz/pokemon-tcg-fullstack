import { Component, signal, inject, ViewChild, ElementRef, AfterViewInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

export interface MenuItem {
  id: string;
  title: string;
  subtitle: string;
  route: string;
  activeBorderClass: string;
  activeIconContainerClass: string;
  activeIconColorClass: string;
  activeButtonClass: string;
  activeTitleClass: string;
}

@Component({
  selector: 'app-carousel',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './carousel.html',
  styleUrls: ['./carousel.css']
})
export class CarouselComponent implements AfterViewInit, OnDestroy {
  private readonly router = inject(Router);

  @ViewChild('carouselSection') carouselSection?: ElementRef<HTMLElement>;
  private wheelListener?: (e: WheelEvent) => void;

  // Cooldown throttling parameters for scroll wheel navigation
  private lastWheelTime = 0;
  private readonly wheelCooldown = 400; // milliseconds

  // Menu items matched exactly to the mockup with their custom color theme configurations
  readonly items = signal<MenuItem[]>([
    {
      id: 'pokedex',
      title: 'DASHBOARD.POKEDEX_TITLE',
      subtitle: 'DASHBOARD.POKEDEX_SUBTITLE',
      route: '/pokedex',
      activeBorderClass: 'border-neon-emerald/40 shadow-[0_0_20px_rgba(16,185,129,0.15)] hover:border-neon-emerald/60 hover:shadow-[0_0_35px_rgba(16,185,129,0.3)] hover:-translate-y-2 hover:scale-[1.04]',
      activeIconContainerClass: 'border-neon-emerald/40 bg-neon-emerald/10 shadow-[0_0_12px_rgba(16,185,129,0.2)]',
      activeIconColorClass: 'text-neon-emerald',
      activeButtonClass: 'bg-gradient-to-r from-neon-emerald to-emerald-600 text-white shadow-emerald-glow hover:scale-105 hover:-translate-y-0.5 active:translate-y-0 active:scale-98',
      activeTitleClass: 'text-neon-emerald'
    },
    {
      id: 'play',
      title: 'DASHBOARD.PLAY_TITLE',
      subtitle: 'DASHBOARD.PLAY_SUBTITLE',
      route: '/lobby',
      activeBorderClass: 'border-cyber-indigo/40 shadow-[0_0_20px_rgba(99,102,241,0.15)] hover:border-cyber-indigo/60 hover:shadow-[0_0_35px_rgba(99,102,241,0.3)] hover:-translate-y-2 hover:scale-[1.04]',
      activeIconContainerClass: 'border-cyber-indigo/40 bg-cyber-indigo/10 shadow-[0_0_12px_rgba(99,102,241,0.2)]',
      activeIconColorClass: 'text-cyber-indigo',
      activeButtonClass: 'bg-gradient-to-r from-cyber-indigo to-electric-purple text-white shadow-indigo-glow hover:scale-105 hover:-translate-y-0.5 active:translate-y-0 active:scale-98',
      activeTitleClass: 'text-cyber-indigo'
    },
    {
      id: 'decks',
      title: 'DASHBOARD.DECKS_TITLE',
      subtitle: 'DASHBOARD.DECKS_SUBTITLE',
      route: '/decks',
      activeBorderClass: 'border-neon-pink/40 shadow-[0_0_20px_rgba(255,77,166,0.15)] hover:border-neon-pink/60 hover:shadow-[0_0_35px_rgba(255,77,166,0.3)] hover:-translate-y-2 hover:scale-[1.04]',
      activeIconContainerClass: 'border-neon-pink/40 bg-neon-pink/10 shadow-[0_0_12px_rgba(255,77,166,0.2)]',
      activeIconColorClass: 'text-neon-pink',
      activeButtonClass: 'bg-gradient-to-r from-neon-pink to-cyber-indigo text-white shadow-pink-glow hover:scale-105 hover:-translate-y-0.5 active:translate-y-0 active:scale-98',
      activeTitleClass: 'text-neon-pink'
    },
    {
      id: 'stats',
      title: 'DASHBOARD.STATS_TITLE',
      subtitle: 'DASHBOARD.STATS_SUBTITLE',
      route: '/stats',
      activeBorderClass: 'border-vibrant-amber/40 shadow-[0_0_20px_rgba(245,158,11,0.15)] hover:border-vibrant-amber/60 hover:shadow-[0_0_35px_rgba(245,158,11,0.3)] hover:-translate-y-2 hover:scale-[1.04]',
      activeIconContainerClass: 'border-vibrant-amber/40 bg-vibrant-amber/10 shadow-[0_0_12px_rgba(245,158,11,0.2)]',
      activeIconColorClass: 'text-vibrant-amber',
      activeButtonClass: 'bg-gradient-to-r from-vibrant-amber to-orange-600 text-white shadow-[0_4px_15px_rgba(245,158,11,0.4)] hover:scale-105 hover:-translate-y-0.5 active:translate-y-0 active:scale-98',
      activeTitleClass: 'text-vibrant-amber'
    }
  ]);

  // State
  readonly activeIndex = signal(1); // Default to center card (Play Match)

  ngAfterViewInit(): void {
    const el = this.carouselSection?.nativeElement;
    if (el) {
      this.wheelListener = (e: WheelEvent) => this.handleWheel(e);
      el.addEventListener('wheel', this.wheelListener, { passive: false });
    }
  }

  ngOnDestroy(): void {
    const el = this.carouselSection?.nativeElement;
    if (el && this.wheelListener) {
      el.removeEventListener('wheel', this.wheelListener);
    }
  }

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
      // Navigate to route when active card is clicked/pressed Enter
      this.router.navigate([this.items()[index].route]);
    } else {
      // Bring clicked card to the front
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

  /**
   * Throttled scroll wheel navigation handler (prevents default page scroll)
   */
  handleWheel(event: WheelEvent): void {
    event.preventDefault();

    const now = Date.now();
    if (now - this.lastWheelTime < this.wheelCooldown) {
      return;
    }
    this.lastWheelTime = now;

    if (event.deltaY > 0) {
      this.next();
    } else if (event.deltaY < 0) {
      this.prev();
    }
  }

  // Responsive 3D Math Logic utilizing CSS Variables
  getTransform(index: number): string {
    const active = this.activeIndex();
    const length = this.items().length;
    
    // Relative distance (-1, 0, 1)
    let diff = index - active;
    
    // Adjust for infinite loop (since there are 3 items)
    if (diff < -1) diff += length;
    if (diff > 1) diff -= length;

    // Active card
    if (diff === 0) {
      return 'translateX(0) translateZ(var(--active-z)) scale(1.05)';
    }

    // Left card
    if (diff === -1) {
      return 'translateX(calc(-1 * var(--offset-x))) translateZ(var(--side-z)) rotateY(12deg) scale(0.85)';
    }

    // Right card
    if (diff === 1) {
      return 'translateX(var(--offset-x)) translateZ(var(--side-z)) rotateY(-12deg) scale(0.85)';
    }

    // Hidden behind
    return 'translateZ(-300px) scale(0.5)';
  }

  getOpacity(index: number): string {
    const active = this.activeIndex();
    const length = this.items().length;
    
    let diff = Math.abs(index - active);
    if (diff > 1) diff = length - diff;

    if (diff === 0) return '1';
    if (diff === 1) return '0.55';
    return '0';
  }
}
