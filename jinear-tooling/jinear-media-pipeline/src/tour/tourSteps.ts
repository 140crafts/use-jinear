import type {Locator, Page} from "playwright";
import type {Point} from "../record/performer";
import type {ClipContext} from "../record/productClips";
import type {TutorialDirector} from "../tutorials/tutorialDirector";
import type {FocusBox} from "../video/tutorialTimeline";
import {unionBoxOf} from "./tourSpotlight";

export interface TourDirector extends TutorialDirector {
    spotlight: (target: Locator | FocusBox) => Promise<void>;
    clearSpotlight: () => Promise<void>;
}

export interface TourStep {
    name: string;
    title: string;
    explanation: string;
    startPoint: Point;
    open: (context: ClipContext) => Promise<void>;
    perform: (context: ClipContext, director: TourDirector) => Promise<void>;
    resetState?: (context: ClipContext) => Promise<void>;
}

const TEAM_USERNAME = "product";
const OTHER_TEAM_NAME = "Marketing";
const TEAM_NAME = "Product";
const RESTING_POINT = {x: 1000, y: 640};
const OPENING_HOLD_MILLIS = 700;
const CLOSING_HOLD_MILLIS = 900;

const firstByPositionOf = async (locator: Locator, positionOf: (box: FocusBox) => number): Promise<Locator> => {
    await locator.first().waitFor({state: "visible"});
    const candidates = await locator.all();
    const candidateBoxes = await Promise.all(candidates.map(async (candidate) => ({candidate, box: await candidate.boundingBox()})));
    const visibleCandidates = candidateBoxes
        .filter((candidateBox): candidateBox is {candidate: Locator; box: FocusBox} => candidateBox.box !== null)
        .sort((left, right) => positionOf(left.box) - positionOf(right.box));
    if (visibleCandidates.length === 0) {
        throw new Error(`No element matches ${locator}.`);
    }
    return visibleCandidates[0].candidate;
};

const leftmostOf = (locator: Locator) => firstByPositionOf(locator, (box) => box.x);

const lowestOf = (locator: Locator) => firstByPositionOf(locator, (box) => -box.y);

const mainMenuItem = (page: Page, label: string) => leftmostOf(page.getByText(label, {exact: true}));

const sideMenuTeam = (page: Page, teamName: string) => page.getByText(teamName, {exact: true}).first();

const taskCard = (page: Page, taskTitle: string) => page.locator("[draggable='true']").filter({hasText: taskTitle}).first();

const statusColumnTitle = (page: Page, statusName: string) => lowestOf(page.getByText(statusName, {exact: true}));

const seededTaskTitleOf = ({demo, paths}: ClipContext, taskKey: string) =>
    demo.seedResult.content.tasks.find((task) => task.key === taskKey)?.title ?? paths.taskReference(taskKey);

const workspaceButton = (page: Page, workspaceTitle: string) => page.getByRole("button", {name: workspaceTitle, exact: true}).first();

const workspace: TourStep = {
    name: "workspace",
    title: "Your workspace",
    explanation: "Everything in Jinear lives in a workspace: one company, one club or one project. The menu on the left opens its calendar, tasks, notes and files. If you are in more than one workspace, switch at the top left.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        const workspaceTitle = demo.seedResult.workspace.title;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption(`${workspaceTitle} is a workspace: the home of one company.`);
        await director.zoomTo(workspaceButton(page, workspaceTitle), 2.2);
        await director.spotlight(workspaceButton(page, workspaceTitle));
        await performer.pause(600);
        await director.clearSpotlight();
        await performer.click(workspaceButton(page, workspaceTitle));
        await director.caption("You can be in more than one workspace. Switch between them here.");
        await director.zoomTo(page.getByText("Switch Workspace", {exact: true}), 1.5);
        await director.finish();
        await performer.press("Escape");
        director.zoomOut();
        await director.caption("The menu on the left opens what is in the workspace.");
        const menuItems = await Promise.all(["Calendar", "Tasks", "Notes", "Files", "Search"].map((label) => mainMenuItem(page, label)));
        const menuBox = await unionBoxOf(menuItems);
        await director.zoomTo(menuBox, 1.9);
        await director.spotlight(menuBox);
        for (const menuItem of menuItems.slice(0, 4)) {
            await performer.moveToElement(menuItem);
            await performer.pause(350);
        }
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const PRODUCT_STATUS_NAMES = ["Backlog", "Not Started", "Started", "In review", "QA"];

const teams: TourStep = {
    name: "teams",
    title: "Teams",
    explanation: "A workspace is split into teams, for example Product and Marketing. Each team has its own members, its own task numbers and its own steps for the work. Pick a team on the left to see its tasks.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("A workspace is split into teams.");
        const teamList = await unionBoxOf([page.getByText("Your Teams", {exact: true}), sideMenuTeam(page, OTHER_TEAM_NAME)]);
        await director.zoomTo(teamList, 2);
        await director.spotlight(teamList);
        await director.caption("Each team has its own people and its own tasks.");
        await director.clearSpotlight();
        await performer.click(sideMenuTeam(page, OTHER_TEAM_NAME));
        director.zoomOut();
        await page.getByRole("heading", {name: OTHER_TEAM_NAME}).first().waitFor({state: "visible"}).catch(() => undefined);
        await director.caption(`This is the ${OTHER_TEAM_NAME} team. Its tasks start with MKT.`);
        await performer.pause(900);
        await performer.click(sideMenuTeam(page, TEAM_NAME));
        await page.getByText("QA", {exact: true}).first().waitFor({state: "visible"});
        await director.caption(`And ${TEAM_NAME}. Its tasks start with PRD.`);
        await performer.pause(600);
        await director.caption("Every column is a step of this team's work, called a status.");
        const statusTitles = await Promise.all(PRODUCT_STATUS_NAMES.map((statusName) => statusColumnTitle(page, statusName)));
        const statusRow = await unionBoxOf(statusTitles);
        await director.zoomTo(statusRow, 1.4);
        await director.spotlight(statusRow);
        for (const statusTitle of statusTitles) {
            await performer.moveToElement(statusTitle);
            await performer.pause(200);
        }
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const NEW_TASK_TITLE = "Send a weekly progress email";

const newTask: TourStep = {
    name: "new-task",
    title: "Create a task",
    explanation: "A task is one piece of work. Select New Task, give it a title, and it goes to the team you are in. Jinear gives it a number with the team tag, for example PRD-21, so everyone can find it and talk about it.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("A task is one piece of work. Let's add one.");
        const newTaskButton = page.getByText("New Task", {exact: true}).first();
        await director.spotlight(newTaskButton);
        await performer.moveToElement(newTaskButton);
        await performer.pause(400);
        await director.clearSpotlight();
        await performer.click(newTaskButton);
        const titleInput = page.locator("#new-task-title");
        await titleInput.waitFor({state: "visible"});
        const form = page.locator("#new-task-form");
        await director.zoomTo(form, 1.5);
        await performer.click(titleInput);
        await performer.type(NEW_TASK_TITLE, 60);
        await director.caption(`It goes to the team you are in: ${TEAM_NAME}.`);
        await director.spotlight(form.getByText(TEAM_NAME, {exact: true}));
        await director.caption("A topic, people, dates and boards are optional. Add them now or later.");
        await director.spotlight(await unionBoxOf(["Assign a topic", "Pick collaborators", "Pick due date"].map((label) => form.getByText(label, {exact: true}))));
        await director.finish();
        await director.clearSpotlight();
        await performer.click(form.getByRole("button", {name: "Create Task", exact: true}));
        director.zoomOut();
        const createdCard = taskCard(page, NEW_TASK_TITLE);
        await createdCard.waitFor({state: "visible"});
        await createdCard.scrollIntoViewIfNeeded();
        await performer.moveTo(RESTING_POINT);
        const createdTaskReference = createdCard.getByText(/^[a-z]+-\d+$/i).first();
        const createdTaskReferenceText = (await createdTaskReference.innerText()).trim().toUpperCase();
        await director.caption(`It gets the team tag and the next number: ${createdTaskReferenceText}.`);
        await director.zoomTo(createdCard, 2);
        await director.spotlight(createdCard);
        await performer.pause(900);
        await director.spotlight(createdTaskReference);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: ({api}) => api.cancelOpenTasksTitled(TEAM_USERNAME, NEW_TASK_TITLE)
};

const OPENED_TASK_KEY = "onboarding";
const OPENED_TASK_STATUS = "Started";
const OPENED_TASK_NEXT_STATUS = "In review";

const taskDetail: TourStep = {
    name: "task",
    title: "Inside a task",
    explanation: "Open a task to see everything about it: who does it, when it is due, the checklist and the comments. The status tells where the work stands. Change it when the work moves on, and the card moves to that column.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async (context, director) => {
        const page = context.demo.page;
        const performer = director.performer;
        const taskTitle = seededTaskTitleOf(context, OPENED_TASK_KEY);
        const taskReference = context.paths.taskReference(OPENED_TASK_KEY);
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("Select a card to open the task.");
        await performer.click(taskCard(page, taskTitle));
        const modalTitle = page.locator("h3", {hasText: taskTitle});
        await modalTitle.waitFor({state: "visible"});
        const tagButton = page.getByRole("button", {name: taskReference, exact: true}).last();
        await director.caption(`${taskReference.toUpperCase()}: the team tag and the number of the task.`);
        await director.zoomTo(await unionBoxOf([tagButton, modalTitle]), 1.9);
        await director.spotlight(tagButton);
        await director.caption("Who does it, and when.");
        const assigneeButton = page.getByRole("button", {name: /^Assigned to/}).first();
        const dueDateButton = page.getByRole("button", {name: /^Due date/}).first();
        const peopleAndDates = await unionBoxOf([assigneeButton, dueDateButton]);
        await director.zoomTo(peopleAndDates, 1.7);
        await director.spotlight(peopleAndDates);
        await director.finish();
        await director.caption("The status tells where the work stands. Move it on when the work moves on.");
        const statusButton = page.getByRole("button", {name: OPENED_TASK_STATUS, exact: true}).last();
        await director.spotlight(statusButton);
        await performer.pause(500);
        await director.clearSpotlight();
        await performer.click(statusButton);
        director.zoomOut();
        await performer.click(page.getByText(OPENED_TASK_NEXT_STATUS, {exact: true}).first());
        await performer.pause(700);
        await performer.click(modalTitle.locator("xpath=preceding-sibling::div[1]//button"));
        await director.caption(`The card is now in ${OPENED_TASK_NEXT_STATUS}.`);
        const movedCard = taskCard(page, taskTitle);
        await director.zoomTo(await unionBoxOf([await statusColumnTitle(page, OPENED_TASK_NEXT_STATUS), movedCard]), 1.6);
        await director.spotlight(movedCard);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    },
    resetState: async ({api, paths}) => {
        const task = await api.retrieveTask(paths.taskReference(OPENED_TASK_KEY));
        await api.moveTaskToStatus(task.taskId, TEAM_USERNAME, OPENED_TASK_STATUS);
    }
};

const PARENT_TASK_KEY = "widgets";
const SUBTASK_KEY = "widgetCheckButton";
const OTHER_SUBTASK_KEY = "widgetDarkMode";
const TASK_PAGE_SCROLL_POINT = {x: 660, y: 520};
const SUB_TASKS_TOP_PIXELS = 180;

const subtasks: TourStep = {
    name: "subtasks",
    title: "Subtasks",
    explanation: "Large work splits into subtasks. A subtask is a normal task, with its own number, status and person, linked to its parent. The parent shows all of its subtasks, and each subtask links back.",
    startPoint: TASK_PAGE_SCROLL_POINT,
    open: ({demo, paths}) => demo.openApp(paths.task(PARENT_TASK_KEY)),
    perform: async (context, director) => {
        const page = context.demo.page;
        const performer = director.performer;
        const parentTitle = seededTaskTitleOf(context, PARENT_TASK_KEY);
        const subtaskTitle = seededTaskTitleOf(context, SUBTASK_KEY);
        const otherSubtaskTitle = seededTaskTitleOf(context, OTHER_SUBTASK_KEY);
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption(`Large work splits into smaller tasks. This is "${parentTitle}".`);
        const parentTitleHeading = page.locator("h1, h2, h3", {hasText: parentTitle}).first();
        await director.zoomTo(parentTitleHeading, 1.6);
        await director.spotlight(parentTitleHeading);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        const subTasksHeading = page.getByText("Sub Tasks", {exact: true});
        const subTasksBox = await subTasksHeading.boundingBox();
        await performer.scrollBy((subTasksBox?.y ?? SUB_TASKS_TOP_PIXELS) - SUB_TASKS_TOP_PIXELS);
        await director.caption("Its subtasks are listed under Sub Tasks.");
        const subtaskList = await unionBoxOf([subTasksHeading, page.getByText("Existing Task", {exact: true}), page.getByText(otherSubtaskTitle, {exact: false}).first()]);
        await director.zoomTo(subtaskList, 1.6);
        await director.spotlight(subtaskList);
        await director.caption("A subtask is a normal task, with its own number, status and person.");
        await director.clearSpotlight();
        await performer.click(page.getByText(subtaskTitle, {exact: false}).first());
        director.zoomOut();
        const relations = page.getByText("Relations", {exact: true}).first();
        await relations.waitFor({state: "visible"});
        await director.caption("It links back to its parent.");
        const parentLinkChip = page.getByText(context.paths.taskReference(PARENT_TASK_KEY), {exact: true}).first().locator("xpath=..");
        const parentLink = await unionBoxOf([relations, parentLinkChip]);
        await director.zoomTo(parentLink, 2);
        await director.spotlight(parentLink);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.press("Escape");
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const FILTER_TOPIC_NAME = "iOS app";

const topics: TourStep = {
    name: "topics",
    title: "Topics",
    explanation: "Topics are colored labels for what a task is about, such as iOS app or Design. Each team has its own topics, and a task has one topic at most. Filter by a topic to see only that part of the work.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("The colored labels on the cards are topics.");
        const topicChip = page.locator("[draggable='true']").getByText(FILTER_TOPIC_NAME, {exact: true}).first();
        const firstCardWithTopic = page.locator("[draggable='true']").filter({has: page.getByText(FILTER_TOPIC_NAME, {exact: true})}).first();
        await director.zoomTo(firstCardWithTopic, 2);
        await director.spotlight(topicChip);
        await director.caption("A topic tells what a task is about. A task has one topic at most.");
        await director.clearSpotlight();
        director.zoomOut();
        await director.caption("Filter by a topic to see only that part of the work.");
        await performer.click(page.getByRole("button", {name: "Topic", exact: true}));
        await performer.click(page.getByText(FILTER_TOPIC_NAME, {exact: true}).first());
        await performer.click(page.getByRole("button", {name: "Select", exact: true}));
        await performer.moveTo(RESTING_POINT);
        await director.caption(`Now the board shows only the ${FILTER_TOPIC_NAME} tasks.`);
        await performer.pause(1_200);
        await director.finish();
        await performer.click(page.getByText("Clear", {exact: true}).first());
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const SHOWN_BOARD_TITLE = "Sprint 25";

const boards: TourStep = {
    name: "boards",
    title: "Boards",
    explanation: "A board is a hand-picked list of tasks for one goal or one period, such as a sprint or a launch. It can have an end date. A task can be on many boards, and removing it from a board does not delete it.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("Boards collect hand-picked tasks for one goal, such as a sprint.");
        await performer.click(page.getByText("Boards", {exact: true}).first());
        const boardSection = page.locator("section", {has: page.getByRole("heading", {name: SHOWN_BOARD_TITLE, exact: true})}).first();
        await boardSection.waitFor({state: "visible"});
        await director.zoomTo(boardSection, 1.25);
        await director.spotlight(boardSection);
        await director.caption("A board can have an end date.");
        const remainingDays = boardSection.getByText(/days? remain/).first();
        await director.spotlight(remainingDays);
        await performer.moveToElement(remainingDays);
        await director.caption("A task can be on more than one board. Remove it from a board, and the task stays.");
        await director.spotlight(boardSection);
        await performer.moveToElement(boardSection.getByText("Add Task", {exact: true}));
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const SHOWN_NOTEBOOK_NAME = "Product";
const SHOWN_NOTE_KEY = "releasePlan";
const SHOWN_NOTE_TITLE = "2.4 release plan";

const notes: TourStep = {
    name: "notes",
    title: "Notebooks and notes",
    explanation: "Write plans, meeting notes and docs in notes. Notes are kept in notebooks. Notebooks belong to the whole workspace, not to one team, and you choose who can see each one. Mention a task in a note, and the note lists it at the top.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("Notes hold plans, meeting notes and docs.");
        await performer.click(await mainMenuItem(page, "Notes"));
        const notebooksTitle = await leftmostOf(page.getByText("Notebooks", {exact: true}));
        await director.caption("Notes are kept in notebooks. Notebooks belong to the whole workspace.");
        const notebookList = await unionBoxOf([notebooksTitle, page.getByText("General", {exact: true}).last()]);
        await director.zoomTo(notebookList, 1.7);
        await director.spotlight(notebookList);
        await director.finish();
        await director.clearSpotlight();
        const shownNote = page.getByText(SHOWN_NOTE_TITLE, {exact: false}).first();
        if (!(await shownNote.isVisible())) {
            await performer.click(page.getByText(SHOWN_NOTEBOOK_NAME, {exact: true}).first());
        }
        await performer.click(shownNote);
        director.zoomOut();
        const mentionedTasks = page.getByText("Tasks mentioned in this note", {exact: true});
        await mentionedTasks.waitFor({state: "visible"});
        await director.caption("Mention a task in a note, and the note lists it at the top.");
        const mentionedTaskList = await unionBoxOf([mentionedTasks, page.getByText(demo.seedResult.content.tasks.find((task) => task.key === "releaseNotes")?.title ?? "", {exact: true}).first()]);
        await director.zoomTo(mentionedTaskList, 1.3);
        await director.spotlight(mentionedTaskList);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

const calendarAndFiles: TourStep = {
    name: "calendar-and-files",
    title: "Calendar and files",
    explanation: "The calendar shows the tasks of all your teams on their dates. Files keeps the documents of the workspace in folders. Now you know the parts of Jinear: a workspace, its teams and their tasks, with topics, boards and notes around them.",
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.team(TEAM_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("The calendar shows the tasks on their dates.");
        await performer.click(await mainMenuItem(page, "Calendar"));
        await demo.waitForQuietPage();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(1_200);
        await director.caption("Files keeps the documents of the workspace in folders.");
        await performer.click(await mainMenuItem(page, "Files"));
        await demo.waitForQuietPage();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(1_200);
        await director.caption("That is Jinear: a workspace, its teams and their tasks.");
        await director.finish();
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

export const tourSteps: TourStep[] = [workspace, teams, newTask, taskDetail, subtasks, topics, boards, notes, calendarAndFiles];
