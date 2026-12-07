"use client";

import React, { useEffect, useRef } from "react";
import AskAiLinks from "./AskAiLinks";
import styles from "./AskAiCard.module.scss";

const FOOTER_SELECTOR = "[data-site-footer]";
/** Breathing space kept between the card and the footer it docks above. */
const FOOTER_GAP = 12;

const AskAiCard: React.FC = () => {
  const cardRef = useRef<HTMLElement>(null);

  // Dock above the footer instead of covering it: once the footer scrolls up
  // into the card, lift the card by exactly that overlap. This replaces
  // reserving blank space under the page, which needed a guessed height.
  useEffect(() => {
    const card = cardRef.current;
    if (!card) {
      return;
    }

    let frame = 0;

    const update = () => {
      frame = 0;
      const footer = document.querySelector(FOOTER_SELECTOR);
      if (!footer) {
        card.style.transform = "";
        return;
      }
      // offsetHeight and the resolved "bottom" ignore the transform, so the
      // measurement never feeds back into itself.
      const gutter = parseFloat(window.getComputedStyle(card).bottom) || 0;
      const restingBottom = window.innerHeight - gutter;
      const overlap = restingBottom + FOOTER_GAP - footer.getBoundingClientRect().top;
      card.style.transform = overlap > 0 ? `translateY(${-overlap}px)` : "";
    };

    const schedule = () => {
      if (!frame) {
        frame = window.requestAnimationFrame(update);
      }
    };

    update();
    window.addEventListener("scroll", schedule, { passive: true });
    window.addEventListener("resize", schedule);
    const observer = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(schedule);
    observer?.observe(card);

    return () => {
      if (frame) {
        window.cancelAnimationFrame(frame);
      }
      window.removeEventListener("scroll", schedule);
      window.removeEventListener("resize", schedule);
      observer?.disconnect();
    };
  }, []);

  return (
    <aside ref={cardRef} className={styles.card} aria-label="Ask an AI about Jinear">
      <p className={styles.title}>Ask an AI about Jinear</p>
      <p className={styles.text}>Opens your favourite assistant with a ready-made question.</p>
      <div className={styles.links}>
        <AskAiLinks showsForwardChevrons={true} />
      </div>
    </aside>
  );
};

export default AskAiCard;
