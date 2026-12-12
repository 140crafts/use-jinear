import React from "react";
import {AbsoluteFill, useCurrentFrame} from "remotion";
import type {PointerTrack} from "../pointerTrack";
import {Backdrop} from "./Backdrop";
import {LOOKS, type Look, type LookName} from "./looks";
import {RECORDING_FPS, RecordingFrame, type RecordingPlayback} from "./RecordingFrame";
import {ScreenFrame} from "./ScreenFrame";
import {GALLERY_HEIGHT, GALLERY_WIDTH, type Slide, type SlideMotion, SLIDES} from "./slides";
import {StudioSlideView} from "./StudioGallerySlide";
import {Eyebrow, Headline, Subtitle, Wordmark} from "./Typography";
import {AgentVisual, CollageVisual, FeaturesVisual, LightDarkVisual, PhonesVisual, PricingVisual, screenFileOf, TerminalVisual, ThemeStripes, themeStripesRevealAt} from "./Visuals";

export {GALLERY_HEIGHT, GALLERY_WIDTH};

export interface GallerySlideProps extends Record<string, unknown> {
    lookName: LookName;
    slideId: string;
}

export interface GalleryMotionProps extends GallerySlideProps {
    playback?: RecordingPlayback;
    seconds: number;
    visualStartSeconds?: number;
    pointerTracks: Record<string, PointerTrack>;
}

const STACKED_VISUAL_TOP = 300;
const STACKED_VISUAL_WIDTH = 1110;
const SPLIT_TEXT_LEFT = 72;
const SPLIT_TEXT_WIDTH = 440;
const SPLIT_VISUAL_LEFT = 548;

const tiltStyleOf = (look: Look): React.CSSProperties => look.name === "night"
    ? {transform: "perspective(2200px) rotateX(18deg) scale(1.02)", transformOrigin: "50% 0%"}
    : {};

const StackedVisual: React.FC<{look: Look; slide: Slide; motion?: SlideMotion}> = ({look, slide, motion}) => {
    const visual = slide.visual;
    const left = (GALLERY_WIDTH - STACKED_VISUAL_WIDTH) / 2;
    if (motion?.playback && (visual.kind === "screen" || visual.kind === "themes")) {
        return (
            <div style={{position: "absolute", left, top: STACKED_VISUAL_TOP}}>
                <RecordingFrame look={look} playback={motion.playback} track={motion.track} width={STACKED_VISUAL_WIDTH} frameCount={motion.frameCount}/>
            </div>
        );
    }
    if (visual.kind === "screen") {
        return (
            <div style={{position: "absolute", left, top: STACKED_VISUAL_TOP, ...(visual.tilt ? tiltStyleOf(look) : {})}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, visual.screenName)}} width={STACKED_VISUAL_WIDTH} focus={visual.focus}/>
            </div>
        );
    }
    if (visual.kind === "themes") {
        return (
            <div style={{position: "absolute", left, top: STACKED_VISUAL_TOP}}>
                <ThemeStripes look={look} width={STACKED_VISUAL_WIDTH} height={0} revealShare={motion ? themeStripesRevealAt(motion.seconds) : 1}/>
            </div>
        );
    }
    if (visual.kind === "collage") {
        return (
            <div style={{position: "absolute", left: 40, top: STACKED_VISUAL_TOP - 6}}>
                <CollageVisual look={look} width={GALLERY_WIDTH - 80} height={0}/>
            </div>
        );
    }
    if (visual.kind === "lightDark") {
        return (
            <div style={{position: "absolute", left, top: STACKED_VISUAL_TOP}}>
                <LightDarkVisual look={look} width={STACKED_VISUAL_WIDTH} height={0}/>
            </div>
        );
    }
    if (visual.kind === "pricing") {
        return (
            <div style={{position: "absolute", left: 110, top: STACKED_VISUAL_TOP + 20}}>
                <PricingVisual look={look} width={GALLERY_WIDTH - 220} height={330} seconds={motion?.seconds}/>
            </div>
        );
    }
    if (visual.kind === "features") {
        return (
            <div style={{position: "absolute", left: 80, top: STACKED_VISUAL_TOP}}>
                <FeaturesVisual look={look} width={GALLERY_WIDTH - 160} height={380} seconds={motion?.seconds}/>
            </div>
        );
    }
    return null;
};

const SplitVisual: React.FC<{look: Look; slide: Slide; motion?: SlideMotion}> = ({look, slide, motion}) => {
    const visual = slide.visual;
    const visualWidth = GALLERY_WIDTH - SPLIT_VISUAL_LEFT;
    if (motion?.playback && visual.kind === "screen") {
        return (
            <div style={{position: "absolute", left: SPLIT_VISUAL_LEFT, top: 92}}>
                <RecordingFrame look={look} playback={motion.playback} track={motion.track} width={820} frameCount={motion.frameCount}/>
            </div>
        );
    }
    if (visual.kind === "screen") {
        return (
            <div style={{position: "absolute", left: SPLIT_VISUAL_LEFT, top: 92}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, visual.screenName)}} width={visual.screenName === "search" ? 740 : 820} focus={visual.focus}/>
            </div>
        );
    }
    if (visual.kind === "agent") {
        return (
            <div style={{position: "absolute", left: SPLIT_VISUAL_LEFT - 20, top: 70}}>
                <AgentVisual look={look} width={visualWidth - 30} height={630} seconds={motion?.seconds}/>
            </div>
        );
    }
    if (visual.kind === "terminal") {
        return (
            <div style={{position: "absolute", left: SPLIT_VISUAL_LEFT, top: 96}}>
                <TerminalVisual look={look} width={GALLERY_WIDTH - SPLIT_VISUAL_LEFT - 44} height={600} fontScale={0.8} seconds={motion?.seconds}/>
            </div>
        );
    }
    if (visual.kind === "phones") {
        return (
            <div style={{position: "absolute", left: SPLIT_VISUAL_LEFT, top: 110}}>
                <PhonesVisual look={look} width={visualWidth + 40} height={560}/>
            </div>
        );
    }
    return null;
};

const StackedText: React.FC<{look: Look; slide: Slide}> = ({look, slide}) => (
    <div style={{position: "absolute", left: 90, right: 90, top: 70, display: "flex", flexDirection: "column", alignItems: "center", gap: 12}}>
        <Eyebrow look={look} size={17} text={slide.eyebrow} align="center"/>
        <Headline look={look} size={look.name === "ember" ? 52 : 50} title={slide.title} accent={slide.titleAccent} align="center" style={{maxWidth: 1000}}/>
        <Subtitle look={look} size={20} text={slide.subtitle} align="center" style={{maxWidth: 820, marginTop: 2}}/>
    </div>
);

const SplitText: React.FC<{look: Look; slide: Slide}> = ({look, slide}) => (
    <div style={{position: "absolute", left: SPLIT_TEXT_LEFT, width: SPLIT_TEXT_WIDTH, top: 0, bottom: 0, display: "flex", flexDirection: "column", justifyContent: "center", gap: 18}}>
        <Eyebrow look={look} size={17} text={slide.eyebrow}/>
        <Headline look={look} size={look.name === "ember" ? 54 : 52} title={slide.title} accent={slide.titleAccent} breakAccent={true}/>
        <Subtitle look={look} size={21} text={slide.subtitle} style={{marginTop: 4}}/>
    </div>
);

export const GallerySlideView: React.FC<{look: Look; slide: Slide; motion?: SlideMotion}> = ({look, slide, motion}) => look.name === "studio" ? <StudioSlideView look={look} slide={slide} motion={motion}/> : (
    <Backdrop look={look}>
        {slide.layout === "stacked" ? <StackedVisual look={look} slide={slide} motion={motion}/> : <SplitVisual look={look} slide={slide} motion={motion}/>}
        {slide.layout === "stacked" ? <StackedText look={look} slide={slide}/> : <SplitText look={look} slide={slide}/>}
        <AbsoluteFill style={{pointerEvents: "none"}}>
            <Wordmark look={look} size={look.name === "paper" ? 15 : 17} style={{position: "absolute", left: slide.layout === "split" ? SPLIT_TEXT_LEFT : 40, top: 36}}/>
        </AbsoluteFill>
    </Backdrop>
);

export const GallerySlide: React.FC<GallerySlideProps> = ({lookName, slideId}) => {
    const slide = SLIDES.find((candidate) => candidate.id === slideId) ?? SLIDES[0];
    return <GallerySlideView look={LOOKS[lookName]} slide={slide}/>;
};

export const GalleryMotion: React.FC<GalleryMotionProps> = ({lookName, slideId, playback, seconds, visualStartSeconds = 0, pointerTracks}) => {
    const frame = useCurrentFrame();
    const look = LOOKS[lookName];
    const slide = SLIDES.find((candidate) => candidate.id === slideId) ?? SLIDES[0];
    const track = playback ? pointerTracks[`${look.appearance}/${playback.recording}`] : undefined;
    const motion: SlideMotion = {playback, track, frameCount: Math.round(seconds * RECORDING_FPS), seconds: visualStartSeconds + frame / RECORDING_FPS};
    return <GallerySlideView look={look} slide={slide} motion={motion}/>;
};
