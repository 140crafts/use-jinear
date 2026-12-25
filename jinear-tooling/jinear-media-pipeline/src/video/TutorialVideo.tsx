import React from "react";
import {AbsoluteFill, Img, interpolate, OffthreadVideo, Sequence, spring, staticFile, useCurrentFrame, useVideoConfig} from "remotion";
import {screenCameraAt, transformOfCamera} from "./screenCamera";
import type {TimelineCaption, TutorialTimeline, TutorialVideoProps} from "./tutorialTimeline";
import {
    BRAND,
    CAPTION_CENTER_Y,
    framesOf,
    SCREEN_HEIGHT,
    SCREEN_LEFT,
    SCREEN_TOP,
    SCREEN_WIDTH,
    tutorialSectionsOf,
    VIDEO_FRAMES_PER_SECOND
} from "./tutorialVideoLayout";

export const JINEAR_ICON_FILE_NAME = "jinear-icon.png";

const CAPTION_FADE_SECONDS = 0.25;

export const useRiseIn = (delayFrames: number) => {
    const frame = useCurrentFrame();
    const {fps} = useVideoConfig();
    const progress = spring({frame: frame - delayFrames, fps, config: {damping: 200}, durationInFrames: 18});
    return {opacity: progress, transform: `translateY(${(1 - progress) * 28}px)`};
};

const fadeOut = (frame: number, startFrame: number, durationFrames: number) =>
    interpolate(frame, [startFrame, startFrame + durationFrames], [1, 0], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});

export const TitleCard: React.FC<{title: string; subtitle: string; fadeOutFromFrame?: number; fadeFrames: number}> = ({title, subtitle, fadeOutFromFrame, fadeFrames}) => {
    const frame = useCurrentFrame();
    const iconStyle = useRiseIn(0);
    const titleStyle = useRiseIn(5);
    const subtitleStyle = useRiseIn(10);
    const opacity = fadeOutFromFrame === undefined ? 1 : fadeOut(frame, fadeOutFromFrame, fadeFrames);
    return (
        <AbsoluteFill style={{background: BRAND.background, justifyContent: "center", padding: "0 220px", opacity, fontFamily: BRAND.fontFamily}}>
            <Img src={staticFile(JINEAR_ICON_FILE_NAME)} style={{width: 88, height: 88, borderRadius: 20, ...iconStyle}}/>
            <div style={{marginTop: 44, fontSize: 88, fontWeight: 800, letterSpacing: "-0.035em", lineHeight: 1.02, color: BRAND.ink, maxWidth: 1400, ...titleStyle}}>
                {title}
            </div>
            <div style={{marginTop: 26, fontSize: 38, fontWeight: 500, lineHeight: 1.35, color: BRAND.inkSecondary, maxWidth: 1300, ...subtitleStyle}}>
                {subtitle}
            </div>
            <div style={{marginTop: 48, width: 96, height: 6, borderRadius: 3, background: BRAND.accent, ...subtitleStyle}}/>
        </AbsoluteFill>
    );
};

const activeCaptionAt = (captions: TimelineCaption[], seconds: number) =>
    captions.find((caption) => caption.startSeconds <= seconds && seconds < caption.endSeconds);

const Caption: React.FC<{captions: TimelineCaption[]; seconds: number}> = ({captions, seconds}) => {
    const caption = activeCaptionAt(captions, seconds);
    if (!caption) {
        return null;
    }
    const fadeIn = interpolate(seconds, [caption.startSeconds, caption.startSeconds + CAPTION_FADE_SECONDS], [0, 1], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    const fadeAway = interpolate(seconds, [caption.endSeconds - CAPTION_FADE_SECONDS, caption.endSeconds], [1, 0], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    const opacity = Math.min(fadeIn, fadeAway);
    return (
        <div style={{position: "absolute", left: 0, right: 0, top: CAPTION_CENTER_Y, display: "flex", justifyContent: "center", transform: `translateY(-50%) translateY(${(1 - fadeIn) * 10}px)`, opacity}}>
            <div style={{maxWidth: 1560, padding: "16px 32px", borderRadius: 999, background: BRAND.ink, color: "#fff", fontFamily: BRAND.fontFamily, fontSize: 36, fontWeight: 600, lineHeight: 1.25, textAlign: "center", letterSpacing: "-0.01em"}}>
                {caption.text}
            </div>
        </div>
    );
};

interface ScreenProps {
    recordingFileName: string;
    timeline: TutorialTimeline;
    fadeFrames: number;
    startSeconds?: number;
}

export const Screen: React.FC<ScreenProps> = ({recordingFileName, timeline, fadeFrames, startSeconds = 0}) => {
    const frame = useCurrentFrame();
    const recordingSeconds = startSeconds + frame / VIDEO_FRAMES_PER_SECOND;
    const camera = screenCameraAt(recordingSeconds, timeline);
    const entrance = interpolate(frame, [0, fadeFrames], [0, 1], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    return (
        <AbsoluteFill style={{background: `linear-gradient(180deg, ${BRAND.background} 0%, ${BRAND.backgroundSunk} 100%)`}}>
            <div style={{
                position: "absolute", left: SCREEN_LEFT, top: SCREEN_TOP, width: SCREEN_WIDTH, height: SCREEN_HEIGHT,
                borderRadius: 18, overflow: "hidden", border: `1px solid ${BRAND.border}`, background: "#fff",
                boxShadow: "0 30px 80px rgba(28, 26, 22, 0.14), 0 4px 14px rgba(28, 26, 22, 0.06)",
                opacity: entrance, transform: `translateY(${(1 - entrance) * 40}px)`
            }}>
                <div style={{width: SCREEN_WIDTH, height: SCREEN_HEIGHT, transformOrigin: "0 0", transform: transformOfCamera(camera)}}>
                    <OffthreadVideo src={staticFile(recordingFileName)} trimBefore={framesOf(startSeconds)} muted style={{width: SCREEN_WIDTH, height: SCREEN_HEIGHT, display: "block"}}/>
                </div>
            </div>
            <Caption captions={timeline.captions} seconds={recordingSeconds}/>
        </AbsoluteFill>
    );
};

export const TutorialVideo: React.FC<TutorialVideoProps> = (props) => {
    const sections = tutorialSectionsOf(props.timeline);
    return (
        <AbsoluteFill style={{background: BRAND.background}}>
            <Sequence from={sections.introFrames} durationInFrames={sections.screenFrames}>
                <Screen recordingFileName={props.recordingFileName} timeline={props.timeline} fadeFrames={sections.fadeFrames}/>
            </Sequence>
            <Sequence from={0} durationInFrames={sections.introFrames + sections.fadeFrames}>
                <TitleCard title={props.title} subtitle={props.subtitle} fadeOutFromFrame={sections.introFrames} fadeFrames={sections.fadeFrames}/>
            </Sequence>
            <Sequence from={sections.outroStartFrame} durationInFrames={sections.outroFrames}>
                <OutroCard fadeFrames={sections.fadeFrames}/>
            </Sequence>
        </AbsoluteFill>
    );
};

export const OutroCard: React.FC<{fadeFrames: number}> = ({fadeFrames}) => {
    const frame = useCurrentFrame();
    const opacity = interpolate(frame, [0, fadeFrames], [0, 1], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    return (
        <AbsoluteFill style={{opacity}}>
            <TitleCard title="Try it on jinear.co" subtitle="Open source. Use the hosted version, or run it on your own server." fadeFrames={fadeFrames}/>
        </AbsoluteFill>
    );
};
