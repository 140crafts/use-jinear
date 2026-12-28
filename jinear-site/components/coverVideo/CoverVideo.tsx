"use client";

import { useEffect, useRef } from "react";

const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

interface CoverVideoProps {
  videoUrl: string;
  posterUrl?: string;
  className?: string;
}

const ignorePlaybackRefusal = () => undefined;

const CoverVideo = ({ videoUrl, posterUrl, className }: CoverVideoProps) => {
  const videoRef = useRef<HTMLVideoElement>(null);

  useEffect(() => {
    const video = videoRef.current;
    if (!video || window.matchMedia(REDUCED_MOTION_QUERY).matches) {
      return;
    }
    // React does not render the muted attribute, and browsers only autoplay a muted video.
    video.muted = true;
    video.play().catch(ignorePlaybackRefusal);
  }, []);

  return (
    <video
      ref={videoRef}
      className={className}
      src={videoUrl}
      poster={posterUrl}
      aria-hidden="true"
      preload="none"
      loop
      muted
      playsInline
    />
  );
};

export default CoverVideo;
