<script lang="ts">
  import Seo from '$lib/components/Seo.svelte';
  import OfferHero from '$lib/sections/OfferHero.svelte';
  import Hero from '$lib/sections/Hero.svelte';
  import TrustStrip from '$lib/sections/TrustStrip.svelte';
  import Understanding from '$lib/sections/Understanding.svelte';
  import EverydayMoments from '$lib/sections/EverydayMoments.svelte';
  import Features from '$lib/sections/Features.svelte';
  import Preview from '$lib/sections/Preview.svelte';
  import YbocsSpotlight from '$lib/sections/YbocsSpotlight.svelte';
  import BuiltForErp from '$lib/sections/BuiltForErp.svelte';
  import RecoveryToolkit from '$lib/sections/RecoveryToolkit.svelte';
  import CommunityProof from '$lib/sections/CommunityProof.svelte';
  import PriceDrop from '$lib/sections/PriceDrop.svelte';
  import LatestArticles from '$lib/sections/LatestArticles.svelte';
  import Faq from '$lib/sections/Faq.svelte';
  import Download from '$lib/sections/Download.svelte';
  import Support from '$lib/sections/Support.svelte';
  import Footer from '$lib/sections/Footer.svelte';
  import { links } from '$lib/data/links';
  import { site } from '$lib/data/site';
  import { proPricing } from '$lib/data/pricing';
  import { homepageFaqs } from '$lib/data/faq';

  const jsonLd = [
    {
      '@context': 'https://schema.org',
      '@type': 'SoftwareApplication',
      name: 'Patterns',
      alternateName: [
        'Patterns - OCD Tracker & Journal',
        'Patterns OCD App',
        'Patterns OCD Journaling',
        'Patterns ERP Journal',
        'CBT & ERP App for OCD'
      ],
      applicationCategory: 'HealthApplication',
      applicationSubCategory: 'Mental Health',
      operatingSystem: 'iOS, Android',
      keywords: 'OCD app, CBT app, ERP app, CBT app for OCD, OCD tracker, ERP journal',
      description:
        'Patterns is a privacy-first OCD app and daily journaling app for iPhone and Android, built around Exposure and Response Prevention (ERP) - the CBT-based therapy proven for OCD. Record intrusive thoughts and compulsions, rate distress, delay urges, journal reflections, and review your patterns over time - all kept local on your device.',
      url: links.site,
      image: site.ogImage,
      screenshot: [
        `${links.site}assets/screens/ios-delay.webp`,
        `${links.site}assets/screens/ios-today.webp`,
        `${links.site}assets/screens/ios-practice.webp`,
        `${links.site}assets/screens/ios-journal.webp`,
        `${links.site}assets/screens/ios-insights.webp`,
        `${links.site}assets/screens/android-delay.webp`,
        `${links.site}assets/screens/android-today.webp`,
        `${links.site}assets/screens/android-practice.webp`,
        `${links.site}assets/screens/android-journal.webp`,
        `${links.site}assets/screens/android-insights.webp`
      ],
      downloadUrl: `${links.site}#download`,
      installUrl: links.ios,
      sameAs: [links.ios, links.playStore, links.github],
      softwareHelp: links.issues,
      license: links.license,
      // No softwareVersion: iPhone (2.x, native) and Android (1.x) ship on
      // separate version lines, so one number here would be wrong for one of them.
      availableOnDevice: ['iPhone', 'Android devices'],
      featureList: [
        'CBT-based ERP tools for OCD (exposure and response prevention)',
        'Private OCD journal for dated reflections',
        'OCD self-tracking for obsessions, compulsions, triggers, and responses',
        'Distress (SUDS 0–10) rating and trend analysis',
        'Compulsion Delay Tool to support ERP practice',
        'Recovery toolkit with guided ERP, emergency toolkit, and coping library',
        'Patterns Pro: exposure hierarchy builder, urge surfing, response-prevention and uncertainty training',
        'Structured ERP programs, behavioral experiments, action planner, and recovery metrics',
        'Private OCD severity self-check informed by Y-BOCS severity dimensions',
        'Longitudinal self-check history and trends',
        'Optional PDF export for discussion with a clinician',
        'Mobile app for iOS and Android',
        'Local-first storage - no accounts or cloud sync',
        'Optional app lock with Face ID or device passcode',
        'Manual JSON export and import for backups'
      ],
      offers: [
        { '@type': 'Offer', name: 'Patterns (free)', price: '0', priceCurrency: 'USD' },
        {
          '@type': 'Offer',
          name: 'Patterns Pro (one-time unlock)',
          category: 'One-time purchase',
          priceSpecification: {
            '@type': 'PriceSpecification',
            price: proPricing.currentUsdAmount,
            priceCurrency: proPricing.currency
          }
        }
      ],
      author: { '@type': 'Person', name: site.author.name, url: site.author.url },
      publisher: { '@type': 'Organization', name: site.publisher.name, url: site.publisher.url }
    },
    {
      '@context': 'https://schema.org',
      '@type': 'Organization',
      name: 'MaskedSyntax',
      url: links.maskedsyntax,
      logo: site.logoUrl,
      sameAs: ['https://github.com/maskedsyntax']
    },
    {
      '@context': 'https://schema.org',
      '@type': 'WebSite',
      name: 'Patterns',
      url: links.site,
      description:
        'Patterns is the official website for the private OCD tracker, ERP journal, and mental health journaling app.',
      inLanguage: 'en',
      publisher: { '@type': 'Organization', name: 'MaskedSyntax' }
    },
    {
      '@context': 'https://schema.org',
      '@type': 'WebPage',
      name: 'Patterns OCD Tracker & Journal',
      url: links.site,
      description:
        'Download Patterns, a private OCD tracker and journaling app for iPhone and Android.',
      primaryImageOfPage: {
        '@type': 'ImageObject',
        url: `${links.site}assets/screens/ios-delay.webp`,
        width: 640,
        height: 1308
      },
      about: [
        { '@type': 'MedicalCondition', name: 'Obsessive-Compulsive Disorder' },
        { '@type': 'Thing', name: 'Exposure and Response Prevention' },
        { '@type': 'Thing', name: 'OCD tracking app' },
        { '@type': 'Thing', name: 'Private journaling app' }
      ],
      isPartOf: { '@type': 'WebSite', name: 'Patterns', url: links.site }
    }
  ];
</script>

<Seo
  title="Patterns - Private OCD App & ERP Journal (CBT for OCD)"
  description="Patterns is a private OCD app for tracking obsessions, compulsions, and distress - built around ERP, the CBT-based therapy for OCD. Local-first, no accounts."
  keywords="ocd app, cbt app, erp app, cbt app for ocd, OCD tracker app, OCD journal app, ERP journal app, exposure response prevention app, intrusive thoughts tracker, compulsion tracker, distress tracking app, private journaling app, mental health journal, obsessive compulsive self-tracking, local-first journal, OCD app for iPhone, OCD tracking app for Android"
  {jsonLd}
/>

<OfferHero />
<Hero />
<TrustStrip />
<Preview />
<Understanding />
<EverydayMoments />
<Features />
<YbocsSpotlight />
<BuiltForErp />
<RecoveryToolkit />
<CommunityProof />
<PriceDrop />
<LatestArticles />
<Faq variant="home" items={homepageFaqs} />
<Download />
<Support />
<Footer />
