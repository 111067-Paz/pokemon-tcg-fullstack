import { ChangeDetectionStrategy, Component, OnInit, OnDestroy, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Location } from '@angular/common';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-not-found-page',
  standalone: true,
  imports: [TranslatePipe],
  templateUrl: './not-found-page.html',
  styleUrl: './not-found-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:mousemove)': 'onMouseMove($event)'
  }
})
export class NotFoundPage implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly location = inject(Location);

  // Interval ID for cleanup upon component destruction
  private intervalId?: any;

  // Reactive countdown counter for automatic redirection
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

  // 3D interactivity: Mouse tracking for background parallax effect
  onMouseMove(event: MouseEvent): void {
    const x = (event.clientX / window.innerWidth) - 0.5;
    const y = (event.clientY / window.innerHeight) - 0.5;
    document.documentElement.style.setProperty('--mouse-x', x.toString());
    document.documentElement.style.setProperty('--mouse-y', y.toString());
  }

  goHome(): void {
    this.router.navigate(['/']);
  }

  goBack(): void {
    this.location.back();
  }
}
