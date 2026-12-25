import type {TourStep} from "@/model/app/tour/tourManifest";
import React, {type RefObject, useEffect, useRef} from "react";
import styles from "./TourProgress.module.css";

interface TourProgressProps {
    steps: TourStep[];
    currentStepIndex: number;
    currentVideoRef: RefObject<HTMLVideoElement | null>;
}

interface CurrentStepFillProps {
    currentVideoRef: RefObject<HTMLVideoElement | null>;
}

const playedFractionOf = (video: HTMLVideoElement | null) => video?.duration ? video.currentTime / video.duration : 0;

const CurrentStepFill: React.FC<CurrentStepFillProps> = ({currentVideoRef}) => {
    const fillRef = useRef<HTMLDivElement>(null);

    useEffect(() => {
        let animationFrame: number;
        const showPlayedFraction = () => {
            if (fillRef.current) {
                fillRef.current.style.transform = `scaleX(${playedFractionOf(currentVideoRef.current)})`;
            }
            animationFrame = requestAnimationFrame(showPlayedFraction);
        };
        showPlayedFraction();
        return () => cancelAnimationFrame(animationFrame);
    }, [currentVideoRef]);

    return <div ref={fillRef} className={styles.currentStepFill}/>;
};

const TourProgress: React.FC<TourProgressProps> = ({steps, currentStepIndex, currentVideoRef}) => (
    <div className={styles.container} aria-hidden={true}>
        {steps.map(({name}, index) => (
            <div key={name} className={styles.segment}>
                {index < currentStepIndex && <div className={styles.passedStepFill}/>}
                {index == currentStepIndex && <CurrentStepFill currentVideoRef={currentVideoRef}/>}
            </div>
        ))}
    </div>
);

export default TourProgress;
