import { ChangeDetectionStrategy, Component, HostListener, OnInit, OnDestroy, inject, signal } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-not-found-page',
  standalone: true,
  templateUrl: './not-found-page.html',
  styleUrl: './not-found-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class NotFoundPage implements OnInit, OnDestroy {
  private readonly router = inject(Router);

  // ID del intervalo para la limpieza al destruir el componente
  private intervalId?: any;

  // Contador reactivo para redirección automática
  readonly countdown = signal(15);

  ngOnInit(): void {
    this.intervalId = setInterval(() => {
      this.countdown.update((val) => {
        if (val <= 1) {
          clearInterval(this.intervalId);
          this.goHome();
          return 0;
        }
        return val - 1;
      });
    }, 1000);
  }

  ngOnDestroy(): void {
    if (this.intervalId) {
      clearInterval(this.intervalId);
    }
  }

  // Interactividad 3D: Seguimiento del mouse para el efecto de paralaje del fondo
  @HostListener('document:mousemove', ['$event'])
  onMouseMove(event: MouseEvent): void {
    const x = (event.clientX / window.innerWidth) - 0.5;
    const y = (event.clientY / window.innerHeight) - 0.5;
    document.documentElement.style.setProperty('--mouse-x', x.toString());
    document.documentElement.style.setProperty('--mouse-y', y.toString());
  }

  goHome(): void {
    this.router.navigate(['/']);
  }
}
