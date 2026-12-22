import React from "react";
import {AbsoluteFill, interpolate, OffthreadVideo, staticFile, useCurrentFrame} from "remotion";
import {screenCameraAt, transformOfCamera} from "./screenCamera";
import type {TimelineCaption, TourStepVideoProps} from "./tutorialTimeline";
import {BRAND, SCREEN_HEIGHT, SCREEN_WIDTH, VIDEO_FRAMES_PER_SECOND} from "./tutorialVideoLayout";

const CAPTION_FADE_SECONDS = 0.25;
const CAPTION_BOTTOM_PIXELS = 36;

const activeCaptionAt = (captions: TimelineCaption[], seconds: number) =>
    captions.find((caption) => caption.startSeconds <= seconds && seconds < caption.endSeconds);

const TourCaption: React.FC<{captions: TimelineCaption[]}> = ({captions}) => {
    const frame = useCurrentFrame();
    const seconds = frame / VIDEO_FRAMES_PER_SECOND;
    const caption = activeCaptionAt(captions, seconds);
    if (!caption) {
        return null;
    }
    const fadeIn = interpolate(seconds, [caption.startSeconds, caption.startSeconds + CAPTION_FADE_SECONDS], [0, 1], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    const fadeAway = interpolate(seconds, [caption.endSeconds - CAPTION_FADE_SECONDS, caption.endSeconds], [1, 0], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    return (
        <div style={{position: "absolute", left: 0, right: 0, bottom: CAPTION_BOTTOM_PIXELS, display: "flex", justifyContent: "center", opacity: Math.min(fadeIn, fadeAway), transform: `translateY(${(1 - fadeIn) * 10}px)`}}>
            <div style={{maxWidth: SCREEN_WIDTH - 160, padding: "14px 30px", borderRadius: 999, background: "rgba(28, 26, 22, 0.9)", color: "#fff", fontFamily: BRAND.fontFamily, fontSize: 34, fontWeight: 600, lineHeight: 1.25, textAlign: "center", letterSpacing: "-0.01em", boxShadow: "0 10px 30px rgba(0, 0, 0, 0.25)"}}>
                {caption.text}
            </div>
        </div>
    );
};

export const TourStepVideo: React.FC<TourStepVideoProps> = ({recordingFileName, timeline}) => {
    const frame = useCurrentFrame();
    const camera = screenCameraAt(frame / VIDEO_FRAMES_PER_SECOND, timeline);
    return (
        <AbsoluteFill style={{background: "#000", overflow: "hidden"}}>
            <div style={{width: SCREEN_WIDTH, height: SCREEN_HEIGHT, transformOrigin: "0 0", transform: transformOfCamera(camera)}}>
                <OffthreadVideo src={staticFile(recordingFileName)} muted style={{width: SCREEN_WIDTH, height: SCREEN_HEIGHT, display: "block"}}/>
            </div>
            <TourCaption captions={timeline.captions}/>
        </AbsoluteFill>
    );
};
