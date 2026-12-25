import type {BrowserContext} from "playwright";

const CURSOR_ELEMENT_ID = "jinear-demo-cursor";

export const CURSOR_SVG = `<svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28">
<path d="M5 3 L5 22 L10 17.5 L13.5 25 L17 23.5 L13.6 16.2 L20.5 16.2 Z" fill="#111" stroke="#fff" stroke-width="1.6" stroke-linejoin="round"/>
</svg>`;

export const FINGER_SVG = `<svg overflow="visible" xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28">
<circle cx="5" cy="3" r="13" fill="#111" fill-opacity=".28" stroke="#fff" stroke-opacity=".9" stroke-width="2"/>
</svg>`;

interface CursorSettings {
    elementId: string;
    svg: string;
}

const installDemoCursor = ({elementId, svg}: CursorSettings) => {
    const install = () => {
        if (document.getElementById(elementId)) {
            return;
        }
        const cursor = document.createElement("div");
        cursor.id = elementId;
        cursor.innerHTML = svg;
        cursor.style.cssText = "position:fixed;left:0;top:0;width:28px;height:28px;margin:-3px 0 0 -5px;pointer-events:none;"
            + "z-index:2147483647;display:none;transform-origin:5px 3px;filter:drop-shadow(0 1px 2px rgba(0,0,0,.25));";
        document.documentElement.appendChild(cursor);
        const moveCursor = (event: MouseEvent) => {
            if (event.clientX === 0 && event.clientY === 0) {
                return;
            }
            cursor.style.display = "block";
            cursor.style.left = `${event.clientX}px`;
            cursor.style.top = `${event.clientY}px`;
        };
        const showRipple = (event: MouseEvent) => {
            const ripple = document.createElement("div");
            ripple.style.cssText = `position:fixed;left:${event.clientX - 18}px;top:${event.clientY - 18}px;width:36px;height:36px;`
                + "border-radius:50%;background:rgba(217,106,26,.3);border:2px solid rgba(217,106,26,.85);pointer-events:none;z-index:2147483646;";
            document.documentElement.appendChild(ripple);
            const rippleAnimation = ripple.animate(
                [{transform: "scale(.4)", opacity: 1}, {transform: "scale(1.6)", opacity: 0}],
                {duration: 550, easing: "cubic-bezier(.2,.7,.3,1)"}
            );
            rippleAnimation.onfinish = () => ripple.remove();
            cursor.animate([{transform: "scale(1)"}, {transform: "scale(.85)"}, {transform: "scale(1)"}], {duration: 260});
        };
        let dragImage: {element: HTMLElement; grabX: number; grabY: number} | null = null;
        const moveDragImage = (event: MouseEvent) => {
            if (dragImage && !(event.clientX === 0 && event.clientY === 0)) {
                dragImage.element.style.transform = `translate(${event.clientX - dragImage.grabX}px, ${event.clientY - dragImage.grabY}px)`;
            }
        };
        const showDragImage = (event: DragEvent) => {
            const target = event.target as HTMLElement;
            const source = (target.closest?.("[draggable='true']") as HTMLElement | null) ?? target;
            const sourceBox = source.getBoundingClientRect();
            const element = source.cloneNode(true) as HTMLElement;
            element.style.cssText += `;position:fixed;left:0;top:0;margin:0;width:${sourceBox.width}px;height:${sourceBox.height}px;`
                + "pointer-events:none;z-index:2147483645;opacity:.94;box-shadow:0 8px 24px rgba(0,0,0,.18);"
                + `background-color:${getComputedStyle(document.body).backgroundColor || "#fff"};`;
            dragImage = {element, grabX: event.clientX - sourceBox.left, grabY: event.clientY - sourceBox.top};
            moveDragImage(event);
            document.body.appendChild(element);
        };
        const removeDragImage = () => {
            dragImage?.element.remove();
            dragImage = null;
        };
        for (const eventName of ["mousemove", "mousedown", "mouseup", "dragover", "drag"]) {
            window.addEventListener(eventName, (event) => {
                moveCursor(event as MouseEvent);
                moveDragImage(event as MouseEvent);
            }, {capture: true, passive: true});
        }
        window.addEventListener("mousedown", showRipple, {capture: true, passive: true});
        window.addEventListener("dragstart", showDragImage, {capture: true, passive: true});
        window.addEventListener("drop", removeDragImage, {capture: true, passive: true});
        window.addEventListener("dragend", removeDragImage, {capture: true, passive: true});
    };
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", install);
    } else {
        install();
    }
};

// tsx adds __name() calls to named inner functions; the page has no __name, so the script brings its own.
export const pageScriptOf = <TArgument>(pageFunction: (argument: TArgument) => void, argument: TArgument) =>
    `(() => { const __name = (target) => target; (${pageFunction.toString()})(${JSON.stringify(argument)}); })();`;

export const addDemoCursor = (context: BrowserContext, svg = CURSOR_SVG) =>
    context.addInitScript({content: pageScriptOf(installDemoCursor, {elementId: CURSOR_ELEMENT_ID, svg})});
