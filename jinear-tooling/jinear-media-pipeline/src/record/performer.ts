import type {Locator, Page} from "playwright";

export interface Point {
    x: number;
    y: number;
}

export interface Performer {
    playbackRate: number;
    pause: (outputMillis: number) => Promise<void>;
    moveTo: (target: Point, outputMillis?: number) => Promise<void>;
    moveToElement: (locator: Locator, offset?: Partial<Point>) => Promise<Point>;
    click: (locator: Locator, offset?: Partial<Point>) => Promise<void>;
    rightClick: (locator: Locator, offset?: Partial<Point>) => Promise<void>;
    doubleClick: (locator: Locator, offset?: Partial<Point>) => Promise<void>;
    drag: (from: Locator, to: Locator | Point, outputMillis?: number) => Promise<void>;
    scrollBy: (deltaY: number, outputMillis?: number) => Promise<void>;
    type: (text: string, outputMillisPerCharacter?: number) => Promise<void>;
    press: (key: string) => Promise<void>;
}

const MOVE_STEP_OUTPUT_MILLIS = 16;
const PRESS_HOLD_OUTPUT_MILLIS = 90;
const AFTER_CLICK_OUTPUT_MILLIS = 250;
const DRAG_PICKUP_OUTPUT_MILLIS = 220;
const DRAG_PICKUP_NUDGE_PIXELS = 8;
const DEFAULT_TYPING_OUTPUT_MILLIS_PER_CHARACTER = 65;
const ELEMENT_WAIT_TIMEOUT_MILLIS = 15_000;

const sleep = (millis: number) => new Promise<void>((resolve) => setTimeout(resolve, Math.max(0, millis)));

const easeInOutCubic = (progress: number) => progress < 0.5 ? 4 * progress ** 3 : 1 - (-2 * progress + 2) ** 3 / 2;

const typingRhythmOf = (characterIndex: number) => 0.6 + ((characterIndex * 37) % 11) / 12;

const distanceBetween = (from: Point, to: Point) => Math.hypot(to.x - from.x, to.y - from.y);

const naturalMoveOutputMillisOf = (distance: number) => Math.min(1_100, Math.max(380, 300 + distance * 0.45));

const naturalScrollOutputMillisOf = (distance: number) => Math.min(1_600, Math.max(500, 350 + Math.abs(distance) * 1.2));

const curvedPointOf = (from: Point, to: Point, progress: number): Point => {
    const bend = distanceBetween(from, to) * 0.08;
    const controlPoint = {x: (from.x + to.x) / 2 - ((to.y - from.y) / (distanceBetween(from, to) || 1)) * bend, y: (from.y + to.y) / 2 + ((to.x - from.x) / (distanceBetween(from, to) || 1)) * bend};
    const inverse = 1 - progress;
    return {
        x: inverse * inverse * from.x + 2 * inverse * progress * controlPoint.x + progress * progress * to.x,
        y: inverse * inverse * from.y + 2 * inverse * progress * controlPoint.y + progress * progress * to.y
    };
};

const centerOf = async (locator: Locator, offset: Partial<Point> = {}): Promise<Point> => {
    await locator.waitFor({state: "visible", timeout: ELEMENT_WAIT_TIMEOUT_MILLIS});
    await locator.scrollIntoViewIfNeeded();
    const box = await locator.boundingBox();
    if (!box) {
        throw new Error(`The element ${locator} has no box on the page.`);
    }
    return {x: box.x + (offset.x ?? box.width / 2), y: box.y + (offset.y ?? box.height / 2)};
};

const isLocator = (target: Locator | Point): target is Locator => typeof (target as Locator).boundingBox === "function";

export const createPerformer = (page: Page, playbackRate: number, startPoint: Point): Performer => {
    let current = startPoint;
    const realMillisOf = (outputMillis: number) => outputMillis / playbackRate;
    const pause = (outputMillis: number) => sleep(realMillisOf(outputMillis));
    const moveTo = async (target: Point, outputMillis = naturalMoveOutputMillisOf(distanceBetween(current, target))) => {
        const from = current;
        const stepCount = Math.max(1, Math.round(outputMillis / MOVE_STEP_OUTPUT_MILLIS));
        const startedAt = performance.now();
        for (let step = 1; step <= stepCount; step += 1) {
            const point = curvedPointOf(from, target, easeInOutCubic(step / stepCount));
            await page.mouse.move(point.x, point.y);
            await sleep(startedAt + realMillisOf(step * MOVE_STEP_OUTPUT_MILLIS) - performance.now());
        }
        current = target;
    };
    const moveToElement = async (locator: Locator, offset?: Partial<Point>) => {
        const target = await centerOf(locator, offset);
        await moveTo(target);
        return target;
    };
    const click = async (locator: Locator, offset?: Partial<Point>) => {
        await moveToElement(locator, offset);
        await pause(120);
        await page.mouse.down();
        await pause(PRESS_HOLD_OUTPUT_MILLIS);
        await page.mouse.up();
        await pause(AFTER_CLICK_OUTPUT_MILLIS);
    };
    const rightClick = async (locator: Locator, offset?: Partial<Point>) => {
        const target = await moveToElement(locator, offset);
        await pause(120);
        await page.mouse.click(target.x, target.y, {button: "right"});
        await pause(AFTER_CLICK_OUTPUT_MILLIS);
    };
    const doubleClick = async (locator: Locator, offset?: Partial<Point>) => {
        const target = await moveToElement(locator, offset);
        await pause(120);
        await page.mouse.dblclick(target.x, target.y);
        await pause(AFTER_CLICK_OUTPUT_MILLIS);
    };
    const drag = async (from: Locator, to: Locator | Point, outputMillis?: number) => {
        const start = await moveToElement(from);
        await pause(150);
        await page.mouse.down();
        await pause(DRAG_PICKUP_OUTPUT_MILLIS);
        await moveTo({x: start.x + DRAG_PICKUP_NUDGE_PIXELS, y: start.y + DRAG_PICKUP_NUDGE_PIXELS / 2}, 120);
        const target = isLocator(to) ? await centerOf(to) : to;
        await moveTo(target, outputMillis);
        await pause(300);
        await page.mouse.up();
        await pause(AFTER_CLICK_OUTPUT_MILLIS);
    };
    const scrollBy = async (deltaY: number, outputMillis = naturalScrollOutputMillisOf(deltaY)) => {
        const stepCount = Math.max(1, Math.round(outputMillis / MOVE_STEP_OUTPUT_MILLIS));
        const startedAt = performance.now();
        let scrolledPixels = 0;
        for (let step = 1; step <= stepCount; step += 1) {
            const targetPixels = Math.round(deltaY * easeInOutCubic(step / stepCount));
            if (targetPixels !== scrolledPixels) {
                await page.mouse.wheel(0, targetPixels - scrolledPixels);
                scrolledPixels = targetPixels;
            }
            await sleep(startedAt + realMillisOf(step * MOVE_STEP_OUTPUT_MILLIS) - performance.now());
        }
    };
    const type = async (text: string, outputMillisPerCharacter = DEFAULT_TYPING_OUTPUT_MILLIS_PER_CHARACTER) => {
        for (const [index, character] of [...text].entries()) {
            await page.keyboard.type(character);
            await pause(outputMillisPerCharacter * typingRhythmOf(index));
        }
    };
    const press = async (key: string) => {
        await page.keyboard.press(key);
        await pause(AFTER_CLICK_OUTPUT_MILLIS);
    };
    return {playbackRate, pause, moveTo, moveToElement, click, rightClick, doubleClick, drag, scrollBy, type, press};
};
