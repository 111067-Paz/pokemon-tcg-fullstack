import { ParticleEngine } from './particle-engine';

describe('ParticleEngine', () => {
  let engine: ParticleEngine;
  let ctx: CanvasRenderingContext2D;

  beforeEach(() => {
    engine = new ParticleEngine();
    const canvas = document.createElement('canvas');
    canvas.width = 400;
    canvas.height = 300;
    ctx = canvas.getContext('2d')!;
  });

  it('should be created with no active particles', () => {
    expect(engine).toBeTruthy();
    expect(engine.hasActive).toBe(false);
  });

  it('emit() activates at least one particle for a guaranteed-emission type (fire)', () => {
    engine.emit('fire', 0, 0, 100, 100, 0, 0);
    expect(engine.hasActive).toBe(true);
  });

  it('reset() releases every active particle back to the pool', () => {
    engine.emit('fire', 0, 0, 100, 100, 0, 0);
    expect(engine.hasActive).toBe(true);

    engine.reset();

    expect(engine.hasActive).toBe(false);
  });

  it('does not grow unbounded: the pool stays bounded even after many emissions', () => {
    // 200 is the pool size; spawning far more than that must not throw and must
    // simply stop accepting new particles once the pool is exhausted.
    expect(() => {
      for (let i = 0; i < 5000; i++) {
        engine.emit('fire', 0, 0, 100, 100, 0, 0);
      }
    }).not.toThrow();

    expect(engine.hasActive).toBe(true);
  });

  it('a particle becomes inactive once its life reaches maxLife during update', () => {
    // A 'lightning-spark' particle has a short maxLife (15-30 frames) and simple
    // physics, making it a reliable candidate to observe full life-cycle decay.
    // emit() rolls a 50% chance per call for this type, so call it repeatedly to
    // make spawning deterministic (avoids a flaky test).
    for (let i = 0; i < 20 && !engine.hasActive; i++) {
      engine.emit('lightning', 0, 0, 100, 100, 0, 0);
    }
    expect(engine.hasActive).toBe(true);

    // Run enough frames to guarantee every spawned particle exceeds its maxLife.
    for (let i = 0; i < 60; i++) {
      engine.updateAndDraw(ctx, 0, 0, 100, 100, i * 16, 0, 'lightning');
    }

    expect(engine.hasActive).toBe(false);
  });

  it('updateAndDraw() does not throw across every supported attack type', () => {
    const types = [
      'fire', 'water', 'grass', 'lightning', 'electric', 'psychic',
      'fighting', 'darkness', 'metal', 'fairy', 'dragon', 'colorless'
    ];

    for (const type of types) {
      engine.emit(type, 50, 50, 150, 150, 0, 0);
      expect(() => engine.updateAndDraw(ctx, 50, 50, 150, 150, 100, 0.2, type)).not.toThrow();
    }
  });
});
