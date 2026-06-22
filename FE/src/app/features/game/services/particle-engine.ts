/**
 * Pure, framework-agnostic Canvas particle engine for attack VFX.
 *
 * Deliberately has NO Angular/DOM dependencies beyond the CanvasRenderingContext2D
 * passed into draw() — it never touches `document` or component state, so it stays
 * unit-testable and reusable. The board-page component is the adapter: it resolves
 * card positions from the DOM once per attack and feeds plain numbers in here.
 *
 * Uses an Object Pool (fixed-size, pre-allocated particle array) instead of
 * push()/filter() on a growing array. The previous implementation created and
 * discarded plain objects every animation frame (~60/s), which is GC churn that
 * Flyweight does not address — Flyweight shares heavy intrinsic state between many
 * objects, but these particles never had heavy shared state to share. Object Pool is
 * the pattern that actually removes the allocation/GC cost: particles are reused
 * in-place, never reallocated mid-animation.
 */

export type ParticleType =
  | 'fire' | 'fire-smoke' | 'fire-spark' | 'fire-flash'
  | 'water' | 'water-splash'
  | 'grass-leaf'
  | 'lightning-spark'
  | 'psychic-orb' | 'psychic-vortex'
  | 'fighting-rock' | 'fighting-dust'
  | 'darkness-shadow'
  | 'metal-spike' | 'metal-spark'
  | 'fairy-sparkle'
  | 'dragon-red' | 'dragon-blue'
  | 'colorless-wind'
  | 'slash-spark';

export interface Particle {
  readonly index: number;
  active: boolean;
  x: number;
  y: number;
  vx: number;
  vy: number;
  radius: number;
  color: string;
  alpha: number;
  life: number;
  maxLife: number;
  type: ParticleType;
  startX?: number;
  startY?: number;
  endX?: number;
  endY?: number;
  waveOffset?: number;
  angle?: number;
  spinSpeed?: number;
  travelProgress?: number;
}

interface VinePath {
  points: { x: number; y: number }[];
  progress: number;
}

const POOL_SIZE = 200;

export class ParticleEngine {
  private readonly pool: Particle[];
  private readonly freeIndices: number[] = [];
  private vinePaths: VinePath[] = [];

  // Cached unit radial gradient for fire-smoke, reused across particles/frames
  // instead of calling createRadialGradient() per particle per frame.
  private smokeUnitGradient: CanvasGradient | null = null;
  private smokeGradientCtx: CanvasRenderingContext2D | null = null;

  constructor() {
    this.pool = Array.from({ length: POOL_SIZE }, (_, index) => this.createInertParticle(index));
    for (let i = POOL_SIZE - 1; i >= 0; i--) {
      this.freeIndices.push(i);
    }
  }

  private createInertParticle(index: number): Particle {
    return {
      index,
      active: false,
      x: 0, y: 0, vx: 0, vy: 0,
      radius: 0, color: '', alpha: 0,
      life: 0, maxLife: 0,
      type: 'fire'
    };
  }

  /** True while any particle is currently alive — used to decide whether to keep animating. */
  get hasActive(): boolean {
    return this.freeIndices.length < POOL_SIZE;
  }

  /** Releases every active particle and clears transient effect state (vine paths). */
  reset(): void {
    for (const p of this.pool) {
      if (p.active) {
        p.active = false;
        this.freeIndices.push(p.index);
      }
    }
    this.vinePaths = [];
  }

  private acquire(): Particle | null {
    const idx = this.freeIndices.pop();
    if (idx === undefined) {
      return null; // Pool exhausted — skip spawning this particle rather than growing the array.
    }
    const p = this.pool[idx];
    p.active = true;
    p.startX = undefined;
    p.startY = undefined;
    p.endX = undefined;
    p.endY = undefined;
    p.waveOffset = undefined;
    p.angle = undefined;
    p.spinSpeed = undefined;
    p.travelProgress = undefined;
    return p;
  }

  private release(p: Particle): void {
    p.active = false;
    this.freeIndices.push(p.index);
  }

  /**
   * Spawns new particles for the current animation frame based on the attack's
   * elemental type. Mirrors the original per-type emission rates/visuals.
   */
  emit(type: string, startX: number, startY: number, endX: number, endY: number, elapsed: number, progress: number): void {
    if (progress >= 0.6) return; // Stop emitting new traveling particles after 60% progress

    if (type === 'fire') {
      const p = this.acquire();
      if (p) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.35;
        const speed = 5 + Math.random() * 6;
        p.x = startX; p.y = startY;
        p.vx = Math.cos(angle) * speed;
        p.vy = Math.sin(angle) * speed;
        p.radius = 5 + Math.random() * 6;
        p.color = '#ffffff';
        p.alpha = 1;
        p.life = 0;
        p.maxLife = 35 + Math.floor(Math.random() * 15);
        p.type = 'fire';
        p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
      }
    } else if (type === 'water') {
      if (Math.random() < 0.45) {
        const p = this.acquire();
        if (p) {
          p.x = startX; p.y = startY;
          p.vx = 0; p.vy = 0;
          p.radius = 8 + Math.random() * 10;
          p.color = '#0ea5e9';
          p.alpha = 0.8;
          p.life = 0;
          p.maxLife = 40;
          p.type = 'water';
          p.travelProgress = 0;
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
          p.waveOffset = Math.random() * Math.PI * 2;
        }
      }
    } else if (type === 'grass') {
      if (this.vinePaths.length === 0) {
        this.vinePaths = [
          this.generateVinePath(startX, startY, endX, endY, -55),
          this.generateVinePath(startX, startY, endX, endY, 55)
        ];
      }
      if (Math.random() < 0.35) {
        const p = this.acquire();
        if (p) {
          const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.4;
          const speed = 4 + Math.random() * 4;
          p.x = startX; p.y = startY;
          p.vx = Math.cos(angle) * speed;
          p.vy = Math.sin(angle) * speed;
          p.radius = 5 + Math.random() * 6;
          p.color = ['#4ade80', '#15803d', '#86efac'][Math.floor(Math.random() * 3)];
          p.alpha = 0.9;
          p.life = 0;
          p.maxLife = 45 + Math.floor(Math.random() * 15);
          p.type = 'grass-leaf';
          p.angle = Math.random() * Math.PI * 2;
          p.spinSpeed = (Math.random() - 0.5) * 0.08;
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
        }
      }
    } else if (type === 'lightning' || type === 'electric') {
      if (Math.random() < 0.5) {
        const p = this.acquire();
        if (p) {
          p.x = endX + (Math.random() - 0.5) * 40;
          p.y = endY + (Math.random() - 0.5) * 40;
          p.vx = (Math.random() - 0.5) * 6;
          p.vy = (Math.random() - 0.5) * 6 - 2;
          p.radius = 1.5 + Math.random() * 2;
          p.color = '#facc15';
          p.alpha = 1;
          p.life = 0;
          p.maxLife = 15 + Math.floor(Math.random() * 15);
          p.type = 'lightning-spark';
        }
      }
    } else if (type === 'psychic') {
      if (Math.random() < 0.5) {
        const p = this.acquire();
        if (p) {
          const orbitAngle = Math.random() * Math.PI * 2;
          const dist = 25 + Math.random() * 15;
          p.x = startX + Math.cos(orbitAngle) * dist;
          p.y = startY + Math.sin(orbitAngle) * dist;
          p.vx = -Math.sin(orbitAngle) * 2.5;
          p.vy = Math.cos(orbitAngle) * 2.5;
          p.radius = 4 + Math.random() * 4;
          p.color = ['#a855f7', '#ec4899', '#c084fc'][Math.floor(Math.random() * 3)];
          p.alpha = 0.8;
          p.life = 0;
          p.maxLife = 50;
          p.type = 'psychic-orb';
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
          p.waveOffset = orbitAngle;
        }
      }
    } else if (type === 'fighting') {
      if (Math.random() < 0.15) {
        const p = this.acquire();
        if (p) {
          const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.3;
          const speed = 9 + Math.random() * 3;
          p.x = startX; p.y = startY;
          p.vx = Math.cos(angle) * speed;
          p.vy = Math.sin(angle) * speed - 5;
          p.radius = 7 + Math.random() * 7;
          p.color = '#78350f';
          p.alpha = 1;
          p.life = 0;
          p.maxLife = 55;
          p.type = 'fighting-rock';
          p.angle = Math.random() * Math.PI * 2;
          p.spinSpeed = (Math.random() - 0.5) * 0.1;
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
        }
      }
    } else if (type === 'darkness') {
      if (Math.random() < 0.35) {
        const p = this.acquire();
        if (p) {
          const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.2;
          const speed = 6 + Math.random() * 4;
          p.x = startX; p.y = startY;
          p.vx = Math.cos(angle) * speed;
          p.vy = Math.sin(angle) * speed;
          p.radius = 10 + Math.random() * 10;
          p.color = '#1e1b4b';
          p.alpha = 0.7;
          p.life = 0;
          p.maxLife = 45;
          p.type = 'darkness-shadow';
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
        }
      }
    } else if (type === 'metal') {
      if (Math.random() < 0.18) {
        const p = this.acquire();
        if (p) {
          const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.1;
          const speed = 12 + Math.random() * 4;
          p.x = startX; p.y = startY;
          p.vx = Math.cos(angle) * speed;
          p.vy = Math.sin(angle) * speed;
          p.radius = 1.5;
          p.color = '#94a3b8';
          p.alpha = 1;
          p.life = 0;
          p.maxLife = 35;
          p.type = 'metal-spike';
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
        }
      }
    } else if (type === 'fairy') {
      if (Math.random() < 0.3) {
        const p = this.acquire();
        if (p) {
          const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.35;
          const speed = 3 + Math.random() * 2.5;
          p.x = startX; p.y = startY;
          p.vx = Math.cos(angle) * speed;
          p.vy = Math.sin(angle) * speed;
          p.radius = 4 + Math.random() * 4;
          p.color = ['#f472b6', '#fbcfe8', '#facc15'][Math.floor(Math.random() * 3)];
          p.alpha = 0.9;
          p.life = 0;
          p.maxLife = 45 + Math.floor(Math.random() * 15);
          p.type = 'fairy-sparkle';
          p.angle = Math.random() * Math.PI * 2;
          p.spinSpeed = (Math.random() - 0.5) * 0.05;
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
        }
      }
    } else if (type === 'dragon') {
      if (Math.random() < 0.35) {
        const pRed = this.acquire();
        if (pRed) {
          pRed.x = startX; pRed.y = startY;
          pRed.vx = 0; pRed.vy = 0;
          pRed.radius = 5 + Math.random() * 4;
          pRed.color = '#ef4444';
          pRed.alpha = 0.8;
          pRed.life = 0; pRed.maxLife = 40;
          pRed.type = 'dragon-red';
          pRed.travelProgress = 0;
          pRed.startX = startX; pRed.startY = startY; pRed.endX = endX; pRed.endY = endY;
          pRed.waveOffset = 0;
        }
        const pBlue = this.acquire();
        if (pBlue) {
          pBlue.x = startX; pBlue.y = startY;
          pBlue.vx = 0; pBlue.vy = 0;
          pBlue.radius = 5 + Math.random() * 4;
          pBlue.color = '#3b82f6';
          pBlue.alpha = 0.8;
          pBlue.life = 0; pBlue.maxLife = 40;
          pBlue.type = 'dragon-blue';
          pBlue.travelProgress = 0;
          pBlue.startX = startX; pBlue.startY = startY; pBlue.endX = endX; pBlue.endY = endY;
          pBlue.waveOffset = 0;
        }
      }
    } else { // Colorless wind
      if (Math.random() < 0.15) {
        const p = this.acquire();
        if (p) {
          const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.1;
          const speed = 11 + Math.random() * 3;
          p.x = startX; p.y = startY;
          p.vx = Math.cos(angle) * speed;
          p.vy = Math.sin(angle) * speed;
          p.radius = 7 + Math.random() * 7;
          p.color = 'rgba(241, 245, 249, 0.8)';
          p.alpha = 0.8;
          p.life = 0; p.maxLife = 35;
          p.type = 'colorless-wind';
          p.angle = angle + Math.PI / 2;
          p.startX = startX; p.startY = startY; p.endX = endX; p.endY = endY;
        }
      }
    }
  }

  /**
   * Advances physics for every active particle and draws it, plus the special
   * non-pooled effects (lightning bolt, vine paths, metal slash glare).
   * `startX/startY` come pre-resolved from the DOM by the caller — this method
   * never queries the DOM itself.
   */
  updateAndDraw(
    ctx: CanvasRenderingContext2D,
    startX: number, startY: number, endX: number, endY: number,
    elapsed: number, progress: number, type: string
  ): void {
    if ((type === 'lightning' || type === 'electric') && progress < 0.6) {
      if (Math.random() < 0.35) {
        this.drawJaggedLightning(ctx, startX, startY, endX, endY);
      }
    }

    if (type === 'grass' && this.vinePaths.length > 0) {
      ctx.save();
      ctx.lineWidth = 3.5;
      ctx.lineCap = 'round';
      ctx.shadowBlur = 8;
      ctx.shadowColor = 'rgba(34, 197, 94, 0.4)';

      this.vinePaths.forEach((path) => {
        path.progress = Math.min(path.progress + 0.035, 1);
        const visibleCount = Math.floor(path.points.length * path.progress);
        if (visibleCount > 1) {
          ctx.beginPath();
          ctx.moveTo(path.points[0].x, path.points[0].y);
          for (let i = 1; i < visibleCount; i++) {
            ctx.lineTo(path.points[i].x, path.points[i].y);
          }
          const grad = ctx.createLinearGradient(path.points[0].x, path.points[0].y, endX, endY);
          grad.addColorStop(0, '#22c55e');
          grad.addColorStop(1, '#166534');
          ctx.strokeStyle = grad;
          ctx.stroke();
        }
      });
      ctx.restore();
    }

    if (type === 'metal') {
      const elapsedFromImpact = elapsed - 500;
      if (elapsedFromImpact >= 0 && elapsedFromImpact < 320) {
        this.drawMetalSlashGlare(ctx, endX, endY, elapsedFromImpact / 320);
      }
    }

    ctx.save();

    for (const p of this.pool) {
      if (!p.active) continue;

      p.life++;

      if (p.travelProgress !== undefined) {
        p.travelProgress += 0.024;
        if (p.travelProgress >= 1) {
          this.triggerImpact(p);
          this.release(p);
          continue;
        }

        const dx = p.endX! - p.startX!;
        const dy = p.endY! - p.startY!;
        const len = Math.sqrt(dx * dx + dy * dy);
        const nx = -dy / len;
        const ny = dx / len;

        const bx = p.startX! + dx * p.travelProgress;
        const by = p.startY! + dy * p.travelProgress;

        if (p.type === 'water') {
          const offset = Math.sin(p.travelProgress * Math.PI * 3 + p.waveOffset!) * 35 * (1 - p.travelProgress);
          p.x = bx + nx * offset;
          p.y = by + ny * offset;
        } else if (p.type === 'dragon-red' || p.type === 'dragon-blue') {
          const spiralRadius = 20 * (1 - p.travelProgress);
          const spiralAngle = p.travelProgress * Math.PI * 6;
          const offset = (p.type === 'dragon-red' ? 1 : -1) * Math.sin(spiralAngle) * spiralRadius;
          p.x = bx + nx * offset;
          p.y = by + ny * offset;
        } else {
          p.x = bx;
          p.y = by;
        }
      } else {
        p.x += p.vx;
        p.y += p.vy;

        if (p.type === 'fire') {
          const dx = p.endX! - p.x;
          const dy = p.endY! - p.y;
          const dist = Math.sqrt(dx * dx + dy * dy);

          if (dist < 18) {
            this.spawnFireExplosion(p.x, p.y);
            this.release(p);
            continue;
          }

          p.x += Math.sin(p.life * 0.4 + (p.startX ?? 0) * 0.01) * 3.5;

          p.vx += (dx / dist) * 0.45;
          p.vy += (dy / dist) * 0.45;
          const speed = Math.sqrt(p.vx * p.vx + p.vy * p.vy);
          if (speed > 13) {
            p.vx = (p.vx / speed) * 13;
            p.vy = (p.vy / speed) * 13;
          }

          const ageRatio = p.life / p.maxLife;
          if (ageRatio < 0.12) {
            p.color = '#ffffff';
          } else if (ageRatio < 0.30) {
            p.color = '#fef08a';
          } else if (ageRatio < 0.52) {
            p.color = '#fb923c';
          } else if (ageRatio < 0.72) {
            p.color = '#ef4444';
          } else {
            p.color = '#6b7280';
            p.type = 'fire-smoke';
          }
        } else if (p.type === 'grass-leaf') {
          p.x += Math.sin(p.life * 0.1) * 1.5;
          p.angle! += p.spinSpeed!;
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < 15) {
              this.spawnLeafBurst(p.x, p.y);
              this.release(p);
              continue;
            }
            p.vx += (dx / dist) * 0.3;
            p.vy += (dy / dist) * 0.3;
          }
        } else if (p.type === 'psychic-orb') {
          if (p.life < 18) {
            p.waveOffset! += 0.18;
            const dist = 32 - p.life * 0.6;
            p.x = p.startX! + Math.cos(p.waveOffset!) * dist;
            p.y = p.startY! + Math.sin(p.waveOffset!) * dist;
          } else if (p.life === 18) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            p.vx = (dx / dist) * 11;
            p.vy = (dy / dist) * 11;
          } else {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < 15) {
              this.spawnPsychicVortex(p.x, p.y);
              this.release(p);
              continue;
            }
          }
        } else if (p.type === 'fighting-rock') {
          p.vy += 0.25;
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            if (p.vy > 0 && p.y >= p.endY!) {
              this.spawnRockShatter(p.x, p.y);
              this.release(p);
              continue;
            }
            p.vx += (dx / dist) * 0.25;
          }
        } else if (p.type === 'darkness-shadow') {
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < 20) {
              this.spawnDarknessShroud(p.x, p.y);
              this.release(p);
              continue;
            }
            p.vx += (dx / dist) * 0.35;
            p.vy += (dy / dist) * 0.35;
          } else {
            p.vx *= 0.94;
            p.vy *= 0.94;
          }
        } else if (p.type === 'metal-spike') {
          const dx = p.endX! - p.x;
          const dy = p.endY! - p.y;
          const dist = Math.sqrt(dx * dx + dy * dy);
          if (dist < 15) {
            this.spawnMetalSpark(p.x, p.y);
            this.release(p);
            continue;
          }
        } else if (p.type === 'fairy-sparkle') {
          p.x += Math.sin(p.life * 0.15) * 1;
          p.angle! += p.spinSpeed!;
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < 15) {
              this.spawnFairyBurst(p.x, p.y);
              this.release(p);
              continue;
            }
            p.vx += (dx / dist) * 0.22;
            p.vy += (dy / dist) * 0.22;
          }
        } else if (p.type === 'colorless-wind') {
          const dx = p.endX! - p.x;
          const dy = p.endY! - p.y;
          const dist = Math.sqrt(dx * dx + dy * dy);
          if (dist < 15) {
            this.spawnSlashSpark(p.x, p.y);
            this.release(p);
            continue;
          }
        } else if (p.type === 'fire-smoke') {
          p.vy -= 0.12;
          p.vx *= 0.93;
          p.radius = Math.min(p.radius + 0.25, p.maxLife * 0.6);
        } else if (p.type === 'fire-spark') {
          p.vx *= 0.92;
          p.vy += 0.18;
          p.vy *= 0.98;
        } else if (p.type === 'fire-flash') {
          p.vx *= 0.88;
          p.vy *= 0.88;
        } else if (p.type === 'lightning-spark') {
          p.vx *= 0.90;
          p.vy *= 0.90;
        } else if (p.type === 'metal-spark') {
          p.vy += 0.12;
          p.vx *= 0.96;
          p.vy *= 0.97;
        } else if (p.type === 'water-splash') {
          p.vy += 0.25;
        } else if (p.type === 'fighting-dust') {
          p.vx *= 0.94;
          p.vy *= 0.94;
        }
      }

      const lifeRatio = p.life / p.maxLife;
      const alpha = p.alpha * (1 - lifeRatio);

      if (alpha <= 0 || p.life >= p.maxLife) {
        this.release(p);
        continue;
      }

      ctx.globalAlpha = alpha;

      if (p.type === 'fire-spark' || p.type === 'fire-flash'
          || p.type === 'lightning-spark' || p.type === 'metal-spark'
          || p.type === 'psychic-orb' || p.type === 'fairy-sparkle') {
        ctx.globalCompositeOperation = 'screen';
        ctx.shadowBlur = p.radius * 1.1;
        ctx.shadowColor = p.color;
      } else if (p.type === 'fire') {
        // Fire's tapered flame shape already reads as glowing via the screen blend;
        // shadowBlur on this many concurrent particles was the main perf cost.
        ctx.globalCompositeOperation = 'screen';
        ctx.shadowBlur = 0;
      } else {
        ctx.globalCompositeOperation = 'source-over';
        ctx.shadowBlur = 0;
      }

      ctx.fillStyle = p.color;
      ctx.strokeStyle = p.color;

      this.drawParticleShape(ctx, p, lifeRatio);
    }

    ctx.restore();
  }

  private drawParticleShape(ctx: CanvasRenderingContext2D, p: Particle, lifeRatio: number): void {
    if (p.type === 'fire') {
      ctx.save();
      ctx.translate(p.x, p.y);
      const velAngle = Math.atan2(p.vy, p.vx);
      ctx.rotate(velAngle + Math.PI / 2);
      const scale = 1 + lifeRatio * 0.8;
      const r = p.radius * scale;
      ctx.beginPath();
      ctx.moveTo(0, -r * 1.8);
      ctx.quadraticCurveTo(r * 0.8, -r * 0.3, r * 0.6, r * 0.6);
      ctx.quadraticCurveTo(0, r * 1.2, -r * 0.6, r * 0.6);
      ctx.quadraticCurveTo(-r * 0.8, -r * 0.3, 0, -r * 1.8);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'fire-spark') {
      ctx.save();
      ctx.translate(p.x, p.y);
      const sparkAngle = Math.atan2(p.vy, p.vx);
      ctx.rotate(sparkAngle + Math.PI / 2);
      ctx.beginPath();
      ctx.moveTo(0, -p.radius * 2.2);
      ctx.lineTo(p.radius * 0.9, 0);
      ctx.lineTo(0, p.radius * 1.0);
      ctx.lineTo(-p.radius * 0.9, 0);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'grass-leaf') {
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate(p.angle || 0);
      ctx.beginPath();
      ctx.ellipse(0, 0, p.radius * 1.6, p.radius * 0.7, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'metal-spike') {
      const tipLen = p.radius * 5.5;
      const wingH = p.radius * 1.8;
      ctx.save();
      ctx.translate(p.x, p.y);
      const velAngle = Math.atan2(p.vy, p.vx);
      ctx.rotate(velAngle);
      ctx.beginPath();
      ctx.moveTo(tipLen, 0);
      ctx.lineTo(-tipLen * 0.5, -wingH);
      ctx.lineTo(-tipLen * 0.5, wingH);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'colorless-wind') {
      ctx.save();
      ctx.translate(p.x, p.y);
      const windAngle = (p.angle || 0) + p.life * 0.06;
      ctx.rotate(windAngle);
      ctx.beginPath();
      ctx.arc(0, 0, p.radius, -Math.PI * 0.6, Math.PI * 0.6);
      ctx.lineWidth = 2;
      ctx.stroke();
      ctx.restore();
    } else if (p.type === 'fairy-sparkle') {
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate(p.angle || 0);
      const outer = p.radius * 1.5;
      const inner = p.radius * 0.3;
      ctx.beginPath();
      for (let i = 0; i < 8; i++) {
        const r = i % 2 === 0 ? outer : inner;
        const a = (i * Math.PI) / 4;
        if (i === 0) ctx.moveTo(Math.cos(a) * r, Math.sin(a) * r);
        else ctx.lineTo(Math.cos(a) * r, Math.sin(a) * r);
      }
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'fighting-rock') {
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate(p.angle || 0);
      ctx.beginPath();
      const sides = 6;
      for (let i = 0; i < sides; i++) {
        const a = (i / sides) * Math.PI * 2;
        const jitter = 0.75 + ((i * 37 + 13) % 7) * 0.07;
        const rx = Math.cos(a) * p.radius * jitter;
        const ry = Math.sin(a) * p.radius * jitter;
        if (i === 0) ctx.moveTo(rx, ry); else ctx.lineTo(rx, ry);
      }
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'psychic-vortex') {
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.radius * (0.6 + lifeRatio * 1.4), 0, Math.PI * 2);
      ctx.lineWidth = 2.5 * (1 - lifeRatio);
      ctx.stroke();
    } else if (p.type === 'fire-smoke') {
      // Reuse a single unit (radius=1) gradient via translate+scale instead of
      // creating a new CanvasGradient per particle per frame.
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.scale(p.radius, p.radius);
      ctx.fillStyle = this.getSmokeUnitGradient(ctx);
      ctx.beginPath();
      ctx.arc(0, 0, 1, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    } else if (p.type === 'fire-flash') {
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
      ctx.fill();
    } else {
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  private getSmokeUnitGradient(ctx: CanvasRenderingContext2D): CanvasGradient {
    if (this.smokeUnitGradient && this.smokeGradientCtx === ctx) {
      return this.smokeUnitGradient;
    }
    const grad = ctx.createRadialGradient(0, 0, 0, 0, 0, 1);
    grad.addColorStop(0, 'rgba(70,70,70,0.7)');
    grad.addColorStop(0.55, 'rgba(45,45,45,0.4)');
    grad.addColorStop(1, 'rgba(20,20,20,0)');
    this.smokeUnitGradient = grad;
    this.smokeGradientCtx = ctx;
    return grad;
  }

  private triggerImpact(p: Particle): void {
    if (p.type === 'water') {
      this.spawnWaterSplash(p.x, p.y);
    } else if (p.type === 'dragon-red' || p.type === 'dragon-blue') {
      this.spawnDragonExplosion(p.x, p.y);
    }
  }

  private generateVinePath(startX: number, startY: number, endX: number, endY: number, offset: number): VinePath {
    const points: { x: number; y: number }[] = [];
    const midX = (startX + endX) / 2;
    const midY = (startY + endY) / 2;

    const dx = endX - startX;
    const dy = endY - startY;
    const len = Math.sqrt(dx * dx + dy * dy);
    const nx = -dy / len;
    const ny = dx / len;

    const cpX = midX + nx * offset;
    const cpY = midY + ny * offset;

    for (let i = 0; i <= 60; i++) {
      const t = i / 60;
      const x = (1 - t) * (1 - t) * startX + 2 * (1 - t) * t * cpX + t * t * endX;
      const y = (1 - t) * (1 - t) * startY + 2 * (1 - t) * t * cpY + t * t * endY;
      points.push({ x, y });
    }

    return { points, progress: 0 };
  }

  private drawJaggedLightning(ctx: CanvasRenderingContext2D, startX: number, startY: number, endX: number, endY: number): void {
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(startX, startY);

    const dx = endX - startX;
    const dy = endY - startY;
    const len = Math.sqrt(dx * dx + dy * dy);
    const nx = -dy / len;
    const ny = dx / len;

    const steps = 8;
    for (let i = 1; i < steps; i++) {
      const t = i / steps;
      const baseX = startX + dx * t;
      const baseY = startY + dy * t;
      const disp = (Math.random() - 0.5) * 45;
      ctx.lineTo(baseX + nx * disp, baseY + ny * disp);
    }
    ctx.lineTo(endX, endY);

    ctx.lineWidth = 2 + Math.random() * 3;
    ctx.strokeStyle = '#ffffff';
    ctx.shadowBlur = 12;
    ctx.shadowColor = '#facc15';
    ctx.lineJoin = 'miter';
    ctx.stroke();

    ctx.lineWidth = 1;
    ctx.strokeStyle = '#fef08a';
    ctx.stroke();

    ctx.restore();
  }

  private drawMetalSlashGlare(ctx: CanvasRenderingContext2D, x: number, y: number, progress: number): void {
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(Math.PI / 6);

    const width = 110;
    const height = 150;

    ctx.beginPath();
    ctx.rect(-width / 2, -height / 2, width, height);
    ctx.clip();

    const grad = ctx.createLinearGradient(-width, 0, width, 0);
    const pos = -width + width * 2 * progress;
    grad.addColorStop(Math.max(0, (pos - 35 + width) / (width * 2)), 'rgba(255, 255, 255, 0)');
    grad.addColorStop(Math.max(0, Math.min(1, (pos + width) / (width * 2))), 'rgba(255, 255, 255, 0.85)');
    grad.addColorStop(Math.min(1, (pos + 35 + width) / (width * 2)), 'rgba(255, 255, 255, 0)');

    ctx.fillStyle = grad;
    ctx.fillRect(-width, -height / 2, width * 2, height);

    ctx.restore();
  }

  private spawnWaterSplash(x: number, y: number): void {
    const count = 10 + Math.floor(Math.random() * 8);
    for (let i = 0; i < count; i++) {
      const p = this.acquire();
      if (!p) return;
      const angle = Math.random() * Math.PI * 2;
      const speed = 2.5 + Math.random() * 5.5;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed - 1.8;
      p.radius = 2 + Math.random() * 3.5;
      p.color = '#38bdf8';
      p.alpha = 0.8;
      p.life = 0;
      p.maxLife = 20 + Math.floor(Math.random() * 15);
      p.type = 'water-splash';
    }
  }

  private spawnDragonExplosion(x: number, y: number): void {
    const count = 12 + Math.floor(Math.random() * 6);
    for (let i = 0; i < count; i++) {
      const p = this.acquire();
      if (!p) return;
      const angle = Math.random() * Math.PI * 2;
      const speed = 3 + Math.random() * 5;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed - 1;
      p.radius = 3 + Math.random() * 4;
      p.color = Math.random() < 0.5 ? '#ef4444' : '#3b82f6';
      p.alpha = 1;
      p.life = 0;
      p.maxLife = 20 + Math.floor(Math.random() * 15);
      p.type = 'fire-smoke';
    }
  }

  private spawnFireExplosion(x: number, y: number): void {
    for (let i = 0; i < 2; i++) {
      const p = this.acquire();
      if (!p) break;
      const angle = Math.random() * Math.PI * 2;
      const speed = 4 + Math.random() * 6;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed - 2;
      p.radius = 6 + Math.random() * 8;
      p.color = '#fff7ed';
      p.alpha = 1;
      p.life = 0;
      p.maxLife = 12 + Math.floor(Math.random() * 6);
      p.type = 'fire-flash';
    }

    const sparkCount = 4 + Math.floor(Math.random() * 3);
    const emberColors = ['#fbbf24', '#f97316', '#ef4444', '#fef08a'];
    for (let i = 0; i < sparkCount; i++) {
      const p = this.acquire();
      if (!p) break;
      const angle = Math.random() * Math.PI * 2;
      const speed = 5 + Math.random() * 9;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed - 3.5;
      p.radius = 1.5 + Math.random() * 2.5;
      p.color = emberColors[Math.floor(Math.random() * emberColors.length)];
      p.alpha = 1;
      p.life = 0;
      p.maxLife = 18 + Math.floor(Math.random() * 12);
      p.type = 'fire-spark';
    }

    const smokeCount = 2 + Math.floor(Math.random() * 2);
    for (let i = 0; i < smokeCount; i++) {
      const p = this.acquire();
      if (!p) break;
      const angle = (Math.random() - 0.5) * Math.PI;
      const speed = 1 + Math.random() * 2.5;
      p.x = x + (Math.random() - 0.5) * 20;
      p.y = y + (Math.random() - 0.5) * 10;
      p.vx = Math.cos(angle) * speed * 0.5;
      p.vy = -speed * 0.8 - Math.random() * 1.2;
      p.radius = 14 + Math.random() * 18;
      p.color = '#6b7280';
      p.alpha = 0.65;
      p.life = 0;
      p.maxLife = 22 + Math.floor(Math.random() * 12);
      p.type = 'fire-smoke';
    }
  }

  private spawnLeafBurst(x: number, y: number): void {
    const count = 5 + Math.floor(Math.random() * 4);
    for (let i = 0; i < count; i++) {
      const p = this.acquire();
      if (!p) return;
      const angle = Math.random() * Math.PI * 2;
      const speed = 1.2 + Math.random() * 2.5;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed;
      p.radius = 3 + Math.random() * 2.5;
      p.color = '#22c55e';
      p.alpha = 0.9;
      p.life = 0;
      p.maxLife = 15 + Math.floor(Math.random() * 10);
      p.type = 'grass-leaf';
      p.angle = Math.random() * Math.PI * 2;
      p.spinSpeed = (Math.random() - 0.5) * 0.15;
    }
  }

  private spawnPsychicVortex(x: number, y: number): void {
    const count = 3 + Math.floor(Math.random() * 3);
    for (let i = 0; i < count; i++) {
      const p = this.acquire();
      if (!p) return;
      p.x = x; p.y = y;
      p.vx = (Math.random() - 0.5) * 1.5;
      p.vy = (Math.random() - 0.5) * 1.5;
      p.radius = 12 + Math.random() * 12;
      p.color = '#a855f7';
      p.alpha = 0.45;
      p.life = 0;
      p.maxLife = 30;
      p.type = 'psychic-vortex';
    }
  }

  private spawnRockShatter(x: number, y: number): void {
    for (let i = 0; i < 7; i++) {
      const p = this.acquire();
      if (!p) break;
      const angle = Math.random() * Math.PI * 2;
      const speed = 2.5 + Math.random() * 4.5;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed - 1.5;
      p.radius = 2 + Math.random() * 3;
      p.color = '#b45309';
      p.alpha = 0.9;
      p.life = 0;
      p.maxLife = 18 + Math.floor(Math.random() * 10);
      p.type = 'fighting-rock';
      p.angle = Math.random() * Math.PI * 2;
      p.spinSpeed = (Math.random() - 0.5) * 0.15;
    }
    for (let i = 0; i < 4; i++) {
      const p = this.acquire();
      if (!p) break;
      p.x = x; p.y = y;
      p.vx = (Math.random() - 0.5) * 2.5;
      p.vy = (Math.random() - 0.5) * 1 - 0.8;
      p.radius = 18 + Math.random() * 15;
      p.color = 'rgba(120, 53, 15, 0.25)';
      p.alpha = 0.35;
      p.life = 0;
      p.maxLife = 35;
      p.type = 'fighting-dust';
    }
  }

  private spawnDarknessShroud(x: number, y: number): void {
    for (let i = 0; i < 8; i++) {
      const p = this.acquire();
      if (!p) return;
      const offsetAngle = Math.random() * Math.PI * 2;
      const dist = Math.random() * 25;
      p.x = x + Math.cos(offsetAngle) * dist;
      p.y = y + Math.sin(offsetAngle) * dist;
      p.vx = (Math.random() - 0.5) * 1.2;
      p.vy = (Math.random() - 0.5) * 1.2;
      p.radius = 20 + Math.random() * 20;
      p.color = ['#090514', '#3b0764', '#1e1b4b'][Math.floor(Math.random() * 3)];
      p.alpha = 0.5;
      p.life = 0;
      p.maxLife = 35 + Math.floor(Math.random() * 15);
      p.type = 'darkness-shadow';
    }
  }

  private spawnMetalSpark(x: number, y: number): void {
    for (let i = 0; i < 6; i++) {
      const p = this.acquire();
      if (!p) return;
      const angle = Math.random() * Math.PI * 2;
      const speed = 3.5 + Math.random() * 5.5;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed;
      p.radius = 1 + Math.random() * 1.8;
      p.color = '#ffffff';
      p.alpha = 1;
      p.life = 0;
      p.maxLife = 12 + Math.floor(Math.random() * 8);
      p.type = 'metal-spark';
    }
  }

  private spawnFairyBurst(x: number, y: number): void {
    for (let i = 0; i < 8; i++) {
      const p = this.acquire();
      if (!p) return;
      const angle = Math.random() * Math.PI * 2;
      const speed = 1 + Math.random() * 2.8;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed;
      p.radius = 2 + Math.random() * 2.5;
      p.color = '#f472b6';
      p.alpha = 1;
      p.life = 0;
      p.maxLife = 18 + Math.floor(Math.random() * 8);
      p.type = 'fairy-sparkle';
      p.angle = Math.random() * Math.PI * 2;
      p.spinSpeed = (Math.random() - 0.5) * 0.1;
    }
  }

  private spawnSlashSpark(x: number, y: number): void {
    for (let i = 0; i < 5; i++) {
      const p = this.acquire();
      if (!p) return;
      const angle = Math.random() * Math.PI * 2;
      const speed = 2 + Math.random() * 3.5;
      p.x = x; p.y = y;
      p.vx = Math.cos(angle) * speed;
      p.vy = Math.sin(angle) * speed;
      p.radius = 1 + Math.random() * 1.5;
      p.color = '#e2e8f0';
      p.alpha = 0.9;
      p.life = 0;
      p.maxLife = 12 + Math.floor(Math.random() * 8);
      p.type = 'slash-spark';
    }
  }
}
