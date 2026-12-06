import React from "react";
import Link from "next/link";
import { GITHUB_URL, GITLAB_URL, SELF_HOSTING_DOCS_URL } from "@/utils/constants";
import styles from "./BareNav.module.scss";

export type BareNavLink = "pricing" | "guides" | "blog";

interface BareNavProps {
  active?: BareNavLink;
}

const BareNav = ({ active }: BareNavProps) => {
  const classNameOf = (navLink: BareNavLink) => (active === navLink ? styles.here : undefined);
  return (
    <nav className={styles.topbar} aria-label="Main">
      <Link className={styles.wordmark} href="/">
        JINEAR<span className={styles.dot}>.</span>
      </Link>
      <div className={styles.links}>
        <Link className={classNameOf("pricing")} href="/pricing">
          Pricing
        </Link>
        <Link className={classNameOf("guides")} href="/guides">
          Guides
        </Link>
        <a href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
          Self-hosting
        </a>
        <Link className={classNameOf("blog")} href="/blog">
          Blog
        </Link>
        <a href={GITLAB_URL} target="_blank" rel="noreferrer">
          GitLab
        </a>
        <a href={GITHUB_URL} target="_blank" rel="noreferrer">
          GitHub
        </a>
      </div>
    </nav>
  );
};

export default BareNav;
