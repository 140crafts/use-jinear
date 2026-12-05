"use client";

import { useEffect, useRef, useState } from "react";
import { LuPause, LuPlay } from "react-icons/lu";
import {
  PRODUCT_MEDIA_DISPLAY_HEIGHT,
  PRODUCT_MEDIA_DISPLAY_WIDTH,
  productVideoPosterUrlOf,
  productVideoUrlOf,
} from "@/lib/productMedia";
import styles from "./ProductMedia.module.scss";

const VISIBLE_SHARE_TO_PLAY = 0.4;
const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

type ViewerPlaybackChoice = "automatic" | "paused" | "playing";

interface ProductVideoProps {
  clipName: string;
  label: string;
}

const ProductVideo = ({ clipName, label }: ProductVideoProps) => {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [viewerPlaybackChoice, setViewerPlaybackChoice] = useState<ViewerPlaybackChoice>("automatic");
  const [videoIsPlaying, setVideoIsPlaying] = useState(false);

  useEffect(() => {
    const video = videoRef.current;
    if (!video) {
      return;
    }
    const viewerPrefersReducedMotion = window.matchMedia(REDUCED_MOTION_QUERY).matches;
    const playsWhileVisible =
      viewerPlaybackChoice === "playing" || (viewerPlaybackChoice === "automatic" && !viewerPrefersReducedMotion);
    if (!playsWhileVisible) {
      video.pause();
      return;
    }
    // React does not render the muted attribute; browsers only autoplay a muted video.
    video.muted = true;
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          video.play().catch(() => setVideoIsPlaying(false));
        } else {
          video.pause();
        }
      },
      { threshold: VISIBLE_SHARE_TO_PLAY },
    );
    observer.observe(video);
    return () => observer.disconnect();
  }, [viewerPlaybackChoice]);

  const togglePlayback = () => setViewerPlaybackChoice(videoIsPlaying ? "paused" : "playing");

  return (
    <div className={styles.videoFrame}>
      <video
        ref={videoRef}
        className={styles.media}
        aria-label={label}
        poster={productVideoPosterUrlOf(clipName)}
        width={PRODUCT_MEDIA_DISPLAY_WIDTH}
        height={PRODUCT_MEDIA_DISPLAY_HEIGHT}
        preload="none"
        muted
        loop
        playsInline
        onPlay={() => setVideoIsPlaying(true)}
        onPause={() => setVideoIsPlaying(false)}
      >
        <source src={productVideoUrlOf(clipName, "mp4")} type="video/mp4" />
        <source src={productVideoUrlOf(clipName, "webm")} type="video/webm" />
      </video>
      <button
        type="button"
        className={styles.playbackToggle}
        onClick={togglePlayback}
        aria-label={videoIsPlaying ? "Pause the video" : "Play the video"}
      >
        {videoIsPlaying ? <LuPause /> : <LuPlay />}
      </button>
    </div>
  );
};

export default ProductVideo;
