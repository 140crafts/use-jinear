import type {PointerTrack} from "../pointerTrack";
import type {LookName} from "./looks";

interface SceneBase {
    seconds: number;
    skipEntrance?: boolean;
}

export interface FeatureScene extends SceneBase {
    kind: "feature";
    recording: string;
    eyebrow: string;
    title: string;
    accent?: string;
    startSeconds?: number;
    playbackRate?: number;
    zoom?: number;
}

export type FilmScene =
    | (SceneBase & {kind: "kinetic"; words: string[]; finale?: string})
    | (SceneBase & {kind: "logo"; tagline: string})
    | FeatureScene
    | (SceneBase & {kind: "agent"; title: string; accent?: string; speed?: number})
    | (SceneBase & {kind: "terminal"; title: string; accent?: string; speed?: number})
    | (SceneBase & {kind: "stripes"; title: string; accent?: string})
    | (SceneBase & {kind: "pricing"; title: string; accent?: string})
    | (SceneBase & {kind: "features"; title: string; accent?: string})
    | (SceneBase & {kind: "end"; tagline: string});

export interface FilmProps extends Record<string, unknown> {
    lookName: LookName;
    scenes: FilmScene[];
    pointerTracks: Record<string, PointerTrack>;
    transitionSeconds: number;
}

export const FILM_FPS = 30;
export const FILM_WIDTH = 1920;
export const FILM_HEIGHT = 1080;

export const sceneStartFramesOf = (scenes: FilmScene[], transitionSeconds: number) => {
    const transitionFrames = Math.round(transitionSeconds * FILM_FPS);
    const startFrames: number[] = [];
    let cursorFrame = 0;
    for (const scene of scenes) {
        startFrames.push(cursorFrame);
        cursorFrame += Math.round(scene.seconds * FILM_FPS) - transitionFrames;
    }
    return {startFrames, totalFrames: cursorFrame + transitionFrames, transitionFrames};
};
