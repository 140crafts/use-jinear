import type {TutorialTimeline} from "./tutorialTimeline";

export const VIDEO_WIDTH = 1920;
export const VIDEO_HEIGHT = 1080;
export const VIDEO_FRAMES_PER_SECOND = 30;

export const INTRO_SECONDS = 2.6;
export const SCENE_FADE_SECONDS = 0.5;
export const OUTRO_SECONDS = 3.4;

export const SCREEN_WIDTH = 1472;
export const SCREEN_HEIGHT = 920;
export const SCREEN_LEFT = (VIDEO_WIDTH - SCREEN_WIDTH) / 2;
export const SCREEN_TOP = 40;
export const CAPTION_CENTER_Y = SCREEN_TOP + SCREEN_HEIGHT + (VIDEO_HEIGHT - SCREEN_TOP - SCREEN_HEIGHT) / 2;

export const BRAND = {
    background: "#fbfbfa",
    backgroundSunk: "#f1f0ec",
    border: "#e7e6e2",
    ink: "#1c1a16",
    inkSecondary: "#4f4b43",
    accent: "#d96a1a",
    fontFamily: "'Hanken Grotesk', ui-sans-serif, system-ui, -apple-system, sans-serif"
};

export const framesOf = (seconds: number) => Math.round(seconds * VIDEO_FRAMES_PER_SECOND);

export const tutorialSectionsOf = (timeline: TutorialTimeline) => {
    const introFrames = framesOf(INTRO_SECONDS);
    const fadeFrames = framesOf(SCENE_FADE_SECONDS);
    const screenFrames = framesOf(timeline.durationSeconds);
    const outroStartFrame = introFrames + screenFrames - fadeFrames;
    const outroFrames = framesOf(OUTRO_SECONDS);
    return {introFrames, fadeFrames, screenFrames, outroStartFrame, outroFrames, totalFrames: outroStartFrame + outroFrames};
};
