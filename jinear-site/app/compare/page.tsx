import { Metadata } from "next";
import Link from "next/link";
import SitePage from "@/components/sitePage/SitePage";
import site from "@/components/sitePage/SitePage.module.scss";
import { SITE_URL } from "@/utils/constants";
import { buildMetadata } from "@/utils/seo";
import { getAllComparisons } from "@/lib/comparisons";

export const metadata: Metadata = buildMetadata({
  title: "Jinear vs Trello, Asana, Notion, Jira and More",
  description:
    "Comparisons of Jinear, an open-source alternative to Trello, Asana, Notion, Jira and Basecamp: pricing, self-hosting, and when the other tool is better.",
  path: "/compare/",
  ogTitle: "Jinear compared",
});

export default function CompareIndexPage() {
  const comparisons = getAllComparisons();

  const itemListJsonLd = {
    "@context": "https://schema.org",
    "@type": "ItemList",
    name: "Jinear comparisons",
    url: `${SITE_URL}/compare/`,
    itemListElement: comparisons.map((comparison, index) => ({
      "@type": "ListItem",
      position: index + 1,
      name: comparison.title,
      url: `${SITE_URL}/compare/${comparison.slug}/`,
    })),
  };

  return (
    <>
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(itemListJsonLd) }} />
      <SitePage>
        <h1 className={site.pageTitle}>Jinear, compared.</h1>
        <p className={site.lede}>
          How Jinear stacks up against the tools people ask about. I build Jinear, so read these with that in mind.
          Every page also says where the other tool is the better choice, because for a lot of teams it is.
        </p>
        <ul className={`${site.entryList} ${site.pageBody}`}>
          {comparisons.map((comparison) => (
            <li key={comparison.slug} className={site.entry}>
              <h2 className={site.entryTitle}>
                <Link href={`/compare/${comparison.slug}`}>Jinear vs {comparison.competitor}</Link>
              </h2>
              <p className={site.entryText}>{comparison.description}</p>
            </li>
          ))}
        </ul>
      </SitePage>
    </>
  );
}
