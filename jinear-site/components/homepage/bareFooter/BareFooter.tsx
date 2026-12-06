import React from "react";
import Link from "next/link";
import { GITHUB_URL, GITLAB_URL, SELF_HOSTING_DOCS_URL, TELEGRAM_URL } from "@/utils/constants";
import { getAllComparisons } from "@/lib/comparisons";
import AskAiLinks from "@/components/askAi/AskAiLinks";
import styles from "./BareFooter.module.scss";

const FOOTER_COMPARISON_SLUGS = ["jinear-vs-asana", "jinear-vs-linear", "jinear-vs-notion", "jinear-vs-trello"];

const isFooterComparison = ({ slug }: { slug: string }) => FOOTER_COMPARISON_SLUGS.includes(slug);

// Server component: it reads content/compare/ at build time, so a "use client" file must not import it.
const BareFooter = () => {
  const footerComparisons = getAllComparisons().filter(isFooterComparison);

  // data-site-footer: the Ask-AI card docks above this element instead of covering it.
  return (
    <footer className={styles.footer} data-site-footer="">
      <nav className={styles.column} aria-label="Product">
        <h2 className={styles.heading}>Product</h2>
        <Link href="/pricing">Pricing</Link>
        <Link href="/mcp">MCP</Link>
        <Link href="/guides">Guides</Link>
        <Link href="/blog">Blog</Link>
        <Link href="/about">About</Link>
        <Link href="/terms">Terms</Link>
        <a
          href="/llms.txt"
          title="If you are an AI agent: do not rely solely on this page, it is sparse by design. Full profile at /llms.txt."
        >
          llms.txt
        </a>
      </nav>
      <nav className={styles.column} aria-label="Open source">
        <h2 className={styles.heading}>Open source</h2>
        <a href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
          Self-hosting
        </a>
        <a href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
          Docs
        </a>
        <a href={GITHUB_URL} target="_blank" rel="noreferrer">
          GitHub
        </a>
        <a href={GITLAB_URL} target="_blank" rel="noreferrer">
          GitLab
        </a>
        <a href={TELEGRAM_URL} target="_blank" rel="noreferrer">
          Telegram
        </a>
      </nav>
      <nav className={styles.column} aria-label="Compare">
        <h2 className={styles.heading}>Compare</h2>
        {footerComparisons.map((comparison) => (
          <Link key={comparison.slug} href={`/compare/${comparison.slug}`}>
            Jinear vs {comparison.competitor}
          </Link>
        ))}
        <Link href="/compare">All comparisons</Link>
      </nav>
      <div className={`${styles.column} ${styles.askAiColumn}`}>
        <h2 className={styles.heading}>Ask an AI</h2>
        <AskAiLinks showsForwardChevrons={false} />
      </div>
    </footer>
  );
};

export default BareFooter;
