import React from "react";
import {AbsoluteFill} from "remotion";
import {Backdrop} from "./Backdrop";
import {JINEAR_ORANGE, LOOKS} from "./looks";
import {ScreenFrame} from "./ScreenFrame";
import {StudioStage} from "./StudioStage";
import {gradientTextStyle} from "./Typography";
import {screenFileOf} from "./Visuals";

export type VideoThumbnailVariant = "studio-own" | "studio-headline";

export interface VideoThumbnailProps extends Record<string, unknown> {
    variant: VideoThumbnailVariant;
}

export const VIDEO_THUMBNAIL_WIDTH = 1280;
export const VIDEO_THUMBNAIL_HEIGHT = 720;

const STUDIO = LOOKS.studio;

const headlineStyleOf = (size: number): React.CSSProperties => ({
    fontFamily: STUDIO.headlineFont, fontWeight: 600, fontSize: size, letterSpacing: "-0.03em", lineHeight: 1.02, color: STUDIO.ink
});

const StudioWordmark: React.FC<{size: number; style?: React.CSSProperties}> = ({size, style}) => (
    <div style={{...headlineStyleOf(size), letterSpacing: "-0.035em", ...style}}>
        Jinear<span style={{color: JINEAR_ORANGE}}>.</span>
    </div>
);

const OwnThumbnail: React.FC = () => (
    <Backdrop look={STUDIO}>
        <StudioStage rectangle={{left: 610, top: 64, width: 760, height: 720}} radius={40}>
            <div style={{position: "absolute", left: 56, top: 56}}>
                <ScreenFrame look={STUDIO} media={{kind: "image", file: screenFileOf(STUDIO, "tasks")}} width={1000}/>
            </div>
        </StudioStage>
        <div style={{position: "absolute", left: 64, top: 0, bottom: 0, width: 560, display: "flex", flexDirection: "column", justifyContent: "center", gap: 26}}>
            <StudioWordmark size={150}/>
            <div style={headlineStyleOf(62)}>
                Tasks, calendar,<br/>notes and files<br/><span style={gradientTextStyle}>you actually own.</span>
            </div>
        </div>
    </Backdrop>
);

const HeadlineThumbnail: React.FC = () => (
    <Backdrop look={STUDIO}>
        <StudioStage rectangle={{left: 72, top: 372, width: 1136, height: 420}} radius={40}>
            <div style={{position: "absolute", left: 98, top: 50}}>
                <ScreenFrame look={STUDIO} media={{kind: "image", file: screenFileOf(STUDIO, "calendar")}} width={940}/>
            </div>
        </StudioStage>
        <AbsoluteFill style={{alignItems: "center", paddingTop: 70}}>
            <div style={{...headlineStyleOf(124), textAlign: "center"}}>
                Work you<br/><span style={gradientTextStyle}>actually own.</span>
            </div>
        </AbsoluteFill>
        <StudioWordmark size={46} style={{position: "absolute", left: 52, top: 40}}/>
    </Backdrop>
);

export const VideoThumbnail: React.FC<VideoThumbnailProps> = ({variant}) => variant === "studio-own" ? <OwnThumbnail/> : <HeadlineThumbnail/>;
