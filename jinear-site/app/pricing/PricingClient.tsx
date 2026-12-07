import Link from "next/link";
import SitePage from "@/components/sitePage/SitePage";
import { ForwardChevron } from "@/components/sitePage/Chevrons";
import site from "@/components/sitePage/SitePage.module.scss";
import AskAiLine from "@/components/askAi/AskAiLine";
import { APP_URL, GITHUB_URL, GITLAB_URL, MAINTAINER_EMAIL, PADDLE_CATALOG } from "@/utils/constants";
import { PRICING_FAQ } from "./faq";
import styles from "./index.module.scss";

const PRO_PRICE = PADDLE_CATALOG.business_monthly.price;

const PricingClient = () => (
  <SitePage activeNavLink="pricing">
    <h1 className={site.pageTitle}>Simple, flat pricing.</h1>
    <p className={site.lede}>
      Free to start, free to self-host, and one flat fee when you grow. No counting seats, no surprise invoices.
    </p>

    <section className={`${site.section} ${styles.plansSection}`}>
      <h2 className={site.sectionTitle}>Three plans.</h2>
      <div className={styles.plans}>
        <div className={styles.plan}>
          <h3 className={styles.planName}>Starter</h3>
          <span className={styles.price}>Free</span>
          <p className={styles.planText}>For yourself and one other person getting started.</p>
          <ul className={styles.features}>
            <li>Unlimited tasks, labels and checklists</li>
            <li>Unlimited boards</li>
            <li>Built-in calendar, reminders and Google Calendar sync</li>
            <li>Workspaces for up to 2 people</li>
          </ul>
          <div className={styles.planActions}>
            <a className={site.tallLink} href={`${APP_URL}/register`} target="_blank" rel="noreferrer">
              Create an account
              <ForwardChevron />
            </a>
          </div>
        </div>

        <div className={styles.plan}>
          <h3 className={styles.planName}>Team</h3>
          <span className={styles.price}>
            {PRO_PRICE}
            <span className={styles.pricePeriod}>/mo, flat</span>
          </span>
          <p className={styles.planText}>For growing teams that need more room and control.</p>
          <ul className={styles.features}>
            <li>Everything in Starter, plus</li>
            <li>Unlimited people in your workspace</li>
            <li>File attachments with generous storage</li>
            <li>Calendar sharing across your team</li>
          </ul>
          <div className={styles.planActions}>
            <a className={site.primaryButton} href={`${APP_URL}/register`} target="_blank" rel="noreferrer">
              Upgrade your plan
            </a>
          </div>
        </div>

        <div className={styles.plan}>
          <h3 className={styles.planName}>Self-Hosted</h3>
          <span className={styles.price}>Free</span>
          <p className={styles.planText}>For people who want everything on their own server.</p>
          <ul className={styles.features}>
            <li>Host your own Jinear instance</li>
            <li>One Docker Compose file to deploy</li>
            <li>Your storage, your backups</li>
            <li>Open source, AGPL-3.0, free forever</li>
          </ul>
          <div className={`${styles.planActions} ${site.linkRow}`}>
            <a className={site.tallLink} href={GITHUB_URL} target="_blank" rel="noreferrer">
              GitHub
              <ForwardChevron />
            </a>
            <a className={site.tallLink} href={GITLAB_URL} target="_blank" rel="noreferrer">
              GitLab
              <ForwardChevron />
            </a>
          </div>
        </div>
      </div>
    </section>

    <section className={site.section}>
      <h2 className={site.sectionTitle}>Why one flat price.</h2>
      <p className={site.sectionText}>
        The usual stack charges for every person, every month, across every tool. Jinear is one flat fee: add the whole
        team for the same price.
      </p>
      <dl className={styles.math}>
        <div className={styles.mathRow}>
          <dt>Their stack, team of 10</dt>
          <dd>~$330/mo</dd>
        </div>
        <div className={`${styles.mathRow} ${styles.mathRowJinear}`}>
          <dt>Jinear, the same team</dt>
          <dd>{PRO_PRICE}/mo</dd>
        </div>
      </dl>
      <p className={styles.mathNote}>Flat, whether you&apos;re 4 people or 40.</p>
    </section>

    <section className={`${site.section} ${styles.faqSection}`}>
      <h2 className={site.sectionTitle}>A few honest answers.</h2>
      <ul className={site.entryList}>
        {PRICING_FAQ.map(({ question, answer, link }) => (
          <li key={question} className={site.entry}>
            <h3 className={site.entryTitle}>{question}</h3>
            <p className={site.entryText}>
              {answer}
              {link ? (
                <>
                  {" "}
                  <Link href={link.href}>
                    {link.label}
                    <ForwardChevron />
                  </Link>
                </>
              ) : null}
            </p>
          </li>
        ))}
      </ul>
    </section>

    <section className={site.section}>
      <h2 className={site.sectionTitle}>Still deciding?</h2>
      <p className={site.sectionText}>
        Try the free plan, no card needed. Or email me a question at{" "}
        <a href={`mailto:${MAINTAINER_EMAIL}`}>{MAINTAINER_EMAIL}</a>.
      </p>
      <AskAiLine />
    </section>
  </SitePage>
);

export default PricingClient;
