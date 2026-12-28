import type {Locator, Page} from "playwright";
import type {ClipContext} from "../record/productClips";
import type {Point} from "../record/performer";
import type {FocusBox} from "../video/tutorialTimeline";
import type {TutorialDirector} from "./tutorialDirector";

export interface Tutorial {
    name: string;
    title: string;
    subtitle: string;
    login: "owner" | "instanceAdmin";
    startPoint: Point;
    open: (context: ClipContext) => Promise<void>;
    perform: (context: ClipContext, director: TutorialDirector) => Promise<void>;
    resetState?: (context: ClipContext) => Promise<void>;
}

const boxOf = async (locator: Locator): Promise<FocusBox> => {
    await locator.waitFor({state: "visible"});
    const box = await locator.boundingBox();
    if (!box) {
        throw new Error(`The element ${locator} has no box on the page.`);
    }
    return box;
};

const unionBoxOf = async (locators: Locator[]): Promise<FocusBox> => {
    const boxes = await Promise.all(locators.map(boxOf));
    const left = Math.min(...boxes.map((box) => box.x));
    const top = Math.min(...boxes.map((box) => box.y));
    const right = Math.max(...boxes.map((box) => box.x + box.width));
    const bottom = Math.max(...boxes.map((box) => box.y + box.height));
    return {x: left, y: top, width: right - left, height: bottom - top};
};

const spanBoxOf = async (horizontalSpan: Locator, verticalSpan: Locator[]): Promise<FocusBox> => {
    const horizontalBox = await boxOf(horizontalSpan);
    const verticalBox = await unionBoxOf(verticalSpan);
    return {x: horizontalBox.x, y: verticalBox.y, width: horizontalBox.width, height: verticalBox.height};
};

const nearestBelow = async (anchor: Locator, candidates: Locator): Promise<Locator> => {
    const anchorBox = await boxOf(anchor);
    const candidateBoxes = await Promise.all((await candidates.all()).map(async (candidate) => ({candidate, box: await candidate.boundingBox()})));
    const below = candidateBoxes
        .filter(({box}) => box !== null && box.y > anchorBox.y && Math.abs(box.x - anchorBox.x) < anchorBox.width)
        .sort((left, right) => (left.box?.y ?? 0) - (right.box?.y ?? 0));
    if (below.length === 0) {
        throw new Error(`No element is below ${anchor}.`);
    }
    return below[0].candidate;
};

const SETTING_ROW_WIDTH_PIXELS = 660;
const SETTING_ROW_HEIGHT_PIXELS = 70;

const settingRowBoxOf = async (settingLabel: Locator): Promise<FocusBox> => {
    const labelBox = await boxOf(settingLabel);
    return {x: labelBox.x - 30, y: labelBox.y - 10, width: SETTING_ROW_WIDTH_PIXELS, height: SETTING_ROW_HEIGHT_PIXELS};
};

const sideMenuProject = (page: Page, projectName: string) => page.getByText(projectName, {exact: true}).first();

const taskCard = (page: Page, taskTitle: string) => page.locator("[draggable='true']").filter({hasText: taskTitle}).first();

const NEW_STATUS_NAME = "Design sign off";

const projectWorkflow: Tutorial = {
    name: "project-workflow",
    title: "Give each project its own workflow",
    subtitle: "Add a status in the project settings. The board and your AI agents use it right away.",
    login: "owner",
    startPoint: {x: 1150, y: 760},
    open: ({demo, paths}) => demo.openApp(paths.project("product")),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(600);
        await director.caption("Each project has its own workflow. Every column is a status.");
        await director.zoomTo(await unionBoxOf([page.getByText("Not Started", {exact: true}).first(), page.getByText("Completed", {exact: true}).first()]), 1.3);
        await director.caption("To add a status, open Project settings, then Workflow.");
        director.zoomOut();
        await performer.click(page.getByRole("link", {name: "Project settings", exact: true}));
        await performer.click(page.getByText("Workflow", {exact: true}));
        await director.caption("Add it to a group. This one is for the design sign off.");
        const addToStartedGroup = page.getByText("Add status", {exact: true}).nth(2);
        const workflowDescription = page.getByText("Workflows define the type", {exact: false});
        await director.zoomTo(await spanBoxOf(workflowDescription, [page.getByText("In review", {exact: true}).first(), addToStartedGroup]), 1.6);
        await performer.click(addToStartedGroup);
        await performer.type(NEW_STATUS_NAME, 75);
        await performer.press("Enter");
        await performer.pause(900);
        director.zoomOut();
        await director.caption("The board shows the new status as a column.");
        await performer.click(sideMenuProject(page, "Product"));
        const newColumnTitle = page.getByText(NEW_STATUS_NAME, {exact: true}).first();
        await newColumnTitle.waitFor({state: "visible"});
        await performer.moveToElement(newColumnTitle);
        await director.zoomTo(await unionBoxOf([page.getByText("QA", {exact: true}).first(), newColumnTitle]), 1.6);
        await director.caption("AI agents read the same statuses over MCP, and move tasks to the right step.");
        await director.finish();
        director.zoomOut();
        await performer.pause(1_000);
    },
    resetState: ({api}) => api.deleteWorkflowStatusNamed("product", NEW_STATUS_NAME)
};

const NEW_FIELD_NAME = "Effort";
const NEW_FIELD_OPTIONS = ["Small", "Medium", "Large"];
const FIELD_TASK_TITLE = "Home screen widgets for iOS";

const customFields: Tutorial = {
    name: "custom-fields",
    title: "Add custom fields to tasks",
    subtitle: "Track effort, platform, a reviewer or anything else your team needs.",
    login: "owner",
    startPoint: {x: 1150, y: 760},
    open: ({demo, paths}) => demo.openApp(paths.project("product")),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(600);
        await director.caption("Custom fields add your own data to tasks, like Priority and Estimate here.");
        await director.zoomTo(taskCard(page, "Onboarding redesign"), 2.1);
        await director.caption("To add one, open Project settings, then Custom fields.");
        director.zoomOut();
        await performer.click(page.getByRole("link", {name: "Project settings", exact: true}));
        await performer.click(page.getByText("Custom fields", {exact: true}));
        await director.caption("Select New field. Give it a name and a type.");
        await performer.click(page.getByText("New field", {exact: true}));
        const nameInput = page.locator("input:visible").first();
        await director.zoomTo(await unionBoxOf([nameInput, page.getByText("Checkbox", {exact: true})]), 1.5);
        await performer.click(nameInput);
        await performer.type(NEW_FIELD_NAME, 90);
        await performer.click(page.getByText("Select", {exact: true}).first());
        await director.caption("Add the options that people can pick.");
        const newOptionInput = page.getByPlaceholder("New option");
        await director.zoomTo(newOptionInput, 1.8);
        await performer.click(newOptionInput);
        for (const option of NEW_FIELD_OPTIONS) {
            await performer.type(option, 80);
            await performer.press("Enter");
        }
        await director.caption("Turn on Show on task rows and cards, then create the field.");
        const showOnCards = page.getByText("Show on task rows and cards", {exact: true});
        await showOnCards.scrollIntoViewIfNeeded();
        await director.zoomTo(await unionBoxOf([showOnCards, page.getByText("Create field", {exact: true})]), 1.6);
        await performer.click(showOnCards);
        await performer.click(page.getByText("Create field", {exact: true}));
        director.zoomOut();
        await director.caption("Every task in the project now has the field.");
        await performer.click(sideMenuProject(page, "Product"));
        await performer.click(page.getByText(FIELD_TASK_TITLE, {exact: true}).first());
        const fieldLabel = page.getByText(NEW_FIELD_NAME, {exact: true}).first();
        await fieldLabel.scrollIntoViewIfNeeded();
        await director.caption("Pick a value on the task.");
        const fieldsArea = await unionBoxOf([page.getByText("Fields", {exact: true}).first(), fieldLabel]);
        await director.zoomTo({...fieldsArea, width: 600}, 1.7);
        await performer.click(fieldLabel, {x: 260});
        const optionSearch = page.getByPlaceholder("Search or create an option");
        await optionSearch.waitFor({state: "visible"});
        const mediumOption = await nearestBelow(optionSearch, page.getByText("Medium", {exact: true}));
        await director.zoomTo(await unionBoxOf([optionSearch, mediumOption]), 1.6);
        await performer.click(mediumOption);
        await director.zoomTo({...fieldsArea, width: 600}, 1.7);
        await performer.pause(900);
        await director.caption("AI agents can read and set custom fields over MCP, too.");
        await director.finish();
        director.zoomOut();
        await performer.pause(1_000);
    },
    resetState: ({api}) => api.deleteProjectCustomFieldNamed("product", NEW_FIELD_NAME)
};

const ORIGINAL_FLAGS_STATE_KEY = "instanceSettingsOriginalFlags";

const instanceSettings: Tutorial = {
    name: "instance-settings",
    title: "Manage your Jinear instance",
    subtitle: "Instance admins decide who can sign up, who can create workspaces and whether AI assistants can connect.",
    login: "instanceAdmin",
    startPoint: {x: 1150, y: 700},
    open: async ({demo, api, state}) => {
        state.set(ORIGINAL_FLAGS_STATE_KEY, await api.retrieveInstanceFlags());
        await demo.openApp("/admin/instance-settings/general");
    },
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(600);
        await director.caption("Instance Settings apply to the whole server. Only instance admins see them.");
        const registerWithEmail = page.getByText("Register with Email", {exact: true});
        await director.caption("To close sign ups, turn off Register with Email.");
        await director.zoomTo(await settingRowBoxOf(registerWithEmail), 1.8);
        await performer.click(registerWithEmail);
        await performer.pause(700);
        const workspaceCreation = page.getByText("Workspace Creation", {exact: true});
        await director.caption("To keep one workspace on the server, turn off Workspace Creation.");
        await director.zoomTo(await settingRowBoxOf(workspaceCreation), 1.8);
        await performer.click(workspaceCreation);
        await performer.pause(700);
        const assistantConnections = page.getByText("AI Assistant Connections", {exact: true}).first();
        await director.caption("AI Assistant Connections turns MCP on or off for every member.");
        await director.zoomTo(await settingRowBoxOf(assistantConnections), 1.8);
        await performer.moveToElement(assistantConnections);
        await director.caption("Some features also need settings in the server configuration. The docs tell you which.");
        director.zoomOut();
        await director.finish();
        await performer.pause(1_000);
    },
    resetState: async ({api, state}) => {
        const originalFlags = state.get(ORIGINAL_FLAGS_STATE_KEY) as Awaited<ReturnType<typeof api.retrieveInstanceFlags>> | undefined;
        if (!originalFlags) {
            return;
        }
        await api.setInstanceFlag("REGISTER_WITH_MAIL", originalFlags.REGISTER_WITH_MAIL ?? true);
        await api.setInstanceFlag("WORKSPACE_INIT", originalFlags.WORKSPACE_INIT ?? true);
        state.delete(ORIGINAL_FLAGS_STATE_KEY);
    }
};

export const tutorials: Tutorial[] = [projectWorkflow, customFields, instanceSettings];
