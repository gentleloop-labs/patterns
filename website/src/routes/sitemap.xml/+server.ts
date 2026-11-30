import {
  allTags,
  blogCategories,
  postsByCategory,
  postsByDate,
  postsByTag,
  postsForPage,
  totalPages,
  type BlogPost
} from '$lib/data/blog';
import { links } from '$lib/data/links';
import type { RequestHandler } from './$types';

export const prerender = true;

type Entry = {
  /** Path without a leading slash. `links.site` already ends in one. */
  path: string;
  lastmod: string;
  changefreq: 'daily' | 'weekly' | 'monthly';
  priority: string;
  images?: { loc: string; title: string }[];
};

/**
 * Bump when any static marketing route below changes in a crawl-meaningful way
 * (copy, structure, or primary media). Blog lastmod comes from post frontmatter.
 */
const STATIC_LASTMOD = '2026-11-22';

/**
 * Hand-maintained entries for the static marketing routes. Blog URLs are
 * derived from the post files below, so publishing a post never needs an edit
 * here - that is the whole reason this file replaced static/sitemap.xml.
 */
const staticEntries: Entry[] = [
  {
    path: '',
    lastmod: STATIC_LASTMOD,
    changefreq: 'weekly',
    priority: '1.0',
    images: [
      {
        loc: `${links.site}assets/screens/ios-delay.webp`,
        title: 'Patterns 2.0, the native iPhone app, during a compulsion delay'
      },
      {
        loc: `${links.site}assets/screens/android-delay.webp`,
        title: 'Patterns for Android during a compulsion delay'
      },
      {
        loc: `${links.site}assets/mockups/ybocs-app-ui-v1.png`,
        title: 'Patterns OCD severity self-check results with demonstration data'
      },
      {
        loc: `${links.site}assets/people/reflection-v4-1536.jpg`,
        title: 'A person using a journal during an ordinary moment at home'
      },
      {
        loc: `${links.site}assets/people/everyday-pause-v2-1536.jpg`,
        title: 'A person pausing with a phone during an everyday journey'
      },
      {
        loc: `${links.site}og/patterns-share-v2.png`,
        title: 'Patterns private OCD journal and ERP app share preview'
      }
    ]
  },
  { path: 'get', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.9' },
  { path: 'ocd', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.8' },
  { path: 'erp', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.8' },
  { path: 'cbt', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.8' },
  { path: 'toolkit', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.8' },
  { path: 'learn', lastmod: STATIC_LASTMOD, changefreq: 'weekly', priority: '0.9' },
  {
    path: 'about/aftaab-siddiqui',
    lastmod: STATIC_LASTMOD,
    changefreq: 'monthly',
    priority: '0.6'
  },
  {
    path: 'editorial-policy',
    lastmod: STATIC_LASTMOD,
    changefreq: 'monthly',
    priority: '0.6'
  },
  { path: 'roadmap', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.7' },
  { path: 'faq', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.7' },
  { path: 'privacy', lastmod: STATIC_LASTMOD, changefreq: 'monthly', priority: '0.5' }
];

/** A collection changes when a post it actually displays is published or updated. */
function latestPostChange(posts: BlogPost[], fallback = STATIC_LASTMOD): string {
  if (posts.length === 0) return fallback;
  return posts.reduce((latest, post) => {
    const change = post.updated > post.date ? post.updated : post.date;
    return change > latest ? change : latest;
  }, '');
}

function escapeXml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function renderEntry(entry: Entry): string {
  const images = (entry.images ?? [])
    .map(
      (image) =>
        `    <image:image>\n` +
        `      <image:loc>${escapeXml(image.loc)}</image:loc>\n` +
        `      <image:title>${escapeXml(image.title)}</image:title>\n` +
        `    </image:image>\n`
    )
    .join('');

  return (
    `  <url>\n` +
    `    <loc>${escapeXml(links.site + entry.path)}</loc>\n` +
    `    <lastmod>${entry.lastmod}</lastmod>\n` +
    `    <changefreq>${entry.changefreq}</changefreq>\n` +
    `    <priority>${entry.priority}</priority>\n` +
    images +
    `  </url>\n`
  );
}

export const GET: RequestHandler = () => {
  const entries: Entry[] = [
    ...staticEntries.map((entry) =>
      entry.path === ''
        ? { ...entry, lastmod: latestPostChange(postsForPage(1).slice(0, 3)) }
        : entry
    ),
    { path: 'blog', lastmod: latestPostChange(postsForPage(1)), changefreq: 'daily', priority: '0.7' },
    // Page 1 is /blog, so paginated pages start at 2.
    ...Array.from({ length: Math.max(0, totalPages - 1) }, (_, i) => ({
      path: `blog/page/${i + 2}`,
      lastmod: latestPostChange(postsForPage(i + 2)),
      changefreq: 'weekly' as const,
      priority: '0.4'
    })),
    ...allTags.map(({ tag }) => ({
      path: `blog/tag/${tag}`,
      lastmod: latestPostChange(postsByTag(tag)),
      changefreq: 'weekly' as const,
      priority: '0.5'
    })),
    ...blogCategories.map((category) => ({
      path: `learn/${category.slug}`,
      lastmod: latestPostChange(postsByCategory(category.slug)),
      changefreq: 'weekly' as const,
      priority: '0.7'
    })),
    ...postsByDate.map((post) => ({
      path: `blog/${post.slug}`,
      lastmod: post.updated,
      changefreq: 'monthly' as const,
      priority: '0.6',
      images: [
        {
          loc: `${links.site}og/blog/${post.slug}.png`,
          title: `${post.title} - Patterns OCD guide`
        }
      ]
    }))
  ];

  const body =
    `<?xml version="1.0" encoding="UTF-8"?>\n` +
    `<urlset\n` +
    `  xmlns="http://www.sitemaps.org/schemas/sitemap/0.9"\n` +
    `  xmlns:image="http://www.google.com/schemas/sitemap-image/1.1"\n` +
    `>\n` +
    entries.map(renderEntry).join('') +
    `</urlset>\n`;

  return new Response(body, {
    headers: {
      'Content-Type': 'application/xml; charset=utf-8',
      'Cache-Control': 'public, max-age=3600'
    }
  });
};
