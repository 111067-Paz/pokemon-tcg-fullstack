import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';
import { Card } from '../../domain/card.model';

@Component({
  selector: 'app-card-item',
  standalone: true,
  templateUrl: './card-item.component.html',
  styleUrl: './card-item.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '[style.transform]': 'transformStyle()',
    '[style.transition]': 'transitionStyle()',
    '[style.transform-style]': '"preserve-3d"',
    'role': 'button',
    'tabindex': '0',
    '(click)': 'onDetailsClick()',
    '(mousemove)': 'onMouseMove($event)',
    '(mouseleave)': 'onMouseLeave()',
    '(mouseenter)': 'onMouseEnter()',
    '(keydown.enter)': 'onDetailsClick()',
    '(keydown.space)': 'onKeyboardActivate($event)'
  }
})
export class CardItemComponent {
  // Inputs basados en Signals (Pautas Modernas Angular v21)
  readonly card = input.required<Card>();
  readonly layout = input<'pokedex' | 'compact'>('pokedex');

  // Outputs basados en Signals
  readonly viewDetails = output<Card>();

  // Señales reactivas para el efecto 3D y reflejo holográfico
  readonly transformStyle = signal<string>('perspective(1000px) rotateX(0deg) rotateY(0deg) scale3d(1, 1, 1)');
  readonly transitionStyle = signal<string>('transform 0.5s cubic-bezier(0.25, 1, 0.5, 1)');
  readonly shineStyle = signal<string>('transparent');

  onDetailsClick(): void {
    this.viewDetails.emit(this.card());
  }

  onKeyboardActivate(event: Event): void {
    event.preventDefault(); // Evitar scroll de la página con Space
    this.viewDetails.emit(this.card());
  }

  onMouseMove(event: MouseEvent): void {
    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const x = event.clientX - rect.left;
    const y = event.clientY - rect.top;

    const px = x / rect.width;
    const py = y / rect.height;

    // Ángulos de inclinación (Máximo +/- 12 grados para evitar distorsiones)
    const rY = (px - 0.5) * 24; 
    const rX = (0.5 - py) * 24;

    this.transformStyle.set(`perspective(1000px) rotateX(${rX}deg) rotateY(${rY}deg) scale3d(1.04, 1.04, 1.04)`);
    this.transitionStyle.set('transform 0.05s ease-out');

    // Reflejo holográfico dinámico: Combina brillo radial sutil en el cursor + gradiente suave de prisma
    const shineX = px * 100;
    const shineY = py * 100;
    this.shineStyle.set(`radial-gradient(circle at ${shineX}% ${shineY}%, rgba(255, 255, 255, 0.12) 0%, rgba(255, 255, 255, 0) 70%), linear-gradient(${135 + rY * 1.5}deg, rgba(255, 255, 255, 0) 15%, rgba(99, 102, 241, 0.08) 40%, rgba(244, 114, 182, 0.08) 60%, rgba(255, 255, 255, 0) 85%)`);
  }

  onMouseEnter(): void {
    this.transitionStyle.set('none');
  }

  onMouseLeave(): void {
    this.transformStyle.set('perspective(1000px) rotateX(0deg) rotateY(0deg) scale3d(1, 1, 1)');
    this.transitionStyle.set('transform 0.5s cubic-bezier(0.25, 1, 0.5, 1)');
    this.shineStyle.set('transparent');
  }
}
