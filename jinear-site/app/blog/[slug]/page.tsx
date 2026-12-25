import { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import CoverVideo from "@/components/coverVideo/CoverVideo";
import SitePage from "@/components/sitePage/SitePage";
import { BackChevron, ForwardChevron } from "@/components/sitePage/Chevrons";
import site from "@/components/sitePage/SitePage.module.scss";
import { Mdx, mdxComponents } from "@/components/mdx/mdxComponents";
import { MAINTAINER_NAME, SITE_URL } from "@/utils/constants";
import { buildMetadata, MAINTAINER_JSON_LD, OG_IMAGE } from "@/utils/seo";
import { getAllPosts, getPost, getPublishedSlugs, type PostMeta } from "@/lib/posts";
import styles from "../blog.module.scss";

const AVATAR = "https://storage.googleapis.com/jinear-b0/web-assets/jinear-homescreen-images/v3/ben.jpg";

interface Params {
  params: { slug: string };
}

// Fully enumerate posts at build time; reject anything not generated.
export const dynamicParams = false;

export function generateStaticParams() {
  return getPublishedSlugs().map((slug) => ({ slug }));
}

export function generateMetadata({ params }: Params): Metadata {
  const post = getPost(params.slug);
  if (!post) return { title: "Post not found", robots: { index: false, follow: false } };
  return buildMetadata({
    title: post.title,
    description: post.description,
    path: `/blog/${post.slug}/`,
    image: post.cover ? { ...OG_IMAGE, url: post.cover, alt: post.title } : OG_IMAGE,
    openGraph: {
      type: "article",
      publishedTime: post.pubDate,
      modifiedTime: post.updatedDate || post.pubDate,
      authors: post.author ? [post.author] : undefined,
      tags: post.tags,
    },
  });
}

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString("en-US", {
    year: "numeric",
    month: "short",
    day: "numeric",
  });
}

const PostCover = ({ post }: { post: PostMeta }) => {
  if (post.coverVideo) {
    return <CoverVideo className={styles.cover} videoUrl={post.coverVideo} posterUrl={post.cover} />;
  }
  return post.cover ? <img className={styles.cover} src={post.cover} alt="" /> : null;
};

export default function BlogPostPage({ params }: Params) {
  const post = getPost(params.slug);
  if (!post || post.draft) notFound();

  const url = `${SITE_URL}/blog/${post.slug}/`;
  const author = post.author || "Jin";
  const firstTag = post.tags?.[0];

  // Newest-first list: "Previous" is the newer neighbour, "Next" the older one.
  const all = getAllPosts();
  const idx = all.findIndex((p) => p.slug === post.slug);
  const prev = idx > 0 ? all[idx - 1] : null;
  const next = idx >= 0 && idx < all.length - 1 ? all[idx + 1] : null;

  const blogPostingJsonLd = {
    "@context": "https://schema.org",
    "@type": "BlogPosting",
    headline: post.title,
    description: post.description,
    datePublished: post.pubDate,
    dateModified: post.updatedDate || post.pubDate,
    author: post.author === MAINTAINER_NAME ? MAINTAINER_JSON_LD : { "@type": "Person", name: post.author || "Jinear" },
    publisher: {
      "@type": "Organization",
      name: "Jinear",
      logo: { "@type": "ImageObject", url: `${SITE_URL}/images/icon/icon-512x512.png` },
    },
    mainEntityOfPage: { "@type": "WebPage", "@id": url },
    url,
    image: post.cover,
    keywords: post.tags?.join(", "),
  };

  const breadcrumbJsonLd = {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: [
      { "@type": "ListItem", position: 1, name: "Blog", item: `${SITE_URL}/blog/` },
      { "@type": "ListItem", position: 2, name: post.title, item: url },
    ],
  };

  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(blogPostingJsonLd) }}
      />
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(breadcrumbJsonLd) }}
      />
      <SitePage activeNavLink="blog">
        <Link className={site.backLink} href="/blog">
          <BackChevron />
          All posts
        </Link>

        <header className={site.articleHeader}>
          <PostCover post={post} />
          <p className={site.meta}>
            {firstTag && `${firstTag.charAt(0).toUpperCase()}${firstTag.slice(1)} · `}
            <time dateTime={post.pubDate}>{formatDate(post.pubDate)}</time>
          </p>
          <h1 className={site.articleTitle}>{post.title}</h1>
          <div className={site.byline}>
            <img className={site.avatar} src={AVATAR} alt="" />
            <span>
              By {author === MAINTAINER_NAME ? <Link href="/about">{author}</Link> : author}
            </span>
          </div>
        </header>

        <article className={site.articleBody}>
          <Mdx source={post.content} components={mdxComponents} />
        </article>

        {post.tags?.length ? <p className={styles.tags}>Filed under {post.tags.join(", ")}.</p> : null}

        <section className={styles.authorNote} aria-label="About the author">
          <img className={styles.authorAvatar} src={AVATAR} alt="" />
          <div className={styles.authorText}>
            <p className={styles.authorName}>Written by {author}</p>
            <p>
              I build and maintain Jinear in the open. Mostly I write here when something ships, or when I&apos;ve
              changed my mind about how the product should work.
            </p>
          </div>
        </section>

        {prev || next ? (
          <nav className={styles.pager} aria-label="More posts">
            {prev ? (
              <Link className={styles.pagerLink} href={`/blog/${prev.slug}`}>
                <span className={styles.pagerDirection}>
                  <BackChevron />
                  Previous
                </span>
                <span className={styles.pagerTitle}>{prev.title}</span>
              </Link>
            ) : (
              <span className={styles.pagerSpacer} />
            )}
            {next ? (
              <Link className={`${styles.pagerLink} ${styles.pagerNext}`} href={`/blog/${next.slug}`}>
                <span className={styles.pagerDirection}>
                  Next
                  <ForwardChevron />
                </span>
                <span className={styles.pagerTitle}>{next.title}</span>
              </Link>
            ) : (
              <span className={styles.pagerSpacer} />
            )}
          </nav>
        ) : null}
      </SitePage>
    </>
  );
}
