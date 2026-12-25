import type {Locator, Page} from "playwright";
import type {FocusBox} from "../video/tutorialTimeline";

const SPOTLIGHT_ELEMENT_ID = "jinear-tour-spotlight";
const SPOTLIGHT_PADDING_PIXELS = 6;
const SPOTLIGHT_FADE_MILLIS = 350;

interface SpotlightSettings {
    elementId: string;
    box: FocusBox;
    fadeMillis: number;
}

const showSpotlightInPage = ({elementId, box, fadeMillis}: SpotlightSettings) => {
    const existingSpotlight = document.getElementById(elementId);
    const spotlight = existingSpotlight ?? document.createElement("div");
    spotlight.id = elementId;
    spotlight.style.cssText = `position:fixed;left:${box.x}px;top:${box.y}px;width:${box.width}px;height:${box.height}px;`
        + "border-radius:10px;border:3px solid var(--c-accent, #d96a1a);box-sizing:border-box;pointer-events:none;z-index:2147483645;"
        + "box-shadow:0 0 0 9999px rgba(0,0,0,.28);"
        + `transition:left ${fadeMillis}ms ease,top ${fadeMillis}ms ease,width ${fadeMillis}ms ease,height ${fadeMillis}ms ease,opacity ${fadeMillis}ms ease;`
        + `opacity:${existingSpotlight ? 1 : 0};`;
    if (!existingSpotlight) {
        document.documentElement.appendChild(spotlight);
        spotlight.getBoundingClientRect();
        spotlight.style.opacity = "1";
    }
};

const hideSpotlightInPage = ({elementId, fadeMillis}: Omit<SpotlightSettings, "box">) => {
    const spotlight = document.getElementById(elementId);
    if (!spotlight) {
        return;
    }
    spotlight.id = "";
    spotlight.style.opacity = "0";
    setTimeout(() => spotlight.remove(), fadeMillis * 10);
};

const paddedBoxOf = async (locator: Locator): Promise<FocusBox> => {
    await locator.waitFor({state: "visible"});
    const box = await locator.boundingBox();
    if (!box) {
        throw new Error(`The element ${locator} has no box on the page.`);
    }
    return {
        x: box.x - SPOTLIGHT_PADDING_PIXELS,
        y: box.y - SPOTLIGHT_PADDING_PIXELS,
        width: box.width + 2 * SPOTLIGHT_PADDING_PIXELS,
        height: box.height + 2 * SPOTLIGHT_PADDING_PIXELS
    };
};

export const unionBoxOf = async (locators: Locator[]): Promise<FocusBox> => {
    const boxes = await Promise.all(locators.map(async (locator) => {
        await locator.waitFor({state: "visible"});
        const box = await locator.boundingBox();
        if (!box) {
            throw new Error(`The element ${locator} has no box on the page.`);
        }
        return box;
    }));
    const left = Math.min(...boxes.map((box) => box.x));
    const top = Math.min(...boxes.map((box) => box.y));
    const right = Math.max(...boxes.map((box) => box.x + box.width));
    const bottom = Math.max(...boxes.map((box) => box.y + box.height));
    return {x: left, y: top, width: right - left, height: bottom - top};
};

const isFocusBox = (target: Locator | FocusBox): target is FocusBox => typeof (target as FocusBox).width === "number";

export const showSpotlight = async (page: Page, target: Locator | FocusBox) => {
    const box = isFocusBox(target)
        ? {x: target.x - SPOTLIGHT_PADDING_PIXELS, y: target.y - SPOTLIGHT_PADDING_PIXELS, width: target.width + 2 * SPOTLIGHT_PADDING_PIXELS, height: target.height + 2 * SPOTLIGHT_PADDING_PIXELS}
        : await paddedBoxOf(target);
    await page.evaluate(showSpotlightInPage, {elementId: SPOTLIGHT_ELEMENT_ID, box, fadeMillis: SPOTLIGHT_FADE_MILLIS});
};

export const hideSpotlight = (page: Page) =>
    page.evaluate(hideSpotlightInPage, {elementId: SPOTLIGHT_ELEMENT_ID, fadeMillis: SPOTLIGHT_FADE_MILLIS});
