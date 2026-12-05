import { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import BareNav from "@/components/homepage/bareNav/BareNav";
import BareFooter from "@/components/homepage/bareFooter/BareFooter";
import { Mdx, mdxComponents } from "@/components/mdx/mdxComponents";
import VideoEmbed from "@/components/videoEmbed/VideoEmbed";
import { MAINTAINER_NAME, SITE_URL } from "@/utils/constants";
import { buildMetadata, MAINTAINER_JSON_LD } from "@/utils/seo";
import { getAllGuides, getGuide, getPublishedGuideSlugs, youTubeThumbnailUrlOf } from "@/lib/guides";
import blogStyles from "../../blog/blog.module.scss";
import styles from "../guides.module.scss";

interface GuidePageParams {
  params: { slug: string };
}

export const dynamicParams = false;

export const generateStaticParams = () => getPublishedGuideSlugs().map((slug) => ({ slug }));

export const generateMetadata = ({ params }: GuidePageParams): Metadata => {
  const guide = getGuide(params.slug);
  if (!guide) {
    return { title: "Guide not found", robots: { index: false, follow: false } };
  }
  return buildMetadata({
    title: guide.title,
    description: guide.description,
    path: `/guides/${guide.slug}/`,
    openGraph: {
      type: "article",
      publishedTime: guide.pubDate,
      modifiedTime: guide.updatedDate || guide.pubDate,
      authors: guide.author ? [guide.author] : undefined,
      tags: guide.tags,
    },
  });
};

const formatDate = (isoDate: string) =>
  new Date(isoDate).toLocaleDateString("en-US", { year: "numeric", month: "short", day: "numeric" });

const GuidePage = ({ params }: GuidePageParams) => {
  const guide = getGuide(params.slug);
  if (!guide || guide.draft) {
    notFound();
  }

  const guideUrl = `${SITE_URL}/guides/${guide.slug}/`;
  const lastChangeDate = guide.updatedDate || guide.pubDate;
  const otherGuides = getAllGuides().filter((otherGuide) => otherGuide.slug !== guide.slug);

  const articleJsonLd = {
    "@context": "https://schema.org",
    "@type": "TechArticle",
    headline: guide.title,
    description: guide.description,
    datePublished: guide.pubDate,
    dateModified: lastChangeDate,
    author: guide.author === MAINTAINER_NAME ? MAINTAINER_JSON_LD : { "@type": "Organization", name: "Jinear" },
    publisher: {
      "@type": "Organization",
      name: "Jinear",
      logo: { "@type": "ImageObject", url: `${SITE_URL}/images/icon/icon-512x512.png` },
    },
    about: { "@type": "SoftwareApplication", name: "Jinear", url: SITE_URL },
    mainEntityOfPage: { "@type": "WebPage", "@id": guideUrl },
    url: guideUrl,
    keywords: guide.tags?.join(", "),
    ...(guide.videoId
      ? {
          video: {
            "@type": "VideoObject",
            name: guide.title,
            description: guide.description,
            thumbnailUrl: youTubeThumbnailUrlOf(guide.videoId),
            uploadDate: guide.pubDate,
            embedUrl: `https://www.youtube-nocookie.com/embed/${guide.videoId}`,
            contentUrl: `https://www.youtube.com/watch?v=${guide.videoId}`,
          },
        }
      : {}),
  };

  const breadcrumbJsonLd = {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: [
      { "@type": "ListItem", position: 1, name: "Guides", item: `${SITE_URL}/guides/` },
      { "@type": "ListItem", position: 2, name: guide.title, item: guideUrl },
    ],
  };

  return (
    <>
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(articleJsonLd) }} />
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(breadcrumbJsonLd) }} />
      <div className={blogStyles.page}>
        <div className={blogStyles.wrap}>
          <BareNav active="guides" />

          <Link className={blogStyles.back} href="/guides">
            ← All guides
          </Link>

          <header className={blogStyles.ahead}>
            <div className={blogStyles.postMeta}>
              <span className={blogStyles.k}>guide</span>
              <span className={blogStyles.dotS}></span>
              <time dateTime={lastChangeDate}>Updated {formatDate(lastChangeDate)}</time>
            </div>
            <h1 className={blogStyles.title}>{guide.title}</h1>
            <p className={styles.guideLede}>{guide.description}</p>
          </header>

          {guide.videoId && (
            <div className={styles.video}>
              <VideoEmbed id={guide.videoId} title={guide.title} />
            </div>
          )}

          <article className={blogStyles.body}>
            <Mdx source={guide.content} components={mdxComponents} />
          </article>

          {otherGuides.length > 0 && (
            <section className={`${blogStyles.blk} ${styles.others}`}>
              <h2>Other guides</h2>
              <ul>
                {otherGuides.map((otherGuide) => (
                  <li key={otherGuide.slug}>
                    <Link href={`/guides/${otherGuide.slug}`}>{otherGuide.title}</Link>
                  </li>
                ))}
              </ul>
            </section>
          )}

          <BareFooter />
        </div>
      </div>
    </>
  );
};

export default GuidePage;
