import type { ReactNode } from "react";
import { LuBell } from "react-icons/lu";
import site from "@/components/sitePage/SitePage.module.scss";
import { PRODUCT_PHONE_IMAGE_WIDTHS, productImageSourceSetOf, productPhoneImageFallbackUrlOf } from "@/lib/productMedia";
import ShortcutModifierKey from "./ShortcutModifierKey";
import styles from "./DetailTiles.module.scss";

const PHONE_IMAGE_NAME = "calendar-phone";
const PHONE_IMAGE_SIZES = "242px";

const CUSTOM_FIELDS = [
  { name: "Priority", value: "High", dotColor: "#f56e0f" },
  { name: "Estimate", value: "5" },
  { name: "Platform", value: "iOS", dotColor: "#2863d9" },
  { name: "Reviewer", value: "Aisha" },
];

const SHORTCUTS = [
  { key: "N", action: "New task" },
  { key: "K", action: "Search" },
  { key: "J", action: "Jump to any button" },
];

interface TileProps {
  title: string;
  text: string;
  className?: string;
  children: ReactNode;
}

const Tile = ({ title, text, className = "", children }: TileProps) => (
  <li className={`${styles.tile} ${className}`}>
    <h3 className={styles.tileTitle}>{title}</h3>
    <p className={styles.tileText}>{text}</p>
    <div className={styles.picture} aria-hidden="true">
      {children}
    </div>
  </li>
);

const DetailTiles = () => (
  <section className={`${site.section} ${styles.details}`}>
    <h2 className={site.sectionTitle}>The parts you use every day.</h2>
    <ul className={styles.tiles}>
      <Tile
        title="Say it to the right person."
        text="Type @ and a name in a task, a comment or a note. They get a notification."
      >
        <div className={styles.conversation}>
          <div className={styles.comment}>
            <span className={`${styles.avatar} ${styles.carlosAvatar}`}>C</span>
            <div>
              <span className={styles.commentAuthor}>Carlos</span>
              <span className={styles.commentText}>
                The three new screens are ready. <span className={styles.mention}>@julia</span> can you check the copy
                before Friday?
              </span>
            </div>
          </div>
          <div className={styles.notification}>
            <span className={styles.notificationIcon}>
              <LuBell size={18} />
            </span>
            <div>
              <span className={styles.commentAuthor}>Carlos mentioned you</span>
              <span className={styles.notificationText}>PRD-9 Onboarding redesign</span>
            </div>
          </div>
        </div>
      </Tile>
      <Tile
        className={styles.phoneTile}
        title="Your day, in your pocket."
        text="Install it from the browser. On a phone, the calendar opens as an agenda."
      >
        <div className={styles.phone}>
          <picture>
            <source
              type="image/avif"
              srcSet={productImageSourceSetOf(PHONE_IMAGE_NAME, "avif", PRODUCT_PHONE_IMAGE_WIDTHS)}
              sizes={PHONE_IMAGE_SIZES}
            />
            <source
              type="image/webp"
              srcSet={productImageSourceSetOf(PHONE_IMAGE_NAME, "webp", PRODUCT_PHONE_IMAGE_WIDTHS)}
              sizes={PHONE_IMAGE_SIZES}
            />
            <img
              src={productPhoneImageFallbackUrlOf(PHONE_IMAGE_NAME)}
              alt=""
              width={390}
              height={780}
              loading="lazy"
              decoding="async"
            />
          </picture>
        </div>
      </Tile>
      <Tile title="Track what matters to you." text="Add your own fields to tasks.">
        <div className={styles.fields}>
          {CUSTOM_FIELDS.map((field) => (
            <span key={field.name} className={styles.field}>
              <span className={styles.fieldName}>{field.name}</span>
              <span className={styles.fieldValue}>
                {field.dotColor && <span className={styles.dot} style={{ background: field.dotColor }} />}
                {field.value}
              </span>
            </span>
          ))}
        </div>
      </Tile>
      <Tile
        className={styles.wideTile}
        title="Keep your hands on the keys."
        text="Hold Option or Alt, and the shortcuts appear."
      >
        <div className={styles.shortcuts}>
          {SHORTCUTS.map((shortcut) => (
            <span key={shortcut.key} className={styles.shortcut}>
              <ShortcutModifierKey className={styles.key} />
              <kbd className={styles.key}>{shortcut.key}</kbd>
              {shortcut.action}
            </span>
          ))}
        </div>
      </Tile>
    </ul>
  </section>
);

export default DetailTiles;
