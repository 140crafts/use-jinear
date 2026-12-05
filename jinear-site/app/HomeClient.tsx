import React from "react";
import Link from "next/link";
import BareNav from "@/components/homepage/bareNav/BareNav";
import BareFooter from "@/components/homepage/bareFooter/BareFooter";
import { APP_URL, GITHUB_URL, GITLAB_URL, MAINTAINER_AVATAR, SELF_HOSTING_DOCS_URL } from "@/utils/constants";
import PostCard from "@/components/blog/postCard/PostCard";
import { getAllPosts } from "@/lib/posts";
import McpChatDemo from "@/components/mcpChatDemo/McpChatDemo";
import ProductImage from "@/components/productMedia/ProductImage";
import ProductVideo from "@/components/productMedia/ProductVideo";
import styles from "./index.module.scss";

const LATEST_POST_COUNT = 3;
const PAIRED_LOOK_SIZES = "(min-width: 1088px) 508px, (min-width: 861px) calc(50vw - 36px), calc(100vw - 48px)";

const Look = ({
  appPath,
  title,
  caption,
  children,
}: {
  appPath: string;
  title: string;
  caption: string;
  children: React.ReactNode;
}) => (
  <figure className={styles.look}>
    <div className={styles.appwin}>
      <div className={styles.appwinBar}>
        <i></i>
        <i></i>
        <i></i>
        <span className={styles.url}>app.jinear.co / brightwave / {appPath}</span>
      </div>
      {children}
    </div>
    <figcaption>
      <strong className={styles.lookTitle}>{title}</strong>
      {caption}
    </figcaption>
  </figure>
);

export default function HomeClient() {
  const latestPosts = getAllPosts().slice(0, LATEST_POST_COUNT);

  return (
    <div className={styles.page}>
      <div className={styles.wrap}>
        <BareNav />

        <h1 className={styles.hero}>
          Open-source tasks, calendar, notes and files you can actually own.
        </h1>
        <p className={styles.lede}>
          Jinear keeps tasks, boards, a calendar, notes and files in one place, for{" "}
          <strong>you and your AI agents</strong> through{" "}
          <Link className={styles.linkU} href="/mcp">
            MCP
          </Link>
          . Use the hosted version, or{" "}
          <a className={styles.linkU} href={SELF_HOSTING_DOCS_URL} target="_blank" rel="noreferrer">
            run it yourself
          </a>{" "}
          with Docker.
        </p>

        <div className={styles.actions}>
          <a className={`${styles.btn} ${styles.btnAccent}`} href={`${APP_URL}/register`} target="_blank" rel="noreferrer">
            Start for free
          </a>
          <a
            className={`${styles.btn} ${styles.btnGhost}`}
            href={SELF_HOSTING_DOCS_URL}
            target="_blank"
            rel="noreferrer"
          >
            Read the docs
          </a>
          <span className={styles.hint}>No card. Free for up to 3 people.</span>
        </div>

        <section className={styles.blk}>
          <h2>What it does</h2>
          <ul className={styles.does}>
            <li>
              <span className={styles.k}>tasks</span>
              <span>Lists, labels, checklists and reminders that don&apos;t get in your way.</span>
            </li>
            <li>
              <span className={styles.k}>boards</span>
              <span>Unlimited boards. Drag things where they belong.</span>
            </li>
            <li>
              <span className={styles.k}>calendar</span>
              <span>A built-in calendar, plus Google Calendar sync.</span>
            </li>
            <li>
              <span className={styles.k}>notes</span>
              <span>Rich-text notes in shared notebooks, with tags and offline drafts.</span>
            </li>
            <li>
              <span className={styles.k}>files</span>
              <span>Attach files to tasks, create folders, upload data, and define fine-grained access controls.</span>
            </li>
            <li>
              <span className={styles.k}>ai agents</span>
              <span>
                Connect Claude or ChatGPT over MCP. They find and update tasks, write notes, set reminders and
                search your files, only with the permissions you give.{" "}
                <Link className={styles.linkU} href="/mcp">
                  See what they can do
                </Link>
                .
              </span>
            </li>
          </ul>
        </section>

        <section className={styles.blk}>
          <h2>A quick look</h2>
          <p className={styles.looksLede}>
            Every screen below comes from a demo workspace of Brightwave, a made up company.
          </p>
          <div className={styles.looks}>
            <Look appPath="calendar" title="Your month at a glance" caption="Tasks with dates sit on the calendar. Drag one to a new day.">
              <ProductVideo clipName="calendar-drag" label="A task moves two days later on the month calendar." />
            </Look>
            <Look appPath="tasks / product" title="Tasks and boards" caption="Drag a task to its next status. Each team has its own workflow.">
              <ProductVideo clipName="board-drag" label="A task card moves from Started to In review on the board of the Product team." />
            </Look>
            <Look appPath="notebook / product" title="Notes, next to the work" caption="Write in shared notebooks and link a task right in the text.">
              <ProductVideo clipName="note-task-link" label="A task link is added to a line of a note from the task search." />
            </Look>
            <div className={styles.lookPair}>
              <Look appPath="task / prd-4" title="Every detail of a task" caption="Custom fields, subtasks and reminders on one page.">
                <ProductImage
                  imageName="task"
                  alt="A task page with its description, custom fields and subtasks."
                  sizes={PAIRED_LOOK_SIZES}
                />
              </Look>
              <Look appPath="files" title="Your files, your storage" caption="Folders with access control, kept on your own storage.">
                <ProductImage
                  imageName="files"
                  alt="The files page with shared folders and uploaded documents."
                  sizes={PAIRED_LOOK_SIZES}
                />
              </Look>
            </div>
          </div>
          <div className={styles.note}>
            A self hosted Jinear instance runs as a single Docker Compose stack on your own server.{" "}
            <b>No per-user tax, no lock-in, no vendor reading your tasks.</b> The source is on{" "}
            <a className={styles.linkU} href={GITHUB_URL} target="_blank" rel="noreferrer">
              GitHub
            </a>{" "}
            and{" "}
            <a className={styles.linkU} href={GITLAB_URL} target="_blank" rel="noreferrer">
              GitLab
            </a>{" "}
            (AGPL-3.0) Fork it, audit it, change it.
          </div>
        </section>

        <section className={styles.blk}>
          <h2>Ask your AI assistant</h2>
          <p className={styles.looksLede}>
            Connect Claude or ChatGPT over MCP. It reads your tasks and notes, and writes back with the permissions
            that you give it.
          </p>
          <McpChatDemo showConnectLink={true} />
        </section>

        <section className={styles.blk}>
          <h2>Pricing, briefly</h2>
          <div className={styles.priceline}>
            <span>
              <strong>Free</strong> for individuals &amp; up to 3 people
            </span>
            <span className={styles.priceSep}>/</span>
            <span>
              <strong>$24.90/mo flat</strong> for unlimited people
            </span>
            <span className={styles.priceSep}>/</span>
            <span>
              <strong>Free</strong> self-hosted, forever
            </span>
          </div>
          <p className={styles.priceMore}>
            <Link className={styles.linkU} href="/pricing">
              See the full pricing →
            </Link>
          </p>
        </section>

        {latestPosts.length > 0 && (
          <section className={styles.blk}>
            <h2>Latest writing</h2>
            <ul className={styles.posts}>
              {latestPosts.map((post) => (
                <PostCard key={post.slug} post={post} />
              ))}
            </ul>
            <p className={styles.priceMore}>
              <Link className={styles.linkU} href="/blog">
                Read the blog →
              </Link>
            </p>
          </section>
        )}

        <section className={styles.letter} aria-label="A note from the maker">
          <p className={styles.letterHi}>Hey, I&apos;m Çağdaş.</p>
          <p className={styles.letterP}>
            I build and maintain Jinear on my own, no team, no company behind it. I use
            it every day for my own work, which is why it exists and why it keeps getting worked on.
          </p>
          <p className={styles.letterP}>
            If you run into trouble self-hosting, have a question, or want to suggest something, just email me. I read
            and reply to everything myself. I don&apos;t use your email for marketing or auto reply using AI. I&apos;d love to hear from you.
          </p>
          <p className={styles.letterP}>
            And if you&apos;ve already got Jinear running somewhere, say hello. A self-hosted instance tells me nothing
            about you: at most a random id, a version number, and which features are on if you said yes to that during
            setup. Nothing on my end says who you are, so hearing that someone found it useful makes my day.
          </p>
          <div className={styles.letterEmailLine}>
            <img className={styles.letterAvatar} src={MAINTAINER_AVATAR} alt="Çağdaş, maker of Jinear" />
            <a className={styles.letterEmail} href="mailto:cagdas@jinear.co">
              cagdas@jinear.co
            </a>
          </div>
        </section>

        <BareFooter />
      </div>
    </div>
  );
}
