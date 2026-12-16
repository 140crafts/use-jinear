import React, {useMemo} from "react";
import {useCurrentFrame} from "remotion";
import type {PointerTrack} from "../pointerTrack";
import {cursorCameraPathOf, DEFAULT_CURSOR_CAMERA, fixedCameraOf, wideViewOf} from "./cursorCamera";
import type {Look, LookName} from "./looks";
import {APP_VIEWPORT_HEIGHT, APP_VIEWPORT_WIDTH, ScreenFrame, toolbarHeightOf} from "./ScreenFrame";

export const RECORDING_FPS = 30;

const ZOOM_BY_LOOK: Record<LookName, number> = {paper: 1.4, ember: 1.38, night: 1.3, cream: 1.4, studio: 1.4};

export interface RecordingPlayback {
    recording: string;
    startSeconds?: number;
    playbackRate?: number;
    zoom?: number;
    fixedCamera?: boolean;
}

export const RecordingFrame: React.FC<{look: Look; playback: RecordingPlayback; track: PointerTrack | undefined; width: number; frameCount: number; height?: number}> = ({look, playback, track, width, frameCount, height}) => {
    const frame = useCurrentFrame();
    const playbackRate = playback.playbackRate ?? 1;
    const startSeconds = playback.startSeconds ?? 0;
    const zoom = playback.zoom ?? ZOOM_BY_LOOK[look.name];
    const fixedCamera = playback.fixedCamera ?? false;
    const naturalViewportHeight = (APP_VIEWPORT_HEIGHT * width) / APP_VIEWPORT_WIDTH;
    const visibleHeightShare = height === undefined ? 1 : Math.min(1, (height - toolbarHeightOf(width)) / naturalViewportHeight);
    const cameraPath = useMemo(() => {
        if (!track) {
            return undefined;
        }
        if (zoom <= 1) {
            return [wideViewOf(visibleHeightShare)];
        }
        if (fixedCamera) {
            const endSeconds = startSeconds + (frameCount / RECORDING_FPS) * playbackRate;
            return [fixedCameraOf(track, startSeconds, endSeconds, zoom, visibleHeightShare)];
        }
        return cursorCameraPathOf(track, {...DEFAULT_CURSOR_CAMERA, zoom, startSeconds, playbackRate, frameCount, fps: RECORDING_FPS, visibleHeightShare});
    }, [track, fixedCamera, zoom, startSeconds, playbackRate, frameCount, visibleHeightShare]);
    const camera = cameraPath?.[Math.min(frame, cameraPath.length - 1)];
    return (
        <ScreenFrame
            look={look}
            width={width}
            height={height}
            media={{kind: "video", file: `recordings/${look.appearance}/${playback.recording}.mp4`, startFromFrame: Math.round(startSeconds * RECORDING_FPS), playbackRate}}
            camera={camera}
        />
    );
};
