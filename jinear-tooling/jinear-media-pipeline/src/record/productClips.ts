import type {TaskDateUpdateRequest} from "@jinear-core/types";
import {join} from "node:path";
import type {Locator, Page} from "playwright";
import {type DemoBrowser, demoLoginOf} from "../browser/demoBrowser";
import type {DemoPaths} from "../browser/demoPaths";
import {OUT_FOLDER} from "../pipelineEnvironment";
import type {PersonRole} from "../seed/scenario";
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

const TASK_OPEN_TASK_KEY = "widgets";
const TASK_OPEN_PROJECT_USERNAME = "product";
const TASK_OPEN_CHECKLIST_TITLE = "Widget sizes";
const TASK_OPEN_CHECKLIST_ITEM_LABEL = "Large widget";
const TASK_OPEN_CHECKLIST_TOP_PIXELS = 120;
const TASK_OPEN_OPENING_HOLD_MILLIS = 600;
const TASK_OPEN_CLOSING_HOLD_MILLIS = 900;
const TASK_OPEN_DRAGGED_TASK_KEY = "onboarding";
const TASK_OPEN_DRAG_FROM_STATUS = "Started";
const TASK_OPEN_DRAG_TO_STATUS = "In review";
const PROJECT_DISPLAY_FORMAT_STORAGE_KEY = `df-${TASK_OPEN_PROJECT_USERNAME}`;
const SCROLLED_SECTION_TOP_PIXELS = 140;
const TASK_MODAL_SCROLL_POINT = {x: 720, y: 560};

const modalCloseButtonOf = (modalTitle: Locator) => modalTitle.locator("xpath=preceding-sibling::div[1]//button");

const seededTaskTitleOf = (context: ClipContext, taskKey: string) =>
    context.demo.seedResult.content.tasks.find((task) => task.key === taskKey)?.title ?? context.paths.taskReference(taskKey);

const boxOf = async (locator: Locator) => {
    const box = await locator.boundingBox();
    if (!box) {
        throw new Error(`The element ${locator} has no box on the page.`);
    }
    return box;
};

const scrollDistanceToSectionTopOf = async (locator: Locator, topPixels = SCROLLED_SECTION_TOP_PIXELS) => {
    const box = await boxOf(locator);
    return box.y - topPixels;
};

const checklistItemOf = async ({api, paths}: ClipContext, taskKey: string, label: string) => {
    const task = await api.retrieveTask(paths.taskReference(taskKey));
    const checklistItems = (task.checklists ?? []).flatMap((checklist) => checklist.checklistItems);
    const checklistItem = checklistItems.find((candidate) => candidate.label === label);
    if (!checklistItem) {
        throw new Error(`The task ${taskKey} has no checklist item ${label}.`);
    }
    return checklistItem;
};

const forgetStoredValue = async ({demo}: ClipContext, storageKey: string) => {
    if (demo.page.url().startsWith(demo.appUrl)) {
        await demo.page.evaluate((key) => localStorage.removeItem(key), storageKey);
    }
};

const dragTaskCardToStatusColumn = async (page: Page, performer: Performer, taskTitle: string, statusName: string) => {
    const columnTitleBox = await boxOf(page.getByText(statusName, {exact: true}));
    await performer.drag(page.getByText(taskTitle, {exact: true}), {x: columnTitleBox.x + 60, y: columnTitleBox.y + 90}, 800);
};

const taskOpen: ProductClip = {
    name: "task-open",
    startPoint: {x: 1150, y: 520},
    open: ({demo, paths}) => demo.openApp(paths.project(TASK_OPEN_PROJECT_USERNAME)),
    perform: async (context, performer) => {
        const page = context.demo.page;
        const taskTitle = seededTaskTitleOf(context, TASK_OPEN_TASK_KEY);
        const draggedTaskTitle = seededTaskTitleOf(context, TASK_OPEN_DRAGGED_TASK_KEY);
        const modalTitle = page.locator("h3", {hasText: taskTitle});
        await performer.pause(TASK_OPEN_OPENING_HOLD_MILLIS);
        await dragTaskCardToStatusColumn(page, performer, draggedTaskTitle, TASK_OPEN_DRAG_TO_STATUS);
        await performer.click(page.getByText(taskTitle, {exact: true}).first());
        await modalTitle.waitFor({state: "visible"});
        await performer.moveTo(TASK_MODAL_SCROLL_POINT);
        await performer.scrollBy(await scrollDistanceToSectionTopOf(page.locator(`input[value='${TASK_OPEN_CHECKLIST_TITLE}']`), TASK_OPEN_CHECKLIST_TOP_PIXELS));
        await performer.click(page.locator(`button:has(+ input[value='${TASK_OPEN_CHECKLIST_ITEM_LABEL}'])`));
        await performer.moveTo(TASK_MODAL_SCROLL_POINT);
        await performer.pause(1_200);
        await performer.click(modalCloseButtonOf(modalTitle));
        await performer.moveTo({x: 1150, y: 520});
        await performer.pause(TASK_OPEN_CLOSING_HOLD_MILLIS);
    },
    resetState: async (context) => {
        const checklistItem = await checklistItemOf(context, TASK_OPEN_TASK_KEY, TASK_OPEN_CHECKLIST_ITEM_LABEL);
        if (checklistItem.isChecked) {
            await context.api.setChecklistItemChecked(checklistItem.checklistItemId, false);
        }
        const draggedTask = await context.api.retrieveTask(context.paths.taskReference(TASK_OPEN_DRAGGED_TASK_KEY));
        await context.api.moveTaskToStatus(draggedTask.taskId, TASK_OPEN_PROJECT_USERNAME, TASK_OPEN_DRAG_FROM_STATUS);
        await forgetStoredValue(context, PROJECT_DISPLAY_FORMAT_STORAGE_KEY);
    }
};

const BOARD_DRAG_PROJECT_USERNAME = "product";
const BOARD_DRAG_BOARD_KEY = "sprint25";
const BOARD_DRAG_BOARD_TITLE = "Sprint 25";
const BOARD_DRAG_TASK_KEY = "csvExport";
const BOARD_DRAG_DROP_ON_TASK_KEY = "widgetDarkMode";
const BOARD_DRAG_REST_POINT = {x: 1180, y: 700};
const ORIGINAL_BOARD_ENTRY_ORDER_STATE_KEY = "boardDragOriginalEntryOrder";

interface BoardEntryOrder {
    taskBoardEntryId: string;
    order: number;
}

const taskBoardViewStorageKeyOf = ({demo}: ClipContext, projectUsername: string) => {
    const project = demo.seedResult.projects.find((candidate) => candidate.username === projectUsername);
    if (!project) {
        throw new Error(`The seed result has no project ${projectUsername}.`);
    }
    return `task-board-view-of-project-${project.projectId}`;
};

const taskBoardEntryOf = async ({api, demo, paths}: ClipContext, boardKey: string, taskKey: string) => {
    const taskBoardId = demo.seedResult.content.boards[boardKey];
    if (!taskBoardId) {
        throw new Error(`The seed result has no board ${boardKey}.`);
    }
    const task = await api.retrieveTask(paths.taskReference(taskKey));
    const entries = await api.retrieveTaskBoardEntries(taskBoardId);
    const entry = entries.find((candidate) => candidate.taskId === task.taskId);
    if (!entry) {
        throw new Error(`The board ${boardKey} has no task ${taskKey}.`);
    }
    return entry;
};

const boardDrag: ProductClip = {
    name: "board-drag",
    startPoint: BOARD_DRAG_REST_POINT,
    open: async (context) => {
        const entry = await taskBoardEntryOf(context, BOARD_DRAG_BOARD_KEY, BOARD_DRAG_TASK_KEY);
        const originalEntryOrder: BoardEntryOrder = {taskBoardEntryId: entry.taskBoardEntryId, order: entry.order};
        context.state.set(ORIGINAL_BOARD_ENTRY_ORDER_STATE_KEY, originalEntryOrder);
        await context.demo.openApp(context.paths.projectBoards(BOARD_DRAG_PROJECT_USERNAME));
    },
    perform: async (context, performer) => {
        const page = context.demo.page;
        const board = page.locator("section", {has: page.getByRole("heading", {name: BOARD_DRAG_BOARD_TITLE, exact: true})});
        const draggedTaskTitle = board.getByText(seededTaskTitleOf(context, BOARD_DRAG_TASK_KEY), {exact: true});
        const dropOnTaskTitle = board.getByText(seededTaskTitleOf(context, BOARD_DRAG_DROP_ON_TASK_KEY), {exact: true});
        await performer.pause(OPENING_HOLD_MILLIS);
        await performer.drag(draggedTaskTitle, dropOnTaskTitle, 900);
        await performer.click(page.getByRole("button", {name: "Active", exact: true}));
        await performer.pause(900);
        await performer.click(page.getByRole("button", {name: "Status", exact: true}));
        await performer.moveTo(BOARD_DRAG_REST_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: async (context) => {
        const originalEntryOrder = context.state.get(ORIGINAL_BOARD_ENTRY_ORDER_STATE_KEY) as BoardEntryOrder | undefined;
        if (originalEntryOrder) {
            await context.api.changeTaskBoardEntryOrder(originalEntryOrder.taskBoardEntryId, originalEntryOrder.order);
            context.state.delete(ORIGINAL_BOARD_ENTRY_ORDER_STATE_KEY);
        }
        await forgetStoredValue(context, taskBoardViewStorageKeyOf(context, BOARD_DRAG_PROJECT_USERNAME));
    }
};

const SEARCH_QUERY = "streak";

const search: ProductClip = {
    name: "search",
    startPoint: {x: 700, y: 520},
    open: ({demo, paths}) => demo.openApp(paths.project("product")),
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
const CALENDAR_DRAG_REST_POINT = {x: 1100, y: 760};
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
    startPoint: CALENDAR_DRAG_REST_POINT,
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
        await performer.moveTo(CALENDAR_DRAG_REST_POINT);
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

export const NOTE_EDIT_NOTEBOOK_KEY = "product";
export const NOTE_EDIT_NOTE_KEY = "releasePlan";
const NOTE_EDIT_SECTION_TITLE = "Not in this release";
const NOTE_EDIT_SECTION_TOP_PIXELS = 380;
export const NOTE_EDIT_ANCHOR_TEXT = "A feed of friends' streaks: cancelled after the interviews.";
export const NOTE_EDIT_ADDED_TEXT = "Widget dark mode: moves to 2.4.1, see ";
const NOTE_EDIT_POINTER_REST_POINT = {x: 1150, y: 700};
const NOTE_EDIT_TASK_QUERY = "dark mode";
const NOTE_EDIT_TASK_KEY = "widgetDarkMode";
const NOTE_SYNC_TIMEOUT_MILLIS = 15_000;

const noteHistoryButtonOf = (page: Page) => page.locator("[data-tooltip-left='Version history']");

const versionBeforeCurrentOf = (page: Page) =>
    page.getByRole("button", {name: /Current/}).locator("xpath=following-sibling::button[1]");

const restoreButtonOf = (page: Page) => page.getByRole("button", {name: "Restore", exact: true});

const waitForSyncedNote = (page: Page) => page.getByText("Synced", {exact: true}).waitFor({state: "visible", timeout: NOTE_SYNC_TIMEOUT_MILLIS});

const restoreVersionBeforeCurrentQuietly = async (page: Page) => {
    await noteHistoryButtonOf(page).click();
    await versionBeforeCurrentOf(page).click();
    await restoreButtonOf(page).first().click();
    await restoreButtonOf(page).last().click();
    await waitForSyncedNote(page);
};

const noteEdit: ProductClip = {
    name: "note-edit",
    startPoint: NOTE_EDIT_POINTER_REST_POINT,
    open: ({demo, paths}) => demo.openApp(paths.note(NOTE_EDIT_NOTEBOOK_KEY, NOTE_EDIT_NOTE_KEY)),
    perform: async (context, performer) => {
        const page = context.demo.page;
        const linkedTaskTitle = seededTaskTitleOf(context, NOTE_EDIT_TASK_KEY);
        await performer.pause(OPENING_HOLD_MILLIS);
        const sectionScrollDistance = await scrollDistanceToSectionTopOf(page.getByText(NOTE_EDIT_SECTION_TITLE, {exact: true}), NOTE_EDIT_SECTION_TOP_PIXELS);
        await performer.scrollBy(sectionScrollDistance);
        await performer.click(page.getByText(NOTE_EDIT_ANCHOR_TEXT, {exact: true}));
        await performer.press("End");
        await performer.press("Enter");
        await performer.type(NOTE_EDIT_ADDED_TEXT, 55);
        await performer.click(page.locator("[data-tooltip-top='Link a task']"));
        await performer.click(page.getByPlaceholder("Search task by title"));
        await performer.type(NOTE_EDIT_TASK_QUERY, 80);
        await performer.pause(900);
        await performer.click(page.getByText(linkedTaskTitle).last());
        await performer.moveTo(NOTE_EDIT_POINTER_REST_POINT);
        await performer.pause(900);
        await waitForSyncedNote(page);
        await performer.click(noteHistoryButtonOf(page));
        await performer.pause(1_300);
        await performer.click(versionBeforeCurrentOf(page));
        await performer.pause(1_300);
        await performer.click(restoreButtonOf(page).first());
        await performer.pause(300);
        await performer.click(restoreButtonOf(page).last());
        await performer.moveTo(NOTE_EDIT_POINTER_REST_POINT);
        await performer.pause(600);
        await performer.scrollBy(-sectionScrollDistance);
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: async ({demo, paths}) => {
        await demo.openApp(paths.note(NOTE_EDIT_NOTEBOOK_KEY, NOTE_EDIT_NOTE_KEY));
        const addedTextCount = await demo.page.getByText(NOTE_EDIT_ADDED_TEXT.trim(), {exact: false}).count();
        if (addedTextCount > 0) {
            await restoreVersionBeforeCurrentQuietly(demo.page);
        }
    }
};

const FILES_UPLOAD_FOLDER_NAME = "Releases";
const FILES_UPLOAD_FILE_NAME = "app-store-screenshots-draft.png";
const FILES_UPLOAD_ACCESS_ROLES: PersonRole[] = ["productLead", "marketingLead"];
const ACCESS_MODAL_SCROLL_POINT = {x: 720, y: 420};
const ACCESS_MODAL_MEMBER_LIST_TOP_PIXELS = 110;

const filesUpload: ProductClip = {
    name: "files-upload",
    startPoint: {x: 1150, y: 640},
    open: ({demo, paths}) => demo.openApp(paths.files()),
    perform: async (context, performer) => {
        const page = context.demo.page;
        const uploadedFileRow = page.locator("tr", {hasText: FILES_UPLOAD_FILE_NAME});
        await performer.pause(OPENING_HOLD_MILLIS);
        await performer.doubleClick(page.getByText(FILES_UPLOAD_FOLDER_NAME, {exact: true}).first());
        await performer.pause(900);
        const fileChooser = page.waitForEvent("filechooser");
        await performer.click(page.getByRole("button", {name: "Upload", exact: true}));
        await (await fileChooser).setFiles(join(OUT_FOLDER, "demo-files", FILES_UPLOAD_FILE_NAME));
        await uploadedFileRow.waitFor({state: "visible"});
        await performer.pause(900);
        await performer.click(page.getByRole("button", {name: "Close", exact: true}));
        await performer.click(uploadedFileRow.getByText(FILES_UPLOAD_FILE_NAME, {exact: true}));
        await performer.click(uploadedFileRow.locator("[data-tooltip-right='Change Access']"));
        await performer.pause(700);
        await performer.click(page.getByText("Selected People With Access", {exact: true}));
        await performer.pause(500);
        await performer.moveTo(ACCESS_MODAL_SCROLL_POINT);
        await performer.scrollBy(await scrollDistanceToSectionTopOf(page.getByText("Choose who can access", {exact: true}), ACCESS_MODAL_MEMBER_LIST_TOP_PIXELS));
        await performer.pause(300);
        for (const role of FILES_UPLOAD_ACCESS_ROLES) {
            const username = demoLoginOf(context.demo.seedResult, role).username;
            await performer.click(page.getByText(username, {exact: true}).locator("xpath=following-sibling::button[1]"));
            await performer.pause(400);
        }
        await performer.pause(700);
        await performer.click(modalCloseButtonOf(page.locator("h3", {hasText: "Change Material Access"})));
        await performer.click(page.locator("thead th").first());
        await performer.moveTo({x: 1150, y: 640});
        await performer.pause(1_200);
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: ({api}) => api.deleteWorkspaceFilesNamed(FILES_UPLOAD_FOLDER_NAME, FILES_UPLOAD_FILE_NAME)
};

export const productClips: ProductClip[] = [taskOpen, boardDrag, search, calendarDrag, noteEdit, filesUpload];
