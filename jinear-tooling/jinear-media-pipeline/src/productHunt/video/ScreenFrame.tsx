import React from "react";
import {Img, OffthreadVideo, staticFile} from "remotion";
import type {Look} from "./looks";
import type {ScreenFocus} from "./slides";

export const APP_VIEWPORT_WIDTH = 1440;
export const APP_VIEWPORT_HEIGHT = 900;

export interface ScreenCameraView {
    scale: number;
    centerX: number;
    centerY: number;
}

export type ScreenMedia =
    | {kind: "image"; file: string}
    | {kind: "video"; file: string; startFromFrame?: number; playbackRate?: number}
    | {kind: "crossfade"; files: string[]; activeIndex: number; nextIndex: number; progress: number};

interface ScreenFrameProps {
    look: Look;
    media: ScreenMedia;
    width: number;
    height?: number;
    focus?: ScreenFocus;
    camera?: ScreenCameraView;
    toolbar?: boolean;
    radius?: number;
    style?: React.CSSProperties;
}

const TOOLBAR_HEIGHT_SHARE = 0.026;

const toolbarColorsOf = (look: Look) => look.appearance === "dark"
    ? {background: "#141517", dot: "rgba(255,255,255,0.16)", border: "rgba(255,255,255,0.06)"}
    : {background: "#f6f6f7", dot: "#d9d9de", border: "#e6e6ea"};

const WINDOW_BUTTON_COLORS = ["#ff5f57", "#febc2e", "#28c840"];
const STUDIO_ADDRESS = "app.jinear.co";

const Toolbar: React.FC<{look: Look; width: number}> = ({look, width}) => {
    const colors = toolbarColorsOf(look);
    const height = Math.round(width * TOOLBAR_HEIGHT_SHARE);
    const dotSize = Math.max(6, Math.round(height * 0.34));
    const isStudio = look.name === "studio";
    return (
        <div style={{height, background: colors.background, borderBottom: `1px solid ${colors.border}`, display: "flex", alignItems: "center", gap: dotSize * 0.7, paddingLeft: dotSize * 1.3, position: "relative"}}>
            {WINDOW_BUTTON_COLORS.map((buttonColor) => (
                <div key={buttonColor} style={{width: dotSize, height: dotSize, borderRadius: "50%", background: isStudio ? buttonColor : colors.dot}}/>
            ))}
            {isStudio && (
                <div style={{
                    position: "absolute", left: "50%", top: "50%", transform: "translate(-50%, -50%)", height: height * 0.62, width: width * 0.24, borderRadius: height * 0.18,
                    background: "#e8e8ec", color: "#6e6e73", fontFamily: look.bodyFont, fontSize: height * 0.36, display: "flex", alignItems: "center", justifyContent: "center", letterSpacing: "-0.005em"
                }}>
                    {STUDIO_ADDRESS}
                </div>
            )}
        </div>
    );
};

export const toolbarHeightOf = (width: number) => Math.round(width * TOOLBAR_HEIGHT_SHARE);

const MediaLayer: React.FC<{media: ScreenMedia; width: number; height: number}> = ({media, width, height}) => {
    const fill: React.CSSProperties = {position: "absolute", left: 0, top: 0, width, height, display: "block"};
    if (media.kind === "image") {
        return <Img src={staticFile(media.file)} style={fill}/>;
    }
    if (media.kind === "video") {
        return <OffthreadVideo src={staticFile(media.file)} muted startFrom={media.startFromFrame ?? 0} playbackRate={media.playbackRate ?? 1} style={fill}/>;
    }
    return (
        <>
            <Img src={staticFile(media.files[media.activeIndex])} style={fill}/>
            <Img src={staticFile(media.files[media.nextIndex])} style={{...fill, opacity: media.progress}}/>
        </>
    );
};

export const ScreenFrame: React.FC<ScreenFrameProps> = ({look, media, width, height, focus, camera, toolbar = true, radius, style}) => {
    const visibleFocus = focus ?? {x: 0, y: 0, width: APP_VIEWPORT_WIDTH};
    const focusScale = width / visibleFocus.width;
    const toolbarHeight = toolbar ? toolbarHeightOf(width) : 0;
    const viewportHeight = height !== undefined ? height - toolbarHeight : Math.round((APP_VIEWPORT_HEIGHT - visibleFocus.y) * focusScale);
    const mediaWidth = APP_VIEWPORT_WIDTH * focusScale;
    const mediaHeight = APP_VIEWPORT_HEIGHT * focusScale;
    const cameraView = camera ?? {scale: 1, centerX: APP_VIEWPORT_WIDTH / 2, centerY: APP_VIEWPORT_HEIGHT / 2};
    const cameraTransform = `translate(${width / 2 - cameraView.centerX * focusScale * cameraView.scale}px, ${viewportHeight / 2 - cameraView.centerY * focusScale * cameraView.scale}px) scale(${cameraView.scale})`;
    const focusTransform = `translate(${-visibleFocus.x * focusScale}px, ${-visibleFocus.y * focusScale}px)`;
    const cornerRadius = radius ?? Math.round(width * 0.012);
    return (
        <div style={{
            width, borderRadius: cornerRadius, overflow: "hidden", border: look.frameBorder, boxShadow: look.frameShadow,
            background: look.frameBackground, position: "relative", ...style
        }}>
            {toolbar && <Toolbar look={look} width={width}/>}
            <div style={{position: "relative", width, height: viewportHeight, overflow: "hidden"}}>
                <div style={{position: "absolute", left: 0, top: 0, width: mediaWidth, height: mediaHeight, transformOrigin: "0 0", transform: camera ? cameraTransform : focusTransform}}>
                    <MediaLayer media={media} width={mediaWidth} height={mediaHeight}/>
                </div>
            </div>
        </div>
    );
};
