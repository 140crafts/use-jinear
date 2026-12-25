import type {IntroductionChapter, IntroductionExcerpt} from "./tutorialTimeline";
import {framesOf, INTRO_SECONDS, OUTRO_SECONDS, SCENE_FADE_SECONDS} from "./tutorialVideoLayout";

const CHAPTER_CARD_SECONDS = 1.5;

export interface PlacedExcerpt {
    excerpt: IntroductionExcerpt;
    startFrame: number;
    frames: number;
}

export interface PlacedChapter {
    title: string;
    cardStartFrame: number;
    cardFrames: number;
    excerpts: PlacedExcerpt[];
}

const placeExcerpts = (excerpts: IntroductionExcerpt[], firstStartFrame: number, fadeFrames: number): PlacedExcerpt[] => {
    let startFrame = firstStartFrame;
    return excerpts.map((excerpt) => {
        const placedExcerpt = {excerpt, startFrame, frames: framesOf(excerpt.endSeconds - excerpt.startSeconds)};
        startFrame += placedExcerpt.frames - fadeFrames;
        return placedExcerpt;
    });
};

export const introductionSectionsOf = (chapters: IntroductionChapter[]) => {
    const introFrames = framesOf(INTRO_SECONDS);
    const fadeFrames = framesOf(SCENE_FADE_SECONDS);
    const cardFrames = framesOf(CHAPTER_CARD_SECONDS);
    const outroFrames = framesOf(OUTRO_SECONDS);
    let nextStartFrame = introFrames;
    const placedChapters = chapters.map((chapter): PlacedChapter => {
        const cardStartFrame = nextStartFrame;
        const excerpts = placeExcerpts(chapter.excerpts, cardStartFrame + cardFrames, fadeFrames);
        const lastExcerpt = excerpts[excerpts.length - 1];
        nextStartFrame = lastExcerpt.startFrame + lastExcerpt.frames - fadeFrames;
        return {title: chapter.title, cardStartFrame, cardFrames: cardFrames + fadeFrames, excerpts};
    });
    return {introFrames, fadeFrames, placedChapters, outroStartFrame: nextStartFrame, outroFrames, totalFrames: nextStartFrame + outroFrames};
};
