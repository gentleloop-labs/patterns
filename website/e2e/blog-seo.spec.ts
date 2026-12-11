import { expect, test } from '@playwright/test';

const slug = 'what-is-erp-exposure-response-prevention';
const title = 'What Is ERP Therapy for OCD? A Plain-English Guide';
const imagePath = `/og/blog/${slug}.png`;

const newArticles = [
  {
    slug: 'can-ocd-go-away',
    title: 'Can OCD Go Away? What Recovery Actually Means',
    contextualLink: '/blog/ocd-flare-up-or-relapse'
  },
  {
    slug: 'how-to-support-someone-with-ocd',
    title: 'How to Support Someone With OCD Without Feeding the Cycle',
    contextualLink: '/blog/reassurance-seeking-ocd'
  },
  {
    slug: 'what-causes-ocd',
    title: 'What Causes OCD? Genetics, Brain, Learning, and Stress',
    contextualLink: '/blog/what-happens-during-an-ocd-assessment'
  },
  {
    slug: 'ocd-at-work',
    title: 'OCD at Work: Symptoms, Disclosure, and Helpful Support',
    contextualLink: '/blog/checking-ocd'
  },
  {
    slug: 'ocd-and-sleep-bedtime-rituals',
    title: 'OCD and Sleep: When Bedtime Becomes a Ritual',
    contextualLink: '/blog/checking-ocd'
  },
  {
    slug: 'ocd-or-adhd',
    title: 'OCD or ADHD? Understanding the Overlap and Differences',
    contextualLink: '/blog/what-happens-during-an-ocd-assessment'
  },
  {
    slug: 'ocd-and-depression',
    title: 'OCD and Depression: When Both Need Attention',
    contextualLink: '/blog/ocd-flare-up-or-relapse'
  },
  {
    slug: 'magical-thinking-ocd',
    title: 'Magical Thinking OCD: When Thoughts Feel Like Actions',
    contextualLink: '/blog/scrupulosity-religious-ocd'
  },
  {
    slug: 'ocd-and-social-media',
    title: 'OCD and Social Media: When Scrolling Becomes Reassurance',
    contextualLink: '/blog/reassurance-seeking-ocd'
  },
  {
    slug: 'can-ocd-themes-change',
    title: 'Can OCD Themes Change? What Stays the Same',
    contextualLink: '/blog/ocd-flare-up-or-relapse'
  },
  {
    slug: 'mindfulness-for-ocd',
    title: 'Mindfulness for OCD: Helpful Practice or Another Ritual?',
    contextualLink: '/blog/pure-o-mental-compulsions'
  },
  {
    slug: 'ocd-and-uncertainty',
    title: 'OCD and Uncertainty: Why Certainty Never Feels Like Enough',
    contextualLink: '/blog/reassurance-seeking-ocd'
  },
  {
    slug: 'mental-review-ocd',
    title: 'Mental Review in OCD: When Replaying Becomes a Ritual',
    contextualLink: '/blog/pure-o-mental-compulsions'
  },
  {
    slug: 'what-is-patterns-ocd-app',
    title: 'What Is Patterns? An OCD App for Noticing the Loop',
    contextualLink: '/blog/when-an-ocd-app-becomes-a-compulsion'
  },
  {
    slug: 'ocd-and-indecision',
    title: 'OCD and Indecision: When a Choice Becomes a Ritual',
    contextualLink: '/blog/ocd-and-uncertainty'
  },
  {
    slug: 'ocd-and-ai-chatbots',
    title: 'OCD and AI Chatbots: When Answers Become Reassurance',
    contextualLink: '/blog/reassurance-seeking-ocd'
  },
  {
    slug: 'compulsive-confessing-ocd',
    title: 'Compulsive Confessing in OCD: When Honesty Becomes a Ritual',
    contextualLink: '/blog/reassurance-seeking-ocd'
  },
  {
    slug: 'false-memory-ocd',
    title: 'False Memory OCD: When Doubt About the Past Takes Over',
    contextualLink: '/blog/checking-ocd'
  },
  {
    slug: 'ocd-in-children-and-teens',
    title: 'OCD in Children and Teens: Signs and How to Help',
    contextualLink: '/blog/how-to-support-someone-with-ocd'
  },
  {
    slug: 'postpartum-ocd',
    title: 'Postpartum OCD: Intrusive Thoughts and Getting Help',
    contextualLink: '/blog/do-i-have-ocd-or-just-intrusive-thoughts'
  },
  {
    slug: 'what-is-a-compulsion-in-ocd',
    title: 'What Is a Compulsion in OCD? Visible and Mental Rituals',
    contextualLink: '/blog/pure-o-mental-compulsions'
  },
  {
    slug: 'hit-and-run-ocd',
    title: 'Hit-and-Run OCD: When Driving Triggers Doubt',
    contextualLink: '/blog/checking-ocd'
  },
  {
    slug: 'doubting-you-have-ocd',
    title: "What If I'm Wrong About Having OCD?",
    contextualLink: '/blog/what-happens-during-an-ocd-assessment'
  },
  {
    slug: 'intrusive-thoughts-mean-i-want-it',
    title: 'Does Having an Intrusive Thought Mean I Want It?',
    contextualLink: '/blog/do-i-have-ocd-or-just-intrusive-thoughts'
  },
  {
    slug: 'why-ocd-targets-what-you-care-about',
    title: 'Why Does OCD Target the Things I Care About Most?',
    contextualLink: '/blog/intrusive-thoughts-mean-i-want-it'
  },
  {
    slug: 'ocd-without-feeling-anxious',
    title: "Is It Still OCD If I Don't Feel Anxious?",
    contextualLink: '/blog/just-right-ocd'
  },
  {
    slug: 'track-ocd-progress-without-every-thought',
    title: 'How to Track OCD Progress Without Tracking Every Thought',
    contextualLink: '/blog/when-an-ocd-app-becomes-a-compulsion'
  },
  {
    slug: 'traveling-with-ocd',
    title: 'Traveling With OCD: When Rituals Follow You',
    contextualLink: '/blog/checking-ocd'
  },
  {
    slug: 'patterns-native-iphone-iphone-duo',
    title: 'Patterns Is Going Native on iPhone. iPhone Duo Is Next',
    contextualLink: '/blog/what-is-patterns-ocd-app'
  },
  {
    slug: 'talking-about-ocd-with-someone-you-trust',
    title: 'Talking About OCD With Someone You Trust',
    contextualLink: '/blog/how-to-support-someone-with-ocd'
  },
  {
    slug: 'why-ocd-makes-simple-tasks-take-so-long',
    title: 'Why Does OCD Make Simple Tasks Take So Long?',
    contextualLink: '/blog/checking-ocd'
  },
  {
    slug: 'why-ocd-feels-louder-when-resting',
    title: 'Why Does OCD Feel Louder When I Finally Have Time to Rest?',
    contextualLink: '/blog/ocd-rumination'
  },
  {
    slug: 'what-counts-as-an-ocd-trigger',
    title: 'What Counts as an OCD Trigger? Ordinary Moments',
    contextualLink: '/blog/what-is-a-compulsion-in-ocd'
  },
  {
    slug: 'why-change-of-plans-feels-hard-with-ocd',
    title: 'Why Can a Change of Plans Feel So Hard With OCD?',
    contextualLink: '/blog/ocd-and-uncertainty'
  },
  {
    slug: 'why-ocd-pulls-others-into-rituals',
    title: 'Why Does OCD Pull Other People Into My Rituals?',
    contextualLink: '/blog/how-to-support-someone-with-ocd'
  },
  {
    slug: 'ocd-interrupts-things-you-enjoy',
    title: 'When OCD Interrupts the Things You Enjoy',
    contextualLink: '/blog/why-ocd-feels-louder-when-resting'
  },
  {
    slug: 'ocd-during-family-gatherings',
    title: 'OCD During Family Gatherings: When a Visit Feels Complicated',
    contextualLink: '/blog/why-ocd-pulls-others-into-rituals'
  },
  {
    slug: 'what-patterns-can-show-beyond-one-difficult-day',
    title: 'What Patterns Can Show You Beyond One Difficult Day',
    contextualLink: '/blog/track-ocd-progress-without-every-thought'
  },
  {
    slug: 'when-a-routine-becomes-an-ocd-rule',
    title: 'When a Helpful Routine Starts Feeling Like an OCD Rule',
    contextualLink: '/blog/just-right-ocd'
  },
  {
    slug: 'ocd-feeling-behind-everyone-else',
    title: 'When OCD Makes You Feel Behind Everyone Else',
    contextualLink: '/blog/why-ocd-makes-simple-tasks-take-so-long'
  },
  {
    slug: 'ocd-and-texting',
    title: 'OCD and Texting: When One Message Takes Too Long',
    contextualLink: '/blog/mental-review-ocd'
  }
];

test.describe('blog SEO', () => {
  test('describes only the articles visible on the blog index', async ({ page }) => {
    await page.goto('/blog');

    const visiblePaths = await page.locator('.post-card h2 a').evaluateAll((links) =>
      links.map((link) => (link as HTMLAnchorElement).pathname)
    );
    const structuredData = await page.locator('script[type="application/ld+json"]').allTextContents();
    const blog = structuredData.map((text) => JSON.parse(text)).find((item) => item['@type'] === 'Blog');

    expect(visiblePaths.length).toBeGreaterThan(0);
    expect(blog.blogPost.map((post: { url: string }) => new URL(post.url).pathname)).toEqual(visiblePaths);
  });

  test('renders concise metadata and an article-specific social card', async ({ page, request }) => {
    await page.goto(`/blog/${slug}`);

    await expect(page).toHaveTitle(`${title} | Patterns`);
    await expect(page.locator('h1')).toHaveText(title);
    await expect(page.locator('meta[property="og:image"]')).toHaveAttribute(
      'content',
      `https://patternsocd.com${imagePath}`
    );
    await expect(page.locator('meta[name="twitter:image"]')).toHaveAttribute(
      'content',
      `https://patternsocd.com${imagePath}`
    );
    await expect(page.locator('meta[property="og:image:alt"]')).toHaveAttribute(
      'content',
      `Patterns article card: ${title}`
    );

    const image = await request.get(imagePath);
    expect(image.ok()).toBe(true);
    expect(image.headers()['content-type']).toContain('image/png');
    expect((await image.body()).byteLength).toBeGreaterThan(10_000);

    await expect(page.getByRole('link', { name: 'OCD medication guide' })).toHaveAttribute(
      'href',
      '/blog/medication-for-ocd'
    );
    await expect(page.getByText('Clinically reviewed by')).toHaveCount(0);
  });

  test('publishes article images through the sitemap and RSS feed', async ({ request }) => {
    const sitemap = await request.get('/sitemap.xml');
    const sitemapBody = await sitemap.text();
    expect(sitemap.ok()).toBe(true);
    expect(sitemapBody).toContain(`https://patternsocd.com${imagePath}`);

    const rss = await request.get('/rss.xml');
    const rssBody = await rss.text();
    expect(rss.ok()).toBe(true);
    expect(rssBody).toContain('xmlns:media="http://search.yahoo.com/mrss/"');
    expect(rssBody).toContain(`media:content url="https://patternsocd.com${imagePath}"`);
  });

  for (const article of newArticles) {
    test(`publishes ${article.slug} with metadata, sources, and internal links`, async ({
      page,
      request
    }) => {
      const articleImage = `/og/blog/${article.slug}.png`;
      await page.goto(`/blog/${article.slug}`);

      await expect(page).toHaveTitle(`${article.title} | Patterns`);
      await expect(page.locator('h1')).toHaveText(article.title);
      await expect(page.locator('meta[property="og:image"]')).toHaveAttribute(
        'content',
        `https://patternsocd.com${articleImage}`
      );
      await expect(page.getByRole('heading', { name: 'Sources' })).toBeVisible();
      await expect(page.locator(`a[href="${article.contextualLink}"]`).first()).toBeVisible();

      const image = await request.get(articleImage);
      expect(image.ok()).toBe(true);
      expect(image.headers()['content-type']).toContain('image/png');
    });
  }
});
