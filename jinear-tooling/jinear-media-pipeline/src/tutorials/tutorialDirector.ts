import type {Locator} from "playwright";
import {DEMO_VIEWPORT} from "../browser/demoBrowser";
import type {Performer} from "../record/performer";
import type {CameraMove, FocusBox, TimelineCaption, TutorialTimeline} from "../video/tutorialTimeline";

export interface TutorialDirector {
    performer: Performer;
    caption: (text: string) => Promise<void>;
    zoomTo: (target: Locator | FocusBox, scale?: number) => Promise<void>;
    zoomOut: () => void;
    finish: () => Promise<void>;
    timelineOf: (durationSeconds: number) => TutorialTimeline;
}

const DEFAULT_ZOOM_SCALE = 1.6;
const FOCUS_PADDING_PIXELS = 24;
const MINIMUM_READING_SECONDS = 1.8;
const BASE_READING_SECONDS = 1.0;
const READING_SECONDS_PER_WORD = 0.3;

const readingSecondsOf = (text: string) => Math.max(MINIMUM_READING_SECONDS, BASE_READING_SECONDS + text.split(/\s+/).length * READING_SECONDS_PER_WORD);

const isFocusBox = (target: Locator | FocusBox): target is FocusBox => typeof (target as FocusBox).width === "number";

const paddedBoxOf = async (target: Locator | FocusBox): Promise<FocusBox> => {
    const box = isFocusBox(target) ? target : await target.boundingBox();
    if (!box) {
        throw new Error(`The zoom target ${target} has no box on the page.`);
    }
    return {x: box.x - FOCUS_PADDING_PIXELS, y: box.y - FOCUS_PADDING_PIXELS, width: box.width + 2 * FOCUS_PADDING_PIXELS, height: box.height + 2 * FOCUS_PADDING_PIXELS};
};

export const createTutorialDirector = (performer: Performer, outputSecondsNow: () => number, viewport = DEMO_VIEWPORT): TutorialDirector => {
    const captions: {startSeconds: number; text: string}[] = [];
    const cameraMoves: CameraMove[] = [];
    const waitUntilLastCaptionIsRead = async () => {
        const lastCaption = captions[captions.length - 1];
        if (!lastCaption) {
            return;
        }
        const remainingSeconds = lastCaption.startSeconds + readingSecondsOf(lastCaption.text) - outputSecondsNow();
        if (remainingSeconds > 0) {
            await performer.pause(remainingSeconds * 1000);
        }
    };
    const caption = async (text: string) => {
        await waitUntilLastCaptionIsRead();
        captions.push({startSeconds: outputSecondsNow(), text});
    };
    const zoomTo = async (target: Locator | FocusBox, scale = DEFAULT_ZOOM_SCALE) => {
        cameraMoves.push({startSeconds: outputSecondsNow(), focus: await paddedBoxOf(target), scale});
    };
    const zoomOut = () => {
        cameraMoves.push({startSeconds: outputSecondsNow(), focus: null, scale: 1});
    };
    const timelineOf = (durationSeconds: number): TutorialTimeline => {
        const timedCaptions: TimelineCaption[] = captions.map((current, index) => ({
            startSeconds: current.startSeconds,
            endSeconds: captions[index + 1]?.startSeconds ?? durationSeconds,
            text: current.text
        }));
        return {durationSeconds, viewportWidth: viewport.width, viewportHeight: viewport.height, captions: timedCaptions, cameraMoves};
    };
    return {performer, caption, zoomTo, zoomOut, finish: waitUntilLastCaptionIsRead, timelineOf};
};
