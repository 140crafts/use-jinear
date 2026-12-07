import type {BrowserContext, Page} from "playwright";
import {CURSOR_SVG, pageScriptOf} from "../record/demoCursor";

const POINTER_ELEMENT_ID = "jinear-demo-mirrored-pointer";
const POINTER_POP_FUNCTION_NAME = "__jinearPopMirroredPointer";
const CURSOR_IMAGE_SIZE_PIXELS = 32;
const SYSTEM_CURSOR_HOTSPOT = {x: 5.7, y: 3.4};

interface MirroredPointerSettings {
    elementId: string;
    popFunctionName: string;
    sizePixels: number;
    systemCursorUrl: string;
    systemHotspotX: number;
    systemHotspotY: number;
}

// Screenshots leave out the real mouse cursor, so an image follows the mouse and shows the cursor that the CSS of the element under it asks for.
const installMirroredPointer = ({elementId, popFunctionName, sizePixels, systemCursorUrl, systemHotspotX, systemHotspotY}: MirroredPointerSettings) => {
    const install = () => {
        if (document.getElementById(elementId)) {
            return;
        }
        const pointer = document.createElement("img");
        pointer.id = elementId;
        pointer.style.cssText = `position:fixed;left:0;top:0;width:${sizePixels}px;height:${sizePixels}px;pointer-events:none;`
            + "z-index:2147483647;display:none;filter:drop-shadow(0 1px 1.5px rgba(0,0,0,.28));";
        document.documentElement.appendChild(pointer);
        let mousePosition: {x: number; y: number} | null = null;
        const renderPointer = () => {
            if (mousePosition) {
                const elementUnderMouse = document.elementFromPoint(mousePosition.x, mousePosition.y);
                const cursorValue = elementUnderMouse ? getComputedStyle(elementUnderMouse).cursor : "";
                const cursorImage = /url\("?([^")]+)"?\)\s+([\d.]+)\s+([\d.]+)/.exec(cursorValue);
                const imageUrl = cursorImage ? cursorImage[1] : systemCursorUrl;
                const hotspotX = cursorImage ? Number(cursorImage[2]) : systemHotspotX;
                const hotspotY = cursorImage ? Number(cursorImage[3]) : systemHotspotY;
                if (pointer.getAttribute("src") !== imageUrl) {
                    pointer.setAttribute("src", imageUrl);
                }
                pointer.style.display = "block";
                pointer.style.left = `${mousePosition.x - hotspotX}px`;
                pointer.style.top = `${mousePosition.y - hotspotY}px`;
                pointer.style.transformOrigin = `${hotspotX}px ${hotspotY}px`;
            }
            requestAnimationFrame(renderPointer);
        };
        requestAnimationFrame(renderPointer);
        window.addEventListener("mousemove", (event) => {
            if (!(event.clientX === 0 && event.clientY === 0)) {
                mousePosition = {x: event.clientX, y: event.clientY};
            }
        }, {capture: true, passive: true});
        Object.assign(window, {
            [popFunctionName]: () => pointer.animate(
                [{transform: "scale(.35)"}, {transform: "scale(1.18)"}, {transform: "scale(1)"}],
                {duration: 320, easing: "cubic-bezier(.2,.7,.3,1)"}
            )
        });
    };
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", install);
    } else {
        install();
    }
};

export const addMirroredPointer = (context: BrowserContext) => context.addInitScript({
    content: pageScriptOf(installMirroredPointer, {
        elementId: POINTER_ELEMENT_ID,
        popFunctionName: POINTER_POP_FUNCTION_NAME,
        sizePixels: CURSOR_IMAGE_SIZE_PIXELS,
        systemCursorUrl: `data:image/svg+xml,${encodeURIComponent(CURSOR_SVG)}`,
        systemHotspotX: SYSTEM_CURSOR_HOTSPOT.x,
        systemHotspotY: SYSTEM_CURSOR_HOTSPOT.y
    })
});

export const popMirroredPointer = (page: Page) =>
    page.evaluate((popFunctionName) => (window as unknown as Record<string, () => void>)[popFunctionName]?.(), POINTER_POP_FUNCTION_NAME);

export const preloadImages = (page: Page, imageUrls: string[]) =>
    page.evaluate((urls) => Promise.all(urls.map((url) => {
        const image = new Image();
        image.src = url;
        return image.decode();
    })).then(() => undefined), imageUrls);
