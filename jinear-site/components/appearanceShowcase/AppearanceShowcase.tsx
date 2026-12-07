import ProductVideo from "@/components/productMedia/ProductVideo";
import { PRODUCT_SQUARE_CLIP_SIZE } from "@/lib/productMedia";
import styles from "./AppearanceShowcase.module.scss";

interface AppearanceClip {
  name: string;
  description: string;
  clipName: string;
  mediaLabel: string;
}

const APPEARANCE_CLIPS: AppearanceClip[] = [
  {
    name: "Themes.",
    description: "More than 60, light and dark. Switch any time.",
    clipName: "themes-labeled",
    mediaLabel:
      "Jinear in six themes, one after another: Jinear Classic Light, Dracula, Solarized Light, Nord, Catppuccin Latte and Tokyo Night.",
  },
  {
    name: "Mouse pointer.",
    description: "Cat paw, dog paw, rubber duck, magic wand, pixel or mitten.",
    clipName: "pointer-labeled",
    mediaLabel:
      "The mouse pointer moves over a task card and changes from the system arrow to a cat paw, a dog paw, a rubber duck, a magic wand, a pixel pointer and a mitten.",
  },
  {
    name: "Fonts.",
    description: "Pick one of nine, for reading and writing.",
    clipName: "fonts-labeled",
    mediaLabel:
      "A note in five fonts, one after another: Inter, Lexend, Atkinson Hyperlegible, JetBrains Mono and Nunito Sans.",
  },
];

const AppearanceShowcase = () => (
  <ul className={styles.clips}>
    {APPEARANCE_CLIPS.map((clip) => (
      <li key={clip.clipName} className={styles.clip}>
        <div className={styles.frame}>
          <ProductVideo
            clipName={clip.clipName}
            label={clip.mediaLabel}
            width={PRODUCT_SQUARE_CLIP_SIZE}
            height={PRODUCT_SQUARE_CLIP_SIZE}
            posterWidth={PRODUCT_SQUARE_CLIP_SIZE}
          />
        </div>
        <p className={styles.caption}>
          <span className={styles.captionName}>{clip.name}</span> {clip.description}
        </p>
      </li>
    ))}
  </ul>
);

export default AppearanceShowcase;
