import type {Page} from "playwright";

export interface PointerSample {
    seconds: number;
    x: number;
    y: number;
}

export interface PointerTrack {
    durationSeconds: number;
    viewportWidth: number;
    viewportHeight: number;
    moves: PointerSample[];
    presses: PointerSample[];
}

export const trackPointer = (page: Page, outputSecondsNow: () => number, moves: PointerSample[], presses: PointerSample[]) => {
    const mouse = page.mouse;
    const originalMove = mouse.move.bind(mouse);
    const originalDown = mouse.down.bind(mouse);
    const originalDoubleClick = mouse.dblclick.bind(mouse);
    let lastPoint = {x: 0, y: 0};
    mouse.move = async (x, y, options) => {
        lastPoint = {x, y};
        moves.push({seconds: outputSecondsNow(), x, y});
        return originalMove(x, y, options);
    };
    mouse.down = async (options) => {
        presses.push({seconds: outputSecondsNow(), ...lastPoint});
        return originalDown(options);
    };
    mouse.dblclick = async (x, y, options) => {
        lastPoint = {x, y};
        presses.push({seconds: outputSecondsNow(), x, y});
        return originalDoubleClick(x, y, options);
    };
    return () => {
        mouse.move = originalMove;
        mouse.down = originalDown;
        mouse.dblclick = originalDoubleClick;
    };
};
