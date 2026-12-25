import Link from "next/link";
import SitePage from "@/components/sitePage/SitePage";
import { ForwardChevron } from "@/components/sitePage/Chevrons";
import site from "@/components/sitePage/SitePage.module.scss";
import FeatureCarousel, { type Feature } from "@/components/featureCarousel/FeatureCarousel";
import DetailTiles from "@/components/detailTiles/DetailTiles";
import GetStarted from "@/components/getStarted/GetStarted";
import PostCard from "@/components/blog/postCard/PostCard";
import McpChatDemo from "@/components/mcpChatDemo/McpChatDemo";
import AskAiLine from "@/components/askAi/AskAiLine";
import AppearanceShowcase from "@/components/appearanceShowcase/AppearanceShowcase";
import { APP_URL, GITHUB_URL, GITLAB_URL, MAINTAINER_EMAIL, PADDLE_CATALOG, SELF_HOSTING_DOCS_URL } from "@/utils/constants";
import { getAllPosts } from "@/lib/posts";
import styles from "./index.module.scss";

const LATEST_POST_COUNT = 3;
const LATEST_POST_EXCERPT_SENTENCE_COUNT = 2;
const PRO_PRICE = PADDLE_CATALOG.business_monthly.price;

const HOME_FEATURES: Feature[] = [
  {
    name: "Calendar",
    description: "A built-in calendar, plus Google Calendar sync.",
    media: { kind: "video", clipName: "calendar-drag" },
    mediaLabel: "A task moves two days later on the month calendar.",
  },
  {
    name: "Tasks",
    description: "Lists, labels, checklists and reminders that don't get in your way.",
    media: { kind: "video", clipName: "task-open" },
    mediaLabel:
      "A task card moves from Started to In review on the Tasks tab of the Product project. Then a task opens with its sub tasks, checklist, attachment, linked notes and comments, and a checklist item gets checked.",
  },
  {
    name: "Boards",
    description: "Unlimited boards. Drag things where they belong.",
    media: { kind: "video", clipName: "board-drag" },
    mediaLabel:
      "On the Boards tab of the Product project, a task moves to the top of the Sprint 25 board. Then the Active filter and the Status view apply to all boards at once.",
  },
  {
    name: "Notes",
    description: "Rich-text notes in shared notebooks, with tags and offline drafts.",
    media: { kind: "video", clipName: "note-edit" },
    mediaLabel:
      "A line with a task link is added to the release plan note, then the version history shows the earlier version and restores it.",
  },
  {
    name: "Files",
    description: "Attach files to tasks, create folders, upload data, and define fine-grained access controls.",
    media: { kind: "video", clipName: "files-upload" },
    mediaLabel:
      "A screenshot is uploaded to the Releases folder and shared with two selected people.",
  },
];

const HomeClient = () => {
  const latestPosts = getAllPosts().slice(0, LATEST_POST_COUNT);

  return (
    <SitePage>
      <section className={styles.hero}>
        <h1 className={site.pageTitle}>Open-source tasks, calendar, notes and files you can actually own.</h1>
        <p className={styles.heroText}>
          Jinear keeps tasks, boards, a calendar, notes and files in one place, for{" "}
          <span className={styles.heroEmphasis}>you and your AI agents</span> through <Link href="/mcp">MCP</Link>. Use
          the hosted version, or{" "}
          <a href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
            run it yourself
          </a>{" "}
          with Docker.
        </p>
        <div className={styles.heroActions}>
          <a className={site.primaryButton} href={`${APP_URL}/register`} target="_blank" rel="noreferrer">
            Start for free
          </a>
          <a className={site.tallLink} href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
            Read the docs
            <ForwardChevron />
          </a>
        </div>
        <p className={styles.heroNote}>No card. Free for up to 2 people.</p>
        <AskAiLine className={styles.heroNote} />
      </section>

      <FeatureCarousel features={HOME_FEATURES} />

      <section className={site.section}>
        <h2 className={site.sectionTitle}>Ask your AI assistant.</h2>
        <p className={`${site.sectionText} ${styles.chatText}`}>
          Connect Claude or ChatGPT over MCP. It reads your tasks and notes, and writes back with the permissions you
          give it.
        </p>
        <McpChatDemo showConnectLink={true} />
      </section>

      <section className={site.section}>
        <h2 className={site.sectionTitle}>Make it yours.</h2>
        <p className={site.sectionText}>
          Work apps don&apos;t have to feel cold. Pick a theme and a font, and make your pointer a paw, a wand or a
          rubber duck.
        </p>
        <AppearanceShowcase />
      </section>

      <DetailTiles />

      <section className={site.section}>
        <h2 className={site.sectionTitle}>
          No per-user tax. No lock-in.
          <br className={styles.wideScreenBreak} />
          No vendor reading your tasks.
        </h2>
        <p className={site.sectionText}>
          A self-hosted Jinear instance runs as a single Docker Compose stack on your own server. The source is on{" "}
          <a href={GITHUB_URL} target="_blank" rel="noreferrer">
            GitHub
          </a>{" "}
          and{" "}
          <a href={GITLAB_URL} target="_blank" rel="noreferrer">
            GitLab
          </a>{" "}
          under AGPL-3.0. Fork it, audit it, change it.
        </p>
        <div className={site.linkRow}>
          <a href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
            Self-hosting guide
            <ForwardChevron />
          </a>
          <a href={GITHUB_URL} target="_blank" rel="noreferrer">
            View source
            <ForwardChevron />
          </a>
        </div>
      </section>

      <section className={`${site.section} ${styles.pricing}`}>
        <h2 className={site.sectionTitle}>Pricing, briefly.</h2>
        <div className={styles.priceColumns}>
          <div className={styles.priceColumn}>
            <span className={styles.price}>Free</span>
            <span className={styles.priceText}>For one or two people.</span>
          </div>
          <div className={styles.priceColumn}>
            <span className={styles.price}>
              {PRO_PRICE}
              <span className={styles.pricePeriod}>/mo</span>
            </span>
            <span className={styles.priceText}>Flat, for unlimited people.</span>
          </div>
          <div className={styles.priceColumn}>
            <span className={styles.price}>Free</span>
            <span className={styles.priceText}>Self-hosted, forever.</span>
          </div>
        </div>
        <Link className={styles.sectionEndLink} href="/pricing">
          See the full pricing
          <ForwardChevron />
        </Link>
      </section>

      {latestPosts.length > 0 && (
        <section className={`${site.section} ${styles.writing}`}>
          <h2 className={site.sectionTitle}>Latest writing.</h2>
          <ul className={site.entryList}>
            {latestPosts.map((post) => (
              <PostCard
                key={post.slug}
                post={post}
                titleLevel="h3"
                excerptSentenceCount={LATEST_POST_EXCERPT_SENTENCE_COUNT}
              />
            ))}
          </ul>
          <Link className={styles.sectionEndLink} href="/blog">
            Read the blog
            <ForwardChevron />
          </Link>
        </section>
      )}

      <GetStarted />

      <section className={`${site.section} ${styles.letter}`} aria-labelledby="maker-note-title">
        <h2 id="maker-note-title" className={site.sectionTitle}>
          Hey, I&apos;m Çağdaş.
        </h2>
        <p>
          I build and maintain Jinear on my own, no team, no company behind it. I started it in late 2022 and wrote most
          of it before LLMs were a thing. I use it every day for my own work, which is why it exists and why it keeps
          getting worked on.
        </p>
        <p>
          If you run into trouble self-hosting, have a question, or want to suggest something, just email me. I read and
          reply to everything myself.
        </p>
        <a href={`mailto:${MAINTAINER_EMAIL}`}>{MAINTAINER_EMAIL}</a>
      </section>
    </SitePage>
  );
};

export default HomeClient;
