import { ChangeDetectionStrategy, Component, inject, signal, OnInit, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { LoginComponent } from '../../../auth/pages/login/login';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [
    ModalComponent,
    LoginComponent,
    TranslatePipe
  ],
  templateUrl: './home-page.html',
  styleUrl: './home-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:mousemove)': 'onMouseMove($event)'
  }
})
export class HomePage implements OnInit, OnDestroy {
  private readonly router = inject(Router);

  // Intro animation states
  readonly showIntro = signal(false);
  readonly isIntroFading = signal(false);

  // BGM states
  readonly isMuted = signal(false);
  private bgm?: HTMLAudioElement;
  private introAudio?: HTMLAudioElement;
  private crossfadeIntervalId?: any;
  private introAudioUnmuted = false;

  private introTimeoutId?: any;
  private fadeTimeoutId?: any;
  // State controllers for authentication modals
  readonly isLoginOpen = signal(false);
  readonly isRegisterOpen = signal(false);

  ngOnInit(): void {
    if (typeof window !== 'undefined') {
      // Main BGM (home page)
      this.bgm = new Audio('welcome-theme.mp3');
      this.bgm.loop = true;
      this.bgm.volume = 0.1;

      // Intro audio (plays during PRESS START waiting state)
      // Muted autoplay trick: browsers allow autoplay when muted.
      // We unmute on first mouse interaction (onMouseMove).
      this.introAudio = new Audio('Opening.mp3');
      this.introAudio.loop = true;
      this.introAudio.volume = 0.1;
      this.introAudio.muted = true;

      const introPlayed = sessionStorage.getItem('introPlayed');
      if (!introPlayed) {
        this.showIntro.set(true);
        // Muted autoplay is always allowed by browsers
        this.introAudio.play().catch(() => {});
      } else {
        // If intro was already run, play BGM directly
        this.playBgm();
      }
    }
  }

  ngOnDestroy(): void {
    if (this.introTimeoutId) {
      clearTimeout(this.introTimeoutId);
    }
    if (this.fadeTimeoutId) {
      clearTimeout(this.fadeTimeoutId);
    }
    if (this.crossfadeIntervalId) {
      clearInterval(this.crossfadeIntervalId);
    }
    if (this.introAudio) {
      this.introAudio.pause();
      this.introAudio.src = '';
      this.introAudio = undefined;
    }
    if (this.bgm) {
      this.bgm.pause();
      this.bgm.src = '';
      this.bgm = undefined;
    }
  }

  skipIntro(): void {
    if (this.introTimeoutId) {
      clearTimeout(this.introTimeoutId);
      this.introTimeoutId = undefined;
    }
    if (this.isIntroFading()) {
      return;
    }
    this.isIntroFading.set(true);

    // Crossfade: intro audio fades out, main BGM fades in
    this.crossfadeAudio();

    // Wait for the fade-out CSS animation to complete (800ms) before removing the overlay from DOM
    this.fadeTimeoutId = setTimeout(() => {
      this.showIntro.set(false);
      if (typeof window !== 'undefined') {
        sessionStorage.setItem('introPlayed', 'true');
      }
    }, 800);
  }

  private playBgm(): void {
    if (this.bgm) {
      this.bgm.muted = this.isMuted();
      this.bgm.play().catch(err => {
        console.warn('BGM playback failed or was blocked by browser autoplay policy:', err);
      });
    }
  }

  /**
   * Crossfades from intro audio to main BGM over 800ms.
   * If intro audio was blocked by the browser (paused), it stops silently.
   */
  private crossfadeAudio(): void {
    if (this.crossfadeIntervalId) {
      clearInterval(this.crossfadeIntervalId);
    }

    const steps = 20;
    const intervalMs = 800 / steps;
    let step = 0;

    // Ensure intro audio is playing (handles the case where autoplay was blocked)
    if (this.introAudio && this.introAudio.paused) {
      this.introAudio.play().catch(() => {});
    }

    // Start main BGM at volume 0 and ramp up
    if (this.bgm) {
      this.bgm.volume = this.isMuted() ? 0 : 0;
      this.bgm.muted = this.isMuted();
      this.bgm.play().catch(err => {
        console.warn('BGM crossfade start failed:', err);
      });
    }

    this.crossfadeIntervalId = setInterval(() => {
      step++;
      const progress = step / steps;

      if (this.introAudio && !this.introAudio.paused) {
        this.introAudio.volume = Math.max(0, 0.1 - progress);
      }
      if (this.bgm && !this.isMuted()) {
        this.bgm.volume = Math.min(1, progress);
      }

      if (step >= steps) {
        clearInterval(this.crossfadeIntervalId);
        this.crossfadeIntervalId = undefined;
        if (this.introAudio) {
          this.introAudio.pause();
        }
        if (this.bgm) {
          this.bgm.volume = 0.1;
        }
      }
    }, intervalMs);
  }

  toggleMute(): void {
    this.isMuted.update(muted => !muted);
    const muted = this.isMuted();

    // Control intro audio (if still on intro screen)
    if (this.introAudio) {
      this.introAudio.muted = muted;
      if (!muted && this.introAudio.paused) {
        this.introAudio.play().catch(() => {});
      }
    }

    // Control main BGM
    if (this.bgm) {
      this.bgm.muted = muted;
      if (!muted && this.bgm.paused) {
        this.playBgm();
      }
    }
  }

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
  // Also unmutes intro audio on first interaction (muted autoplay trick)
  onMouseMove(event: MouseEvent): void {
    const x = (event.clientX / window.innerWidth) - 0.5;
    const y = (event.clientY / window.innerHeight) - 0.5;
    document.documentElement.style.setProperty('--mouse-x', x.toString());
    document.documentElement.style.setProperty('--mouse-y', y.toString());

    // Unmute intro audio on first mouse movement (browser allows this after muted autoplay)
    if (!this.introAudioUnmuted && this.introAudio && this.showIntro() && !this.isMuted()) {
      this.introAudioUnmuted = true;
      this.introAudio.muted = false;
    }
  }
}
