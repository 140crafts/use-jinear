import { Metadata } from "next";
import Link from "next/link";
import BareNav from "@/components/homepage/bareNav/BareNav";
import BareFooter from "@/components/homepage/bareFooter/BareFooter";
import { SITE_URL } from "@/utils/constants";
import { buildMetadata } from "@/utils/seo";
import { getAllGuides } from "@/lib/guides";
import blogStyles from "../blog/blog.module.scss";
import styles from "./guides.module.scss";

export const metadata: Metadata = buildMetadata({
  title: "Guides: How to Set Up and Use Jinear",
  description:
    "Step by step guides for Jinear: team workflows, custom fields on tasks and the settings of a self-hosted instance, each with the exact steps to follow.",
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
      <div className={blogStyles.page}>
        <div className={blogStyles.wrap}>
          <BareNav active="guides" />

          <h1 className={blogStyles.hero}>Guides.</h1>
          <p className={blogStyles.lede}>
            Step by step help for one job at a time. To connect Claude or ChatGPT, see the{" "}
            <Link className={styles.inlineLink} href="/mcp">
              MCP page
            </Link>
            .
          </p>

          <section className={blogStyles.blk}>
            <h2>All guides</h2>
            <ul className={styles.list}>
              {guides.map((guide) => (
                <li key={guide.slug} className={styles.item}>
                  <h3 className={blogStyles.postTitle}>
                    <Link href={`/guides/${guide.slug}`}>{guide.title}</Link>
                    {guide.videoId && <span className={styles.videoTag}>video</span>}
                  </h3>
                  <p className={styles.excerpt}>{guide.description}</p>
                </li>
              ))}
            </ul>
          </section>

          <BareFooter />
        </div>
      </div>
    </>
  );
};

export default GuidesPage;
