import type {TaskDateUpdateRequest} from "@jinear-core/types";
import type {Page} from "playwright";
import type {DemoBrowser} from "../browser/demoBrowser";
import type {DemoPaths} from "../browser/demoPaths";
import type {ClipApi} from "./clipApi";
import type {Performer, Point} from "./performer";

export interface ClipContext {
    demo: DemoBrowser;
    paths: DemoPaths;
    api: ClipApi;
    state: Map<string, unknown>;
}

export interface ProductClip {
    name: string;
    startPoint: Point;
    open: (context: ClipContext) => Promise<void>;
    perform: (context: ClipContext, performer: Performer) => Promise<void>;
    resetState?: (context: ClipContext) => Promise<void>;
}

const OPENING_HOLD_MILLIS = 900;
const CLOSING_HOLD_MILLIS = 1_400;

const BOARD_DRAG_TASK_KEY = "onboarding";
const BOARD_DRAG_FROM_STATUS = "Started";
const BOARD_DRAG_TO_STATUS = "In review";

const boardDrag: ProductClip = {
    name: "board-drag",
    startPoint: {x: 1180, y: 700},
    open: ({demo, paths}) => demo.openApp(paths.team("product")),
    perform: async ({demo}, performer) => {
        const page = demo.page;
        const taskTitle = page.getByText(demo.seedResult.content.tasks.find((task) => task.key === BOARD_DRAG_TASK_KEY)?.title ?? "", {exact: true});
        const targetColumnTitle = page.getByText(BOARD_DRAG_TO_STATUS, {exact: true});
        await performer.pause(OPENING_HOLD_MILLIS);
        const targetBox = await targetColumnTitle.boundingBox();
        if (!targetBox) {
            throw new Error(`The ${BOARD_DRAG_TO_STATUS} column is not on the page.`);
        }
        await performer.drag(taskTitle, {x: targetBox.x + 60, y: targetBox.y + 90}, 1_100);
        await performer.moveTo({x: targetBox.x + 260, y: targetBox.y + 520});
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: async ({api, paths}) => {
        const task = await api.retrieveTask(paths.taskReference(BOARD_DRAG_TASK_KEY));
        await api.moveTaskToStatus(task.taskId, "product", BOARD_DRAG_FROM_STATUS);
    }
};

const SEARCH_QUERY = "streak";

const search: ProductClip = {
    name: "search",
    startPoint: {x: 700, y: 520},
    open: ({demo, paths}) => demo.openApp(paths.team("product")),
    perform: async ({demo}, performer) => {
        const page = demo.page;
        await performer.pause(OPENING_HOLD_MILLIS);
        await performer.click(page.getByText("Search", {exact: true}).first());
        await performer.pause(400);
        await performer.type(SEARCH_QUERY, 110);
        await performer.pause(1_200);
        await performer.moveToElement(page.getByText("protect a streak once a week").last());
        await performer.pause(1_600);
        await performer.press("Escape");
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const CALENDAR_DRAG_TASK_KEY = "allHands";
const CALENDAR_DRAG_DAY_COUNT = 2;
const ORIGINAL_DATES_STATE_KEY = "calendarDragOriginalDates";

const dayColumnWidthOf = async (page: Page) => {
    const firstDayBox = await page.getByText("07", {exact: true}).first().boundingBox();
    const secondDayBox = await page.getByText("08", {exact: true}).first().boundingBox();
    if (!firstDayBox || !secondDayBox) {
        throw new Error("The calendar has no day numbers on the page.");
    }
    return secondDayBox.x - firstDayBox.x;
};

const calendarDrag: ProductClip = {
    name: "calendar-drag",
    startPoint: {x: 1100, y: 760},
    open: async ({demo, paths, api, state}) => {
        const task = await api.retrieveTask(paths.taskReference(CALENDAR_DRAG_TASK_KEY));
        state.set(ORIGINAL_DATES_STATE_KEY, {
            taskId: task.taskId,
            dates: {assignedDate: task.assignedDate, dueDate: task.dueDate, hasPreciseAssignedDate: task.hasPreciseAssignedDate, hasPreciseDueDate: task.hasPreciseDueDate}
        });
        await demo.openApp(paths.calendar());
    },
    perform: async ({demo, paths}, performer) => {
        const page = demo.page;
        const taskTitle = demo.seedResult.content.tasks.find((task) => task.key === CALENDAR_DRAG_TASK_KEY)?.title ?? paths.taskReference(CALENDAR_DRAG_TASK_KEY);
        const taskBar = page.getByText(taskTitle, {exact: true}).first();
        await performer.pause(OPENING_HOLD_MILLIS);
        const taskBox = await taskBar.boundingBox();
        if (!taskBox) {
            throw new Error(`The calendar does not show ${taskTitle}.`);
        }
        const dayColumnWidth = await dayColumnWidthOf(page);
        const target = {x: taskBox.x + taskBox.width / 2 + dayColumnWidth * CALENDAR_DRAG_DAY_COUNT, y: taskBox.y + taskBox.height / 2};
        await performer.drag(taskBar, target, 1_200);
        await performer.moveTo({x: target.x + 120, y: target.y + 160});
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: async ({api, state}) => {
        const original = state.get(ORIGINAL_DATES_STATE_KEY) as {taskId: string; dates: TaskDateUpdateRequest} | undefined;
        if (original) {
            await api.updateTaskDates(original.taskId, original.dates);
            state.delete(ORIGINAL_DATES_STATE_KEY);
        }
    }
};

const SCRATCH_NOTE_STATE_KEY = "noteTaskLinkScratchNoteId";
const SCRATCH_NOTE_TITLE = "Widget review";
const SCRATCH_NOTE_HTML = "<p>What we agreed on in the review:</p><ul><li><p>The medium widget keeps four habits.</p></li><li><p>Dark mode uses tinted icons.</p></li></ul>";

const noteTaskLink: ProductClip = {
    name: "note-task-link",
    startPoint: {x: 1150, y: 640},
    open: async ({demo, api, state}) => {
        const noteId = await api.createNote("product", SCRATCH_NOTE_TITLE, SCRATCH_NOTE_HTML);
        state.set(SCRATCH_NOTE_STATE_KEY, noteId);
        await demo.openApp(`/${demo.seedResult.workspace.handle}/notebook/${demo.seedResult.content.notebooks.product}/note/${noteId}`);
    },
    perform: async ({demo}, performer) => {
        const page = demo.page;
        await performer.pause(OPENING_HOLD_MILLIS);
        await performer.click(page.getByText("Dark mode uses tinted icons.", {exact: true}));
        await performer.press("End");
        await performer.press("Enter");
        await performer.type("Follow up on ", 70);
        await performer.click(page.locator("[data-tooltip-top='Link a task']"));
        await performer.click(page.getByPlaceholder("Search task by title"));
        await performer.type("dark mode", 90);
        await performer.pause(1_300);
        await performer.click(page.getByText("Widget: dark mode and tinted icons").last());
        await performer.pause(500);
        await performer.moveTo({x: 1180, y: 700});
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: async ({api, state}) => {
        const noteId = state.get(SCRATCH_NOTE_STATE_KEY) as string | undefined;
        if (noteId) {
            await api.deleteNote(noteId);
            state.delete(SCRATCH_NOTE_STATE_KEY);
        }
    }
};

export const productClips: ProductClip[] = [boardDrag, search, calendarDrag, noteTaskLink];
