import Link from "next/link";
import { ForwardChevron } from "@/components/sitePage/Chevrons";
import site from "@/components/sitePage/SitePage.module.scss";
import { getGuide } from "@/lib/guides";
import styles from "./GetStarted.module.scss";

const PICKED_GUIDE_SLUGS = [
  "get-started-with-jinear",
  "give-each-project-its-own-workflow",
  "add-custom-fields-to-tasks",
  "manage-your-jinear-instance",
];

const pickedGuideOf = (slug: string) => {
  const guide = getGuide(slug);
  if (!guide || guide.draft) {
    throw new Error(`The home page lists the guide "${slug}", but there is no published guide with this name.`);
  }
  return guide;
};

const GetStarted = () => (
  <section className={`${site.section} ${styles.getStarted}`}>
    <div className={styles.header}>
      <h2 className={site.sectionTitle}>Get started.</h2>
      <Link href="/guides">
        All guides
        <ForwardChevron />
      </Link>
    </div>
    <ul className={styles.cards}>
      {PICKED_GUIDE_SLUGS.map(pickedGuideOf).map((guide) => (
        <li key={guide.slug} className={styles.cardItem}>
          <Link className={styles.card} href={`/guides/${guide.slug}`}>
            <span className={styles.cardTitle}>{guide.title}</span>
            <span className={styles.cardAction}>
              {guide.videoName ? "Watch" : "Read"}
              <ForwardChevron />
            </span>
          </Link>
        </li>
      ))}
    </ul>
  </section>
);

export default GetStarted;
