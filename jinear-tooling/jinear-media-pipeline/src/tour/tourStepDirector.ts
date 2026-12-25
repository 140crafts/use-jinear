import type {Page} from "playwright";
import type {Performer} from "../record/performer";
import {createTutorialDirector} from "../tutorials/tutorialDirector";
import type {TutorialTimeline} from "../video/tutorialTimeline";
import {TOUR_VIEWPORT} from "./tourBrowser";
import {hideSpotlight, showSpotlight} from "./tourSpotlight";
import type {TourDirector, TourStep} from "./tourSteps";
import {captionTextOf, fillTourText, TOUR_LANGUAGES, type TourCaptionValues, type TourText} from "./tourText";

export interface SpokenCaption {
    key: string;
    values: TourCaptionValues;
}

export interface TourStepDirector {
    director: TourDirector;
    spokenCaptions: SpokenCaption[];
    timelineOf: (durationSeconds: number) => TutorialTimeline;
}

const filledCaptionOf = (step: TourStep, key: string, values: TourCaptionValues): TourText => {
    const captionText = captionTextOf(step.name, step.captions, key);
    return Object.fromEntries(TOUR_LANGUAGES.map((language) => [language, fillTourText(captionText[language], values)])) as TourText;
};

export const createTourStepDirector = (page: Page, step: TourStep, performer: Performer, outputSecondsNow: () => number): TourStepDirector => {
    const {caption: showEnglishCaption, timelineOf, ...tutorialDirector} = createTutorialDirector(performer, outputSecondsNow, TOUR_VIEWPORT);
    const spokenCaptions: SpokenCaption[] = [];
    const director: TourDirector = {
        ...tutorialDirector,
        caption: async (key, values = {}) => {
            await showEnglishCaption(filledCaptionOf(step, key, values).en);
            spokenCaptions.push({key, values});
        },
        spotlight: (target) => showSpotlight(page, target),
        clearSpotlight: () => hideSpotlight(page)
    };
    return {director, spokenCaptions, timelineOf};
};
