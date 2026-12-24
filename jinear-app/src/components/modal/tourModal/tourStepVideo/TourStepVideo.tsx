import type {TourLanguage, TourStepMedia} from "@/model/app/tour/tourManifest";
import {tourFileUrlOf} from "@/util/tourManifest";
import React from "react";
import styles from "./TourStepVideo.module.css";

interface TourStepVideoProps {
    title: string;
    media: TourStepMedia;
    language: TourLanguage;
}

const prefersReducedMotion = () => window.matchMedia("(prefers-reduced-motion: reduce)").matches;

const TourStepVideo: React.FC<TourStepVideoProps> = ({title, media, language}) => {
    const reducedMotion = prefersReducedMotion();
    return (
        <video
            className={styles.video}
            aria-label={title}
            poster={tourFileUrlOf(media.poster)}
            crossOrigin="anonymous"
            autoPlay={!reducedMotion}
            controls={reducedMotion}
            muted
            loop
            playsInline
        >
            <source src={tourFileUrlOf(media.webm)} type="video/webm"/>
            <source src={tourFileUrlOf(media.mp4)} type="video/mp4"/>
            <track kind="subtitles" srcLang={language} label={language.toUpperCase()} src={tourFileUrlOf(media.subtitles[language])} default/>
        </video>
    );
};

export default TourStepVideo;
