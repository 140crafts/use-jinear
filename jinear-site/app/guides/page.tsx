import { Metadata } from "next";
import Link from "next/link";
import SitePage from "@/components/sitePage/SitePage";
import site from "@/components/sitePage/SitePage.module.scss";
import { SITE_URL } from "@/utils/constants";
import { buildMetadata } from "@/utils/seo";
import { getAllGuides } from "@/lib/guides";

export const metadata: Metadata = buildMetadata({
  title: "Guides: How to Set Up and Use Jinear",
  description:
    "Step by step guides for Jinear: project workflows, custom fields on tasks and the settings of a self-hosted instance, each with the exact steps to follow.",
  path: "/guides/",
  ogTitle: "Jinear guides",
});

const GuidesPage = () => {
  const guides = getAllGuides();

  const itemListJsonLd = {
    "@context": "https://schema.org",
    "@type": "ItemList",
    name: "Jinear guides",
    url: `${SITE_URL}/guides/`,
    itemListElement: guides.map((guide, guideIndex) => ({
      "@type": "ListItem",
      position: guideIndex + 1,
      name: guide.title,
      url: `${SITE_URL}/guides/${guide.slug}/`,
    })),
  };

  return (
    <>
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(itemListJsonLd) }} />
      <SitePage activeNavLink="guides">
        <h1 className={site.pageTitle}>Guides.</h1>
        <p className={site.lede}>
          Step by step help for one job at a time. To connect Claude or ChatGPT, see the <Link href="/mcp">MCP page</Link>
          .
        </p>
        <ul className={`${site.entryList} ${site.pageBody}`}>
          {guides.map((guide) => (
            <li key={guide.slug} className={site.entry}>
              {guide.videoName && <p className={site.meta}>Guide with video</p>}
              <h2 className={site.entryTitle}>
                <Link href={`/guides/${guide.slug}`}>{guide.title}</Link>
              </h2>
              <p className={site.entryText}>{guide.description}</p>
            </li>
          ))}
        </ul>
      </SitePage>
    </>
  );
};

export default GuidesPage;
