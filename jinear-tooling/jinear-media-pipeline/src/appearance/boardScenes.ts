import {join} from "node:path";
import type {DemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import type {Point} from "../record/performer";
import {recordScene} from "../record/recordScene";
import type {RecordedScene} from "../record/videoEncoding";
import type {ScreenArea} from "../record/screenRecorder";
import {
    boxOf,
    DEFAULT_APPEARANCE,
    evenSizeOf,
    hideSceneLabel,
    type NamedChoice,
    openWithAppearance,
    showSceneLabel,
    squareArea
} from "./appearancePage";
import {popMirroredPointer, preloadImages} from "./mirroredPointer";

const BOARD_PROJECT_USERNAME = "product";
const BOARD_CARD_TASK_KEY = "appleHealth";
const CARD_AREA_SIDE_MARGIN = 5;
const CARD_AREA_TOP_ABOVE_CARD = 42;
const NEW_TASK_BUTTON_LABEL = "New Task";
const SIDEBAR_AREA_LEFT = 4;
const SIDEBAR_AREA_TOP_ABOVE_NEW_TASK_BUTTON = 40;
const SIDEBAR_AREA_RIGHT_OF_NEW_TASK_BUTTON = 6;
const SYSTEM_CURSOR_ID = "system";
const CURSOR_IMAGE_KINDS = ["default", "pointer", "grab", "grabbing"];
const CURSOR_SWAP_HOLD_MILLIS = 260;
const CURSOR_REST_MILLIS = 420;
const CURSOR_MOVE_MILLIS = 640;

export const THEME_CHOICES: NamedChoice[] = [
    {id: "jinear-classic-light", name: "Jinear Classic Light"},
    {id: "dracula", name: "Dracula"},
    {id: "vscode-solarized-light", name: "Solarized Light"},
    {id: "nord", name: "Nord"},
    {id: "catppuccin-latte", name: "Catppuccin Latte"},
    {id: "tokyo-night", name: "Tokyo Night"}
];

export const CURSOR_CHOICES: NamedChoice[] = [
    {id: SYSTEM_CURSOR_ID, name: "System"},
    {id: "pati", name: "Cat paw"},
    {id: "dog", name: "Dog paw"},
    {id: "duck", name: "Duck"},
    {id: "wand", name: "Magic wand"},
    {id: "pixel", name: "Pixel"},
    {id: "mitten", name: "Mitten"}
];

// Each cursor moves to its own spot, given as a share of the card box. The spots keep off the chips and labels,
// which open tooltips. The last spot is the start, so the clip loops.
const CURSOR_SPOTS_ON_CARD: Point[] = [
    {x: 0.32, y: 0.18},
    {x: 0.9, y: 0.52},
    {x: 0.55, y: -0.22},
    {x: 0.88, y: 0.3},
    {x: 0.25, y: 0.28},
    {x: 0.12, y: -0.2},
    {x: 0.8, y: -0.22}
];
const START_SPOT_ON_CARD: Point = {x: 0.8, y: -0.22};

export interface BoardStills {
    card: string[];
    cardLabeled: string[];
    sidebar: string[];
}

interface BoardCardBox {
    x: number;
    y: number;
    width: number;
    height: number;
}

const boardPathOf = (demo: DemoBrowser) => demoPathsOf(demo.seedResult).project(BOARD_PROJECT_USERNAME);

const boardCardBoxOf = (demo: DemoBrowser): Promise<BoardCardBox> => {
    const taskTitle = demo.seedResult.content.tasks.find((task) => task.key === BOARD_CARD_TASK_KEY)?.title ?? "";
    const card = demo.page.getByText(taskTitle, {exact: true}).first().locator("xpath=ancestor::*[@draggable='true' or @data-rfd-draggable-id][1]");
    return boxOf(card);
};

// The area ends just under the card, so the title of the next card stays out of the clip.
export const cardAreaOf = (cardBox: BoardCardBox): ScreenArea =>
    squareArea(cardBox.x + cardBox.width / 2, cardBox.y - CARD_AREA_TOP_ABOVE_CARD, cardBox.width + 2 * CARD_AREA_SIDE_MARGIN);

const sidebarAreaOf = async (demo: DemoBrowser): Promise<ScreenArea> => {
    const newTaskButton = await boxOf(demo.page.getByText(NEW_TASK_BUTTON_LABEL, {exact: true}).first().locator("xpath=ancestor::button[1]"));
    const size = evenSizeOf(newTaskButton.x + newTaskButton.width + SIDEBAR_AREA_RIGHT_OF_NEW_TASK_BUTTON - SIDEBAR_AREA_LEFT);
    return {x: SIDEBAR_AREA_LEFT, y: Math.round(newTaskButton.y - SIDEBAR_AREA_TOP_ABOVE_NEW_TASK_BUTTON), width: size, height: size};
};

const pointOnCard = (cardBox: BoardCardBox, spot: Point): Point =>
    ({x: cardBox.x + cardBox.width * spot.x, y: cardBox.y + cardBox.height * spot.y});

export const captureThemeStills = async (demo: DemoBrowser, stillsFolder: string): Promise<BoardStills> => {
    const stills: BoardStills = {card: [], cardLabeled: [], sidebar: []};
    for (const theme of THEME_CHOICES) {
        console.log(`  Theme ${theme.name}.`);
        await openWithAppearance(demo, boardPathOf(demo), {...DEFAULT_APPEARANCE, themeId: theme.id});
        const cardBox = await boardCardBoxOf(demo);
        const cardArea = cardAreaOf(cardBox);
        const cardStill = join(stillsFolder, `theme-${theme.id}-card.png`);
        const sidebarStill = join(stillsFolder, `theme-${theme.id}-sidebar.png`);
        const labeledStill = join(stillsFolder, `theme-${theme.id}-card-labeled.png`);
        await demo.page.screenshot({path: cardStill, clip: cardArea});
        await demo.page.screenshot({path: sidebarStill, clip: await sidebarAreaOf(demo)});
        await showSceneLabel(demo.page, cardArea, theme.name);
        await demo.page.screenshot({path: labeledStill, clip: cardArea});
        await hideSceneLabel(demo.page);
        stills.card.push(cardStill);
        stills.sidebar.push(sidebarStill);
        stills.cardLabeled.push(labeledStill);
    }
    return stills;
};

const switchCursor = (demo: DemoBrowser, cursorId: string) => demo.page.evaluate(({nextCursorId, systemCursorId}) => {
    if (nextCursorId === systemCursorId) {
        document.documentElement.removeAttribute("data-cursor");
    } else {
        document.documentElement.setAttribute("data-cursor", nextCursorId);
    }
}, {nextCursorId: cursorId, systemCursorId: SYSTEM_CURSOR_ID});

const cursorImageUrlsOf = (demo: DemoBrowser) => CURSOR_CHOICES
    .filter((cursor) => cursor.id !== SYSTEM_CURSOR_ID)
    .flatMap((cursor) => CURSOR_IMAGE_KINDS.map((kind) => `${demo.appUrl}/cursors/${cursor.id}-cursor-${kind}.svg`));

export const recordPointerScene = async (demo: DemoBrowser, sceneName: string, labeled: boolean): Promise<RecordedScene> => {
    await openWithAppearance(demo, boardPathOf(demo), DEFAULT_APPEARANCE);
    await preloadImages(demo.page, cursorImageUrlsOf(demo));
    const cardBox = await boardCardBoxOf(demo);
    const area = cardAreaOf(cardBox);
    const startPoint = pointOnCard(cardBox, START_SPOT_ON_CARD);
    if (labeled) {
        await showSceneLabel(demo.page, area, CURSOR_CHOICES[0].name);
    }
    try {
        return await recordScene(demo.page, sceneName, startPoint, async (performer) => {
            for (const [index, cursor] of CURSOR_CHOICES.entries()) {
                if (index > 0) {
                    await switchCursor(demo, cursor.id);
                    await popMirroredPointer(demo.page);
                    if (labeled) {
                        await showSceneLabel(demo.page, area, cursor.name);
                    }
                }
                await performer.pause(CURSOR_SWAP_HOLD_MILLIS);
                await performer.moveTo(pointOnCard(cardBox, CURSOR_SPOTS_ON_CARD[index]), CURSOR_MOVE_MILLIS);
                await performer.pause(CURSOR_REST_MILLIS);
            }
            await switchCursor(demo, SYSTEM_CURSOR_ID);
            await popMirroredPointer(demo.page);
            if (labeled) {
                await showSceneLabel(demo.page, area, CURSOR_CHOICES[0].name);
            }
            await performer.pause(CURSOR_SWAP_HOLD_MILLIS + CURSOR_REST_MILLIS);
        }, area);
    } finally {
        await hideSceneLabel(demo.page);
        await switchCursor(demo, SYSTEM_CURSOR_ID);
    }
};
