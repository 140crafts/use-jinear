import type {Locator, Page} from "playwright";
import type {DemoBrowser} from "../browser/demoBrowser";
import type {ScreenArea} from "../record/screenRecorder";

// jinear-app reads this key at boot. Keep the value in step with ThemePreferences in jinear-app/src/theme/themePreferences.ts.
const THEME_PREFERENCES_STORAGE_KEY = "THEME_PREFERENCES";
const SCENE_LABEL_ELEMENT_ID = "jinear-demo-scene-label";
const SCENE_LABEL_SIZE_SHARE = 1 / 20;
const SCENE_LABEL_INSET_SHARE = 1 / 24;
const RESTING_MOUSE_POINT = {x: 1, y: 1};

export interface AppearancePreferences {
    themeId: string;
    fontId: string;
    caretShape: "auto" | "bar" | "block" | "underscore";
    cursorId: string;
}

export interface NamedChoice {
    id: string;
    name: string;
}

export const DEFAULT_APPEARANCE: AppearancePreferences = {themeId: "jinear-classic-light", fontId: "inter", caretShape: "auto", cursorId: "system"};

export const openWithAppearance = async (demo: DemoBrowser, path: string, preferences: AppearancePreferences) => {
    if (!demo.page.url().startsWith(demo.appUrl)) {
        await demo.openApp(path);
    }
    await demo.page.evaluate(
        ({storageKey, value}) => localStorage.setItem(storageKey, value),
        {storageKey: THEME_PREFERENCES_STORAGE_KEY, value: JSON.stringify(preferences)}
    );
    await demo.openApp(path);
    await demo.page.mouse.move(RESTING_MOUSE_POINT.x, RESTING_MOUSE_POINT.y);
    await demo.page.evaluate(() => (document.activeElement as HTMLElement | null)?.blur());
};

export const boxOf = async (locator: Locator) => {
    const box = await locator.boundingBox();
    if (!box) {
        throw new Error(`The element ${locator} has no box on the page.`);
    }
    return box;
};

// An even size keeps the frame width even at any whole device scale factor, which H.264 needs.
export const evenSizeOf = (size: number) => Math.round(size / 2) * 2;

export const squareArea = (centerX: number, top: number, size: number): ScreenArea =>
    ({x: Math.round(centerX - evenSizeOf(size) / 2), y: Math.round(top), width: evenSizeOf(size), height: evenSizeOf(size)});

export const showSceneLabel = (page: Page, area: ScreenArea, text: string) => page.evaluate(({elementId, labelArea, labelText, sizeShare, insetShare}) => {
    const existingLabel = document.getElementById(elementId);
    const label = existingLabel ?? document.createElement("div");
    label.id = elementId;
    label.textContent = labelText;
    const fontSize = labelArea.width * sizeShare;
    const inset = labelArea.width * insetShare;
    label.style.cssText = `position:fixed;left:${labelArea.x + inset}px;top:${labelArea.y + labelArea.height - inset}px;transform:translateY(-100%);`
        + `padding:.32em .75em;border-radius:999px;font:600 ${fontSize}px/1.25 -apple-system,"SF Pro Text",Inter,sans-serif;letter-spacing:-.01em;`
        + "color:#fff;background:rgba(29,29,31,.78);pointer-events:none;z-index:2147483646;white-space:nowrap;";
    if (!existingLabel) {
        document.documentElement.appendChild(label);
    }
}, {elementId: SCENE_LABEL_ELEMENT_ID, labelArea: area, labelText: text, sizeShare: SCENE_LABEL_SIZE_SHARE, insetShare: SCENE_LABEL_INSET_SHARE});

export const hideSceneLabel = (page: Page) =>
    page.evaluate((elementId) => document.getElementById(elementId)?.remove(), SCENE_LABEL_ELEMENT_ID);
