<script lang="ts">
  /**
   * The Patterns mascot: a small gold pebble whose antenna is the logo's open
   * arc and centre dot. Flat, two tones, the brand gold. Decorative only.
   */
  let { size = 64, class: className = '' }: { size?: number; class?: string } = $props();
</script>

<svg
  class="mascot {className}"
  width={size}
  height={size}
  viewBox="0 0 64 64"
  aria-hidden="true"
  focusable="false"
>
  <!-- Antenna: the logo's arc and dot. -->
  <path d="M31 17 C30 10 35 5.5 41 7.5" fill="none" stroke="#ecc15a" stroke-width="3" stroke-linecap="round" />
  <circle cx="44" cy="9.5" r="2.6" fill="#ecc15a" />

  <!-- Feet, then body. -->
  <ellipse cx="24" cy="56" rx="4.5" ry="2.6" fill="#c99a1e" />
  <ellipse cx="40" cy="56" rx="4.5" ry="2.6" fill="#c99a1e" />
  <path d="M9 41 C9 25 19 16 32 16 C45 16 55 25 55 41 C55 51.5 46 56 32 56 C18 56 9 51.5 9 41 Z" fill="#ecc15a" />

  <!-- Face, glancing left toward the price. -->
  <g class="eyes" fill="#1d1704">
    <ellipse cx="23" cy="35" rx="2.3" ry="3.1" />
    <ellipse cx="37" cy="35" rx="2.3" ry="3.1" />
  </g>
  <circle cx="18" cy="42" r="2.6" fill="#d9822b" opacity="0.35" />
  <circle cx="42" cy="42" r="2.6" fill="#d9822b" opacity="0.35" />
  <path d="M26 42.5 Q30 45.5 34 42.5" fill="none" stroke="#1d1704" stroke-width="2" stroke-linecap="round" />
</svg>

<style>
  .mascot {
    display: block;
    overflow: visible;
  }

  .eyes {
    transform-box: fill-box;
    transform-origin: center;
    animation: blink 5s infinite;
  }

  @keyframes blink {
    0%,
    94%,
    100% {
      transform: scaleY(1);
    }
    96% {
      transform: scaleY(0.1);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .eyes {
      animation: none;
    }
  }
</style>
