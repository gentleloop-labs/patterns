/**
 * Patterns Pro pricing, kept in one place so the page, the FAQ, and the
 * JSON-LD offer cannot drift apart.
 *
 * Pro rose to $39.99 on 16 August 2026 and came back down to $19.99 on
 * 31 August 2026. On 16 December 2026 it dropped to $14.99 for Christmas, with
 * the regional (PPP) prices cut by the same ~25%. The App Store Connect price
 * schedule returns every storefront to its $19.99-based price on 1 January
 * 2027, so the "was" price is $19.99, not $39.99. The old figure stays here on
 * purpose: a drop is only legible if the site says what the price used to be.
 *
 * Only the US price is published. Every other storefront is priced off Apple's
 * equalized ladder, and India is priced manually, so quoting local figures on
 * the site is more upkeep than it is worth.
 */
export const proPricing = {
  previousUsd: '$19.99',
  currentUsd: '$14.99',
  currentUsdAmount: '14.99',
  currency: 'USD',
  /** The Christmas price runs to the end of 2026. On 1 January 2027 set this
   *  back to $19.99 and remove the offer strip and OfferHero. */
  offerEnds: '31 December'
} as const;
