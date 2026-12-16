<script lang="ts">
  import ContentContainer from '$lib/components/ContentContainer.svelte';
  import Mascot from '$lib/components/Mascot.svelte';
  import DeviceFrame from '$lib/components/DeviceFrame.svelte';
  import StoreButton from '$lib/components/StoreButton.svelte';
  import { proPricing } from '$lib/data/pricing';
  import { logEvent } from '$lib/utils/analytics';

  function seePro(e: MouseEvent) {
    logEvent('offer_hero_click', { offer: 'pro_christmas_25_off' });
    const el = document.getElementById('pricing');
    if (!el) return;
    e.preventDefault();
    el.scrollIntoView({ behavior: 'smooth', block: 'start' });
    // Lower sections use content-visibility: auto; correct once heights are known.
    window.addEventListener(
      'scrollend',
      () => el.scrollIntoView({ behavior: 'smooth', block: 'start' }),
      { once: true }
    );
  }
</script>

<section class="offer" aria-labelledby="offer-title">
  <ContentContainer>
    <div class="grid">
      <div class="copy">
        <h2 id="offer-title" class="headline serif">Patterns Pro is 25% off for Christmas, until the end of the year.</h2>

        <p class="price">
          <Mascot size={60} class="offer-mascot" />
          <span class="now serif">{proPricing.currentUsd}</span>
          <span class="was"><span class="sr-only">Previously</span><s>{proPricing.previousUsd}</s></span>
          <span class="once">one payment, yours to keep</span>
        </p>

        <p class="body">
          Exposure ladders, structured ERP programs, urge surfing, and uncertainty training. No
          subscription. The core app stays free.
        </p>

        <div class="actions">
          <StoreButton store="app_store" placement="hero" />
          <StoreButton store="play_store" placement="hero" />
        </div>

        <p class="meta">
          <a href="/#pricing" onclick={seePro}>What is in Pro</a>
          <span class="dot" aria-hidden="true">·</span>
          <span>US price. Your store shows your local price.</span>
        </p>
      </div>

      <div class="device">
        <DeviceFrame
          platform="ios"
          src="/assets/screens/ios-ladder.webp"
          alt="Patterns Pro on iPhone: an exposure ladder, with steps ordered from least to most distressing"
          loading="eager"
        />
      </div>
    </div>
  </ContentContainer>
</section>

<style>
  .offer {
    overflow: hidden;
    background: var(--surface);
    border-bottom: 1px solid var(--border);
  }

  .grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 320px;
    align-items: end;
    gap: 64px;
    max-width: 960px;
    margin: 0 auto;
  }

  .copy {
    padding: 72px 0;
    align-self: center;
  }

  .headline {
    margin: 0;
    max-width: 560px;
    /* Keep the last line clear of the mascot sitting on the rule below. */
    padding-right: 76px;
    font-size: clamp(36px, 4.6vw, 54px);
    line-height: 1.08;
    font-weight: 500;
    letter-spacing: -0.02em;
  }

  .price {
    position: relative;
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: 6px 14px;
    margin: 28px 0 0;
    padding-top: 24px;
    border-top: 1px solid var(--border);
  }

  /* Sits on the rule above the price, at its far end. */
  .price :global(.offer-mascot) {
    position: absolute;
    right: 8px;
    bottom: calc(100% - 2px);
  }

  .now {
    font-size: 44px;
    font-weight: 500;
    line-height: 1;
    letter-spacing: -0.02em;
  }

  .was {
    color: var(--text-secondary);
    font-size: 20px;
  }

  .once {
    color: var(--text-secondary);
    font-size: 15px;
  }

  .body {
    margin: 16px 0 0;
    max-width: 480px;
    color: var(--text-secondary);
    font-size: 17px;
    line-height: 1.6;
  }

  .actions {
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    margin-top: 28px;
  }

  .meta {
    display: flex;
    flex-wrap: wrap;
    gap: 4px 10px;
    margin: 18px 0 0;
    color: var(--text-secondary);
    font-size: 13px;
  }

  .meta a {
    color: var(--accent);
    font-weight: 600;
  }

  .meta a:hover {
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  /* The phone sits on the section's bottom edge and is cropped by it, so the
     screen reads as the product rather than an illustration. */
  .device {
    margin-bottom: -38%;
    padding-top: 48px;
  }

  .device :global(img) {
    display: block;
    width: 100%;
    height: auto;
  }

  .sr-only {
    position: absolute;
    width: 1px;
    height: 1px;
    padding: 0;
    margin: -1px;
    overflow: hidden;
    clip: rect(0, 0, 0, 0);
    white-space: nowrap;
    border: 0;
  }

  @media (max-width: 799px) {
    .grid {
      grid-template-columns: 1fr;
      gap: 0;
    }

    .copy {
      padding: 44px 0 36px;
    }

    .meta {
      flex-direction: column;
    }

    .dot {
      display: none;
    }

    .device {
      width: 240px;
      margin: 0 auto -60%;
      padding-top: 0;
    }
  }
</style>
