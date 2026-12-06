"use client";

import { type KeyboardEvent, useId, useRef, useState } from "react";
import ProductImage from "@/components/productMedia/ProductImage";
import ProductVideo from "@/components/productMedia/ProductVideo";
import site from "@/components/sitePage/SitePage.module.scss";
import styles from "./FeatureCarousel.module.scss";

export type FeatureMedia = { kind: "video"; clipName: string } | { kind: "image"; imageName: string };

export interface Feature {
  name: string;
  description: string;
  media: FeatureMedia;
  mediaLabel: string;
}

const SLIDE_IMAGE_SIZES = "(min-width: 760px) 634px, 88vw";
const SCROLL_POSITION_TOLERANCE_PIXELS = 2;
const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";
const FEATURE_STEP_OF_KEY: Record<string, number> = { ArrowLeft: -1, ArrowRight: 1 };

const FeatureMediaView = ({ feature }: { feature: Feature }) => {
  if (feature.media.kind === "video") {
    return <ProductVideo clipName={feature.media.clipName} label={feature.mediaLabel} />;
  }
  return <ProductImage imageName={feature.media.imageName} alt={feature.mediaLabel} sizes={SLIDE_IMAGE_SIZES} />;
};

const ArrowIcon = ({ pathData }: { pathData: string }) => (
  <svg aria-hidden="true" width="16" height="16" viewBox="0 0 16 16" fill="none">
    <path d={pathData} />
  </svg>
);

const FeatureCarousel = ({ features }: { features: Feature[] }) => {
  const idPrefix = useId();
  const trackRef = useRef<HTMLDivElement>(null);
  const slideRefs = useRef<(HTMLElement | null)[]>([]);
  const tabRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const scrollTargetIndexRef = useRef<number | null>(null);
  const [activeFeatureIndex, setActiveFeatureIndex] = useState(0);
  const lastFeatureIndex = features.length - 1;

  const tabIdOf = (featureIndex: number) => `${idPrefix}-tab-${featureIndex}`;
  const slideIdOf = (featureIndex: number) => `${idPrefix}-slide-${featureIndex}`;
  const clampedFeatureIndexOf = (featureIndex: number) => Math.max(0, Math.min(lastFeatureIndex, featureIndex));

  const scrollLeftOf = (track: HTMLDivElement, featureIndex: number) => {
    const slideOffsetLeft = slideRefs.current[featureIndex]?.offsetLeft ?? 0;
    const maximumScrollLeft = track.scrollWidth - track.clientWidth;
    return Math.min(slideOffsetLeft, maximumScrollLeft);
  };

  const isAtScrollLeft = (track: HTMLDivElement, scrollLeft: number) =>
    Math.abs(track.scrollLeft - scrollLeft) <= SCROLL_POSITION_TOLERANCE_PIXELS;

  const showFeature = (featureIndex: number) => {
    const clampedFeatureIndex = clampedFeatureIndexOf(featureIndex);
    setActiveFeatureIndex(clampedFeatureIndex);
    const track = trackRef.current;
    if (!track) {
      return;
    }
    const targetScrollLeft = scrollLeftOf(track, clampedFeatureIndex);
    if (isAtScrollLeft(track, targetScrollLeft)) {
      scrollTargetIndexRef.current = null;
      return;
    }
    scrollTargetIndexRef.current = clampedFeatureIndex;
    const viewerPrefersReducedMotion = window.matchMedia(REDUCED_MOTION_QUERY).matches;
    track.scrollTo({ left: targetScrollLeft, behavior: viewerPrefersReducedMotion ? "auto" : "smooth" });
  };

  const nearestFeatureIndexOf = (track: HTMLDivElement) => {
    const maximumScrollLeft = track.scrollWidth - track.clientWidth;
    if (track.scrollLeft >= maximumScrollLeft - SCROLL_POSITION_TOLERANCE_PIXELS) {
      return lastFeatureIndex;
    }
    const slideDistances = features.map((feature, featureIndex) =>
      Math.abs(scrollLeftOf(track, featureIndex) - track.scrollLeft),
    );
    const nearestDistance = Math.min(...slideDistances);
    return slideDistances.indexOf(nearestDistance);
  };

  const followScrollPosition = () => {
    const track = trackRef.current;
    if (!track) {
      return;
    }
    const scrollTargetIndex = scrollTargetIndexRef.current;
    if (scrollTargetIndex !== null) {
      if (!isAtScrollLeft(track, scrollLeftOf(track, scrollTargetIndex))) {
        return;
      }
      scrollTargetIndexRef.current = null;
    }
    setActiveFeatureIndex(nearestFeatureIndexOf(track));
  };

  const stopFollowingScrollTarget = () => {
    scrollTargetIndexRef.current = null;
  };

  const moveSlidesWithArrowKeys = (keyboardEvent: KeyboardEvent<HTMLDivElement>) => {
    const featureStep = FEATURE_STEP_OF_KEY[keyboardEvent.key];
    if (featureStep === undefined) {
      return;
    }
    keyboardEvent.preventDefault();
    showFeature(activeFeatureIndex + featureStep);
  };

  const tabIndexOfKey = (key: string) => {
    if (key === "Home") {
      return 0;
    }
    if (key === "End") {
      return lastFeatureIndex;
    }
    const featureStep = FEATURE_STEP_OF_KEY[key];
    return featureStep === undefined ? undefined : clampedFeatureIndexOf(activeFeatureIndex + featureStep);
  };

  const moveBetweenTabs = (keyboardEvent: KeyboardEvent<HTMLDivElement>) => {
    const nextTabIndex = tabIndexOfKey(keyboardEvent.key);
    if (nextTabIndex === undefined) {
      return;
    }
    keyboardEvent.preventDefault();
    showFeature(nextTabIndex);
    tabRefs.current[nextTabIndex]?.focus();
  };

  return (
    <section
      className={`${site.section} ${styles.carousel}`}
      aria-roledescription="carousel"
      aria-labelledby={`${idPrefix}-title`}
    >
      <div className={styles.header}>
        <h2 id={`${idPrefix}-title`} className={site.sectionTitle}>
          What it does.
        </h2>
        <div className={styles.arrows}>
          <button
            type="button"
            className={styles.arrowButton}
            aria-label="Previous clip"
            disabled={activeFeatureIndex === 0}
            onClick={() => showFeature(activeFeatureIndex - 1)}
          >
            <ArrowIcon pathData="M10 3L5 8l5 5" />
          </button>
          <button
            type="button"
            className={styles.arrowButton}
            aria-label="Next clip"
            disabled={activeFeatureIndex === lastFeatureIndex}
            onClick={() => showFeature(activeFeatureIndex + 1)}
          >
            <ArrowIcon pathData="M6 3l5 5-5 5" />
          </button>
        </div>
      </div>

      <div className={styles.tabs} role="tablist" aria-label="Features" onKeyDown={moveBetweenTabs}>
        {features.map((feature, featureIndex) => {
          const tabIsActive = featureIndex === activeFeatureIndex;
          return (
            <button
              key={feature.name}
              ref={(tab) => {
                tabRefs.current[featureIndex] = tab;
              }}
              type="button"
              role="tab"
              id={tabIdOf(featureIndex)}
              aria-selected={tabIsActive}
              aria-controls={slideIdOf(featureIndex)}
              tabIndex={tabIsActive ? 0 : -1}
              className={tabIsActive ? `${styles.tab} ${styles.activeTab}` : styles.tab}
              onClick={() => showFeature(featureIndex)}
            >
              {feature.name}
            </button>
          );
        })}
      </div>

      <div
        ref={trackRef}
        className={styles.track}
        tabIndex={0}
        aria-label="Feature clips"
        onScroll={followScrollPosition}
        onKeyDown={moveSlidesWithArrowKeys}
        onPointerDown={stopFollowingScrollTarget}
        onTouchStart={stopFollowingScrollTarget}
        onWheel={stopFollowingScrollTarget}
      >
        {features.map((feature, featureIndex) => (
          <figure
            key={feature.name}
            ref={(slide) => {
              slideRefs.current[featureIndex] = slide;
            }}
            id={slideIdOf(featureIndex)}
            role="tabpanel"
            aria-labelledby={tabIdOf(featureIndex)}
            className={styles.slide}
          >
            <div className={styles.frame}>
              <FeatureMediaView feature={feature} />
            </div>
            <figcaption className={styles.caption}>
              <span className={styles.captionName}>{feature.name}.</span> {feature.description}
            </figcaption>
          </figure>
        ))}
      </div>
    </section>
  );
};

export default FeatureCarousel;
