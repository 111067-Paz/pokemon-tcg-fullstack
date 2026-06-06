import { ChangeDetectionStrategy, Component, HostListener, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { LoginComponent } from '../../../auth/pages/login/login';

@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [
    ModalComponent,
    LoginComponent
  ],
  templateUrl: './home-page.html',
  styleUrl: './home-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class HomePage {
  private readonly router = inject(Router);

  // State controllers for authentication modals
  readonly isLoginOpen = signal(false);
  readonly isRegisterOpen = signal(false);

  openLoginModal(): void {
    this.isLoginOpen.set(true);
  }

  closeLoginModal(): void {
    this.isLoginOpen.set(false);
  }

  openRegisterModal(): void {
    this.isRegisterOpen.set(true);
  }

  closeRegisterModal(): void {
    this.isRegisterOpen.set(false);
  }

  // 3D interactivity: Mouse tracking for parallax effect
  @HostListener('document:mousemove', ['$event'])
  onMouseMove(event: MouseEvent): void {
    const x = (event.clientX / window.innerWidth) - 0.5;
    const y = (event.clientY / window.innerHeight) - 0.5;
    document.documentElement.style.setProperty('--mouse-x', x.toString());
    document.documentElement.style.setProperty('--mouse-y', y.toString());
  }
}
