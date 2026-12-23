import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';

export const CAT_PHRASES = [
  'Мур. Документи під надійною охороною.',
  'Цей наказ я вже погодив. Лапою.',
  'Відпустку погоджено. Мою.',
  'Я не сплю, я архівую.',
  'Без печатки не гладити! Гаразд, можна.',
  'Хто взяв мою коробку з-під паперу?',
  'Нарада? Я візьму на себе муркотіння.',
  'Ваш запит у черзі. Перед ним лише мій обід.',
];

const AWAKE_MS = 4000;

// Just for fun: fills the empty home page until it has real content. Sleeps until petted.
@Component({
  selector: 'app-office-cat',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <p class="speech" role="status" [class.visible]="awake()">{{ phrase() }}</p>
    <button type="button" aria-label="Погладити кота" [class.awake]="awake()" (click)="pet()">
      <svg viewBox="0 0 240 190" width="240" height="190" aria-hidden="true">
        <g class="papers">
          <rect x="30" y="168" width="180" height="14" rx="3" />
          <rect x="38" y="154" width="170" height="14" rx="3" />
          <rect x="28" y="140" width="176" height="14" rx="3" />
        </g>
        <path class="tail" d="M186 128 q34 -4 28 -36 q-3 -14 -14 -10" />
        <g class="body">
          <ellipse class="fur" cx="130" cy="108" rx="66" ry="34" />
          <path class="stripe" d="M122 75 v16 M140 75 v16 M158 80 v14" />
        </g>
        <path class="fur" d="M42 72 L46 38 L68 54 Z M108 72 L104 38 L82 54 Z" />
        <ellipse class="fur" cx="75" cy="86" rx="38" ry="34" />
        <path class="stripe" d="M75 54 v12 M66 56 v8 M84 56 v8" />
        <g class="face">
          @if (awake()) {
            <circle class="eye" cx="60" cy="84" r="5" />
            <circle class="eye" cx="90" cy="84" r="5" />
          } @else {
            <path d="M53 84 q7 7 14 0 M83 84 q7 7 14 0" />
          }
          <path d="M75 97 v4 M75 101 q-5 6 -10 1 M75 101 q5 6 10 1" />
          <path d="M44 94 l-18 -3 M44 100 l-18 3 M106 94 l18 -3 M106 100 l18 3" />
        </g>
        <path class="nose" d="M71 93 h8 l-4 5 Z" />
        <ellipse class="fur" cx="58" cy="135" rx="16" ry="8" />
        <ellipse class="fur" cx="94" cy="135" rx="16" ry="8" />
        @if (!awake()) {
          <g class="zzz">
            <text x="116" y="52" font-size="16">z</text>
            <text x="130" y="38" font-size="20">z</text>
            <text x="147" y="22" font-size="25">Z</text>
          </g>
        }
      </svg>
    </button>
  `,
  styles: `
    :host { display: flex; flex-direction: column; align-items: center; }
    .speech {
      min-height: 24px;
      margin: 0 0 12px;
      padding: 8px 16px;
      border: 1px solid var(--mat-sys-outline-variant);
      border-radius: 16px;
      text-align: center;
      opacity: 0;
      transition: opacity 0.2s;
    }
    .speech.visible { opacity: 1; }
    button { padding: 8px; border: 0; border-radius: 16px; background: none; cursor: pointer; }
    button:focus-visible { outline: 2px solid var(--mat-sys-primary); }
    svg { display: block; max-width: 100%; }
    .papers rect { fill: var(--mat-sys-surface); stroke: var(--mat-sys-outline); stroke-width: 1.5; }
    .fur { fill: #e8a04c; }
    .stripe, .face path { fill: none; stroke-width: 3; stroke-linecap: round; }
    .stripe { stroke: #b9722a; }
    .face path { stroke: #4a2c12; stroke-width: 2; }
    .eye { fill: #4a2c12; }
    .nose { fill: #d9707a; }
    .tail { fill: none; stroke: #e8a04c; stroke-width: 13; stroke-linecap: round; transform-origin: 186px 128px; }
    .zzz { fill: var(--mat-sys-on-surface-variant); }
    @media (prefers-reduced-motion: no-preference) {
      .body { transform-origin: 130px 142px; animation: breathe 3.5s ease-in-out infinite; }
      .awake .tail { animation: wag 0.6s ease-in-out infinite alternate; }
      .zzz text { animation: snooze 3s ease-in-out infinite; }
      .zzz text:nth-child(2) { animation-delay: 0.4s; }
      .zzz text:nth-child(3) { animation-delay: 0.8s; }
    }
    @keyframes breathe { 50% { transform: scaleY(1.05); } }
    @keyframes wag { from { transform: rotate(-6deg); } to { transform: rotate(10deg); } }
    @keyframes snooze { 0%, 100% { opacity: 0; } 50% { opacity: 1; } }
  `,
})
export class OfficeCat {
  private sleepTimer: ReturnType<typeof setTimeout> | undefined;
  protected readonly awake = signal(false);
  protected readonly phrase = signal('');

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.sleepTimer));
  }

  protected pet(): void {
    const others = CAT_PHRASES.filter((p) => p !== this.phrase());
    this.phrase.set(others[Math.floor(Math.random() * others.length)] ?? '');
    this.awake.set(true);
    clearTimeout(this.sleepTimer);
    this.sleepTimer = setTimeout(() => this.awake.set(false), AWAKE_MS);
  }
}
