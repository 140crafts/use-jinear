import type {PointerSample, PointerTrack} from "../pointerTrack";
import {APP_VIEWPORT_HEIGHT, APP_VIEWPORT_WIDTH, type ScreenCameraView} from "./ScreenFrame";

export interface CursorCameraOptions {
    zoom: number;
    startSeconds: number;
    playbackRate: number;
    frameCount: number;
    fps: number;
    wideLeadInSeconds: number;
    wideLeadOutSeconds: number;
    lookAheadSeconds: number;
    springStrength: number;
    visibleHeightShare: number;
}

export const wideViewOf = (visibleHeightShare: number): ScreenCameraView => ({scale: 1, centerX: APP_VIEWPORT_WIDTH / 2, centerY: (APP_VIEWPORT_HEIGHT * visibleHeightShare) / 2});

const clamp = (value: number, minimum: number, maximum: number) => Math.min(maximum, Math.max(minimum, value));

const pointerAt = (moves: PointerSample[], seconds: number): {x: number; y: number} => {
    if (moves.length === 0) {
        return {x: APP_VIEWPORT_WIDTH / 2, y: APP_VIEWPORT_HEIGHT / 2};
    }
    if (seconds <= moves[0].seconds) {
        return moves[0];
    }
    for (let moveIndex = 1; moveIndex < moves.length; moveIndex += 1) {
        const next = moves[moveIndex];
        if (next.seconds >= seconds) {
            const previous = moves[moveIndex - 1];
            const share = (seconds - previous.seconds) / Math.max(0.0001, next.seconds - previous.seconds);
            return {x: previous.x + (next.x - previous.x) * share, y: previous.y + (next.y - previous.y) * share};
        }
    }
    return moves[moves.length - 1];
};

export const keptInsideScreen = (view: ScreenCameraView, visibleHeightShare = 1): ScreenCameraView => {
    const halfVisibleWidth = APP_VIEWPORT_WIDTH / (2 * view.scale);
    const halfVisibleHeight = (APP_VIEWPORT_HEIGHT * visibleHeightShare) / (2 * view.scale);
    return {
        scale: view.scale,
        centerX: clamp(view.centerX, halfVisibleWidth, APP_VIEWPORT_WIDTH - halfVisibleWidth),
        centerY: clamp(view.centerY, halfVisibleHeight, APP_VIEWPORT_HEIGHT - halfVisibleHeight)
    };
};

const targetViewAt = (track: PointerTrack, options: CursorCameraOptions, frame: number): ScreenCameraView => {
    const sceneSeconds = frame / options.fps;
    const sceneDurationSeconds = options.frameCount / options.fps;
    const isWide = sceneSeconds < options.wideLeadInSeconds || sceneSeconds > sceneDurationSeconds - options.wideLeadOutSeconds;
    if (isWide) {
        return wideViewOf(options.visibleHeightShare);
    }
    const recordingSeconds = options.startSeconds + (sceneSeconds + options.lookAheadSeconds) * options.playbackRate;
    const pointer = pointerAt(track.moves, recordingSeconds);
    return keptInsideScreen({scale: options.zoom, centerX: pointer.x, centerY: pointer.y}, options.visibleHeightShare);
};

export const cursorCameraPathOf = (track: PointerTrack, options: CursorCameraOptions): ScreenCameraView[] => {
    const frameSeconds = 1 / options.fps;
    const angularFrequency = options.springStrength;
    const path: ScreenCameraView[] = [];
    let current = wideViewOf(options.visibleHeightShare);
    let velocity = {scale: 0, centerX: 0, centerY: 0};
    for (let frame = 0; frame < options.frameCount; frame += 1) {
        const target = targetViewAt(track, options, frame);
        const substeps = 4;
        for (let substep = 0; substep < substeps; substep += 1) {
            const stepSeconds = frameSeconds / substeps;
            const keys = ["scale", "centerX", "centerY"] as const;
            const nextVelocity = {...velocity};
            const next = {...current};
            for (const key of keys) {
                const acceleration = angularFrequency * angularFrequency * (target[key] - current[key]) - 2 * angularFrequency * velocity[key];
                nextVelocity[key] = velocity[key] + acceleration * stepSeconds;
                next[key] = current[key] + nextVelocity[key] * stepSeconds;
            }
            velocity = nextVelocity;
            current = next;
        }
        path.push(keptInsideScreen(current, options.visibleHeightShare));
    }
    return path;
};

export const DEFAULT_CURSOR_CAMERA: Omit<CursorCameraOptions, "startSeconds" | "playbackRate" | "frameCount" | "fps"> = {
    zoom: 1.35,
    wideLeadInSeconds: 0.7,
    wideLeadOutSeconds: 1.1,
    lookAheadSeconds: 0.25,
    springStrength: 3.2,
    visibleHeightShare: 1
};

const FIXED_CAMERA_PADDING_PIXELS = 140;

export const fixedCameraOf = (track: PointerTrack, startSeconds: number, endSeconds: number, maximumZoom: number, visibleHeightShare = 1): ScreenCameraView => {
    const movesInWindow = track.moves.filter((move) => move.seconds >= startSeconds && move.seconds <= endSeconds);
    if (movesInWindow.length === 0) {
        return wideViewOf(visibleHeightShare);
    }
    const left = Math.min(...movesInWindow.map((move) => move.x)) - FIXED_CAMERA_PADDING_PIXELS;
    const right = Math.max(...movesInWindow.map((move) => move.x)) + FIXED_CAMERA_PADDING_PIXELS;
    const top = Math.min(...movesInWindow.map((move) => move.y)) - FIXED_CAMERA_PADDING_PIXELS;
    const bottom = Math.max(...movesInWindow.map((move) => move.y)) + FIXED_CAMERA_PADDING_PIXELS;
    const zoomThatFitsWidth = APP_VIEWPORT_WIDTH / (right - left);
    const zoomThatFitsHeight = (APP_VIEWPORT_HEIGHT * visibleHeightShare) / (bottom - top);
    const zoom = clamp(Math.min(zoomThatFitsWidth, zoomThatFitsHeight, maximumZoom), 1, maximumZoom);
    return keptInsideScreen({scale: zoom, centerX: (left + right) / 2, centerY: (top + bottom) / 2}, visibleHeightShare);
};
