import Link from "next/link";
import type { Metadata } from "next";
import SitePage from "@/components/sitePage/SitePage";
import { ForwardChevron } from "@/components/sitePage/Chevrons";
import site from "@/components/sitePage/SitePage.module.scss";
import styles from "./not-found.module.scss";

export const metadata: Metadata = {
  title: "Page not found",
  description:
    "This page does not exist. Head back to the Jinear homepage, the pricing page, or the blog to find what you were looking for.",
  robots: { index: false, follow: true },
};

const NotFound = () => (
  <SitePage>
    <p className={styles.code}>404 Not found</p>
    <h1 className={site.pageTitle}>We couldn&apos;t find that page.</h1>
    <p className={site.lede}>The link may be broken, or the page may have moved. Let&apos;s get you back on track.</p>
    <div className={styles.actions}>
      <Link className={site.primaryButton} href="/">
        Back to home
      </Link>
      <Link className={site.tallLink} href="/blog">
        Read the blog
        <ForwardChevron />
      </Link>
    </div>
  </SitePage>
);

export default NotFound;
