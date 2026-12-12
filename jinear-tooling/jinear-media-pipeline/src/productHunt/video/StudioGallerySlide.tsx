import React from "react";
import {Backdrop} from "./Backdrop";
import type {Look} from "./looks";
import {RecordingFrame} from "./RecordingFrame";
import {ScreenFrame} from "./ScreenFrame";
import {GALLERY_HEIGHT, GALLERY_WIDTH, type Slide, type SlideMotion, type SlideVisual} from "./slides";
import {type StageRectangle, StudioStage} from "./StudioStage";
import {Eyebrow, Headline, Subtitle, Wordmark} from "./Typography";
import {ChatCard, CollageVisual, FeaturesVisual, LightDarkVisual, PhoneFrame, PricingVisual, screenFileOf, TerminalVisual, ThemeStripes, themeStripesRevealAt} from "./Visuals";

const STAGE_MARGIN = 28;
const STAGE_TOP = 252;
const STAGE_RADIUS = 26;
const WINDOW_TOP = 44;
const WINDOW_WIDTH = 1000;

const STAGE: StageRectangle = {left: STAGE_MARGIN, top: STAGE_TOP, width: GALLERY_WIDTH - STAGE_MARGIN * 2, height: GALLERY_HEIGHT - STAGE_TOP - STAGE_MARGIN};

const centeredLeftOf = (width: number) => (STAGE.width - width) / 2;

const windowWidthOf = (visual: SlideVisual) => visual.kind === "screen" && visual.screenName === "search" ? 720 : WINDOW_WIDTH;

const StageContent: React.FC<{look: Look; visual: SlideVisual; motion?: SlideMotion}> = ({look, visual, motion}) => {
    const windowWidth = windowWidthOf(visual);
    if (motion?.playback && (visual.kind === "screen" || visual.kind === "themes")) {
        return (
            <div style={{position: "absolute", left: centeredLeftOf(windowWidth), top: WINDOW_TOP}}>
                <RecordingFrame look={look} playback={motion.playback} track={motion.track} width={windowWidth} frameCount={motion.frameCount} height={STAGE.height - WINDOW_TOP + 16}/>
            </div>
        );
    }
    switch (visual.kind) {
        case "screen":
            return (
                <div style={{position: "absolute", left: centeredLeftOf(windowWidth), top: WINDOW_TOP}}>
                    <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, visual.screenName)}} width={windowWidth} focus={visual.focus}/>
                </div>
            );
        case "themes":
            return <div style={{position: "absolute", left: centeredLeftOf(WINDOW_WIDTH), top: WINDOW_TOP}}><ThemeStripes look={look} width={WINDOW_WIDTH} height={0} revealShare={motion ? themeStripesRevealAt(motion.seconds) : 1}/></div>;
        case "lightDark":
            return <div style={{position: "absolute", left: centeredLeftOf(WINDOW_WIDTH), top: WINDOW_TOP}}><LightDarkVisual look={look} width={WINDOW_WIDTH} height={0}/></div>;
        case "collage":
            return <div style={{position: "absolute", left: centeredLeftOf(1100), top: 26}}><CollageVisual look={look} width={1100} height={0}/></div>;
        case "agent":
            return (
                <>
                    <div style={{position: "absolute", left: 70, top: WINDOW_TOP}}>
                        <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "mcp-note")}} width={770} focus={{x: 312, y: 60, width: 1110}}/>
                    </div>
                    <div style={{position: "absolute", left: STAGE.width - 70 - 420, top: 30}}>
                        <ChatCard look={look} width={420} height={STAGE.height - 60} seconds={motion?.seconds} compactTools={true}/>
                    </div>
                </>
            );
        case "terminal":
            return (
                <div style={{position: "absolute", left: centeredLeftOf(940), top: 36}}>
                    <TerminalVisual look={look} width={940} height={STAGE.height - 72} fontScale={0.78} seconds={motion?.seconds}/>
                </div>
            );
        case "pricing":
            return <div style={{position: "absolute", left: centeredLeftOf(1060), top: 62}}><PricingVisual look={look} width={1060} height={STAGE.height - 124} seconds={motion?.seconds}/></div>;
        case "features":
            return <div style={{position: "absolute", left: centeredLeftOf(1110), top: 44}}><FeaturesVisual look={look} width={1110} height={STAGE.height - 88} seconds={motion?.seconds}/></div>;
        case "phones":
            return (
                <>
                    <div style={{position: "absolute", left: 96, top: WINDOW_TOP}}>
                        <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "calendar")}} width={800}/>
                    </div>
                    <PhoneFrame look={look} width={214} file={`phone/${look.appearance}/tasks.png`} style={{position: "absolute", left: 790, top: 70}}/>
                    <PhoneFrame look={look} width={214} file={`phone/${look.appearance}/notes.png`} style={{position: "absolute", left: 960, top: 112}}/>
                </>
            );
    }
};

export const StudioSlideView: React.FC<{look: Look; slide: Slide; motion?: SlideMotion}> = ({look, slide, motion}) => (
    <Backdrop look={look}>
        <div style={{position: "absolute", left: 90, right: 90, top: 20, height: STAGE_TOP - 20, display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: 10}}>
            <Eyebrow look={look} size={18} text={slide.eyebrow} align="center"/>
            <Headline look={look} size={54} title={slide.title} accent={slide.titleAccent} align="center" style={{maxWidth: 1020, lineHeight: 1.07}}/>
            <Subtitle look={look} size={20} text={slide.subtitle} align="center" style={{maxWidth: 820, marginTop: 4}}/>
        </div>
        <StudioStage rectangle={STAGE} radius={STAGE_RADIUS}>
            <StageContent look={look} visual={slide.visual} motion={motion}/>
        </StudioStage>
        <Wordmark look={look} size={14} style={{position: "absolute", left: 40, top: 32}}/>
    </Backdrop>
);
