"use client";

import { useEffect, useRef } from "react";
import {
  PRODUCT_MEDIA_DISPLAY_HEIGHT,
  PRODUCT_MEDIA_DISPLAY_WIDTH,
  productVideoPosterUrlOf,
  productVideoUrlOf,
} from "@/lib/productMedia";
import styles from "./ProductMedia.module.scss";

const VISIBLE_SHARE_TO_PLAY = 0.6;
const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

interface ProductVideoProps {
  clipName: string;
  label: string;
  width?: number;
  height?: number;
  posterWidth?: number;
}

const ignorePlaybackRefusal = () => undefined;

const ProductVideo = ({
  clipName,
  label,
  width = PRODUCT_MEDIA_DISPLAY_WIDTH,
  height = PRODUCT_MEDIA_DISPLAY_HEIGHT,
  posterWidth,
}: ProductVideoProps) => {
  const videoRef = useRef<HTMLVideoElement>(null);

  useEffect(() => {
    const video = videoRef.current;
    if (!video) {
      return;
    }
    const reducedMotionPreference = window.matchMedia(REDUCED_MOTION_QUERY);
    // React does not render the muted attribute, and browsers only autoplay a muted video.
    video.muted = true;
    const playWhileMostlyVisible = ([videoVisibility]: IntersectionObserverEntry[]) => {
      const videoIsMostlyVisible =
        videoVisibility.isIntersecting && videoVisibility.intersectionRatio >= VISIBLE_SHARE_TO_PLAY;
      if (videoIsMostlyVisible && !reducedMotionPreference.matches) {
        video.play().catch(ignorePlaybackRefusal);
        return;
      }
      video.pause();
    };
    const videoVisibilityObserver = new IntersectionObserver(playWhileMostlyVisible, {
      threshold: [0, VISIBLE_SHARE_TO_PLAY],
    });
    videoVisibilityObserver.observe(video);
    return () => videoVisibilityObserver.disconnect();
  }, []);

  return (
    <video
      ref={videoRef}
      className={styles.media}
      aria-label={label}
      poster={productVideoPosterUrlOf(clipName, posterWidth)}
      width={width}
      height={height}
      preload="metadata"
      muted
      loop
      playsInline
    >
      <source src={productVideoUrlOf(clipName, "mp4")} type="video/mp4" />
      <source src={productVideoUrlOf(clipName, "webm")} type="video/webm" />
    </video>
  );
};

export default ProductVideo;
