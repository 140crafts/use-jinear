import type {
    BaseResponse,
    CurrentAccountProjectMembershipDto,
    CurrentAccountProjectMembershipsResponse,
    MaterialMoveRequest,
    MaterialSearchRequest,
    ParentMaterialDtoResponse,
    ProjectIconAndIconColorChangeRequest,
    ProjectInitializeRequest,
    ProjectResponse,
    TaskBatchAssigneeUpdateRequest
} from "@jinear-core/types";
import {join} from "node:path";
import type {Page} from "playwright";
import {demoLoginOf} from "../browser/demoBrowser";
import {OUT_FOLDER} from "../pipelineEnvironment";
import type {Performer} from "../record/performer";
import type {BlogClip, BlogClipContext} from "./blogClip";
import {CLOSING_HOLD_MILLIS, filterBy, OPENING_HOLD_MILLIS, projectIdOf, REST_POINT, taskTitleOf} from "./blogClipHelpers";

const LOGIN = "productLead" as const;

const EXTRA_PROJECTS: (Pick<ProjectInitializeRequest, "name" | "username" | "tag"> & ProjectIconAndIconColorChangeRequest)[] = [
    {name: "Research", username: "research", tag: "rsc", icon: "FLASK", iconColor: "0d9488"},
    {name: "Partnerships", username: "partnerships", tag: "prt", icon: "HANDSHAKE", iconColor: "ca8a04"}
];
const STARRED_PROJECT_NAMES = ["Support", "Product"];
const PROJECT_SEARCH_TEXT = "mar";
const SEARCHED_PROJECT_NAME = "Marketing";

const retrieveMemberships = async (context: BlogClipContext): Promise<CurrentAccountProjectMembershipDto[]> => {
    const {session} = await context.apiOf(LOGIN);
    const response = await session.send<CurrentAccountProjectMembershipsResponse>("GET", `v1/project/member/memberships/${context.seedResult.workspace.workspaceId}`);
    return response.data;
};

const setExtraProjectsState = async (context: BlogClipContext, projectState: "ACTIVE" | "ARCHIVED") => {
    const {session} = await context.apiOf(LOGIN);
    const extraProjectUsernames = EXTRA_PROJECTS.map(({username}) => username);
    const memberships = await retrieveMemberships(context);
    for (const {project} of memberships.filter((membership) => extraProjectUsernames.includes(membership.project.username))) {
        await session.send<BaseResponse>("PUT", `v1/project/${project.projectId}/project-state/${projectState}`);
    }
};

const createMissingExtraProjects = async (context: BlogClipContext) => {
    const {session} = await context.apiOf(LOGIN);
    const existingUsernames = (await retrieveMemberships(context)).map(({project}) => project.username);
    for (const {name, username, tag, icon, iconColor} of EXTRA_PROJECTS.filter((project) => !existingUsernames.includes(project.username))) {
        const projectRequest: ProjectInitializeRequest = {
            workspaceId: context.seedResult.workspace.workspaceId,
            name,
            username,
            tag,
            visibility: "VISIBLE",
            joinMethod: "FROM_PROJECT_ADMIN",
            taskVisibility: "VISIBLE_TO_ALL_PROJECT_MEMBERS",
            locale: "EN"
        };
        const response = await session.send<ProjectResponse>("POST", "v1/project", projectRequest);
        const iconRequest: ProjectIconAndIconColorChangeRequest = {icon, iconColor};
        await session.send<BaseResponse>("PUT", `v1/project/${response.data.projectId}/icon`, iconRequest);
    }
};

const removeEveryStar = async (context: BlogClipContext) => {
    const {session} = await context.apiOf(LOGIN);
    const starredMemberships = (await retrieveMemberships(context)).filter(({isStarred}) => isStarred);
    for (const {projectId} of starredMemberships) {
        await session.send<BaseResponse>("DELETE", `v1/project/member/star/${projectId}`);
    }
};

const sideMenuProjectOf = (page: Page, projectName: string) => page.getByRole("link", {name: projectName, exact: true}).first();

const projects: BlogClip = {
    name: "projects",
    prepare: async (context) => {
        await createMissingExtraProjects(context);
        await setExtraProjectsState(context, "ACTIVE");
    },
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.project("product")),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                for (const projectName of STARRED_PROJECT_NAMES) {
                    const sideMenuProject = sideMenuProjectOf(page, projectName);
                    await performer.moveToElement(sideMenuProject);
                    await performer.click(sideMenuProject.locator("xpath=..").getByRole("button", {name: "Star project", exact: true}));
                    await performer.pause(500);
                }
                const [lowerProjectName, upperProjectName] = STARRED_PROJECT_NAMES;
                await performer.drag(sideMenuProjectOf(page, upperProjectName), sideMenuProjectOf(page, lowerProjectName), 700);
                await performer.pause(700);
                await performer.click(page.getByPlaceholder("Search projects"));
                await performer.type(PROJECT_SEARCH_TEXT, 170);
                await performer.pause(900);
                await performer.click(sideMenuProjectOf(page, SEARCHED_PROJECT_NAME));
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: async (context) => {
        await removeEveryStar(context);
        await setExtraProjectsState(context, "ARCHIVED");
    }
};

const HEADER_PROJECT_USERNAME = "product";
const HEADER_COVER_FILE_NAME = "product-cover.png";
const HEADER_ICON_SEARCH_TEXT = "rocket";
const HEADER_ORIGINAL_ICON: ProjectIconAndIconColorChangeRequest = {icon: "SMARTPHONE", iconColor: "3b82f6"};

const projectHeader: BlogClip = {
    name: "project-header",
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.project(HEADER_PROJECT_USERNAME)),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(page.getByRole("button", {name: "Project Icon", exact: true}));
                await performer.click(page.getByRole("menuitem", {name: "Choose icon", exact: true}));
                await performer.pause(500);
                await performer.type(HEADER_ICON_SEARCH_TEXT, 120);
                await performer.pause(400);
                await performer.click(page.getByRole("button", {name: /^rocket$/i}));
                await performer.click(page.getByText("Done", {exact: true}));
                await performer.pause(900);
                const fileChooser = page.waitForEvent("filechooser");
                await performer.click(page.getByRole("button", {name: "Add cover", exact: true}));
                await (await fileChooser).setFiles(join(OUT_FOLDER, "demo-files", HEADER_COVER_FILE_NAME));
                await page.getByRole("button", {name: "Remove", exact: true}).waitFor({state: "attached"});
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS + 600);
            }
        }
    ],
    resetState: async (context) => {
        const {session} = await context.apiOf(LOGIN);
        const projectId = projectIdOf(context, HEADER_PROJECT_USERNAME);
        await session.send<BaseResponse>("DELETE", `v1/project/media/${projectId}/cover-image`);
        await session.send<BaseResponse>("PUT", `v1/project/${projectId}/icon`, HEADER_ORIGINAL_ICON);
    }
};

const LIST_VIEW_QUERY = "?displayFormat=LIST";

const filterBar: BlogClip = {
    name: "filter-bar",
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(`${paths.project("product")}${LIST_VIEW_QUERY}`),
            perform: async ({demo, seedResult}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await filterBy(page, performer, "Topic", ["iOS app"]);
                await performer.pause(700);
                await filterBy(page, performer, "Assignee", [demoLoginOf(seedResult, "iosEngineer").username]);
                await performer.pause(900);
                await performer.click(page.getByRole("button", {name: "Remove filter", exact: true}).first());
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ]
};

const taskRowOf = (page: Page, taskTitle: string) => page.getByText(taskTitle, {exact: true}).first().locator("xpath=ancestor::*[.//*[@role='checkbox']][1]");

const TASK_MENU_TASK_KEY = "onboarding";
const TASK_MENU_ORIGINAL_STATUS = "Started";
const TASK_MENU_NEXT_STATUS = "In review";

const changeAssignee = async (context: BlogClipContext, taskKey: string, assigneeId: string) => {
    const {session, retrieveTask} = await context.apiOf(LOGIN);
    const task = await retrieveTask(context.paths.taskReference(taskKey));
    const assigneeRequest: TaskBatchAssigneeUpdateRequest = {
        workspaceId: context.seedResult.workspace.workspaceId,
        taskIds: [task.taskId],
        assigneeId
    };
    await session.send<BaseResponse>("PUT", "v1/task/batch-update/assignee", assigneeRequest);
};

const accountIdOf = ({seedResult}: BlogClipContext, role: string) => {
    const person = seedResult.people.find((candidate) => candidate.role === role);
    if (!person) {
        throw new Error(`The seed result has no person with the role ${role}.`);
    }
    return person.accountId;
};

const taskMenus: BlogClip = {
    name: "task-menus",
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.task(TASK_MENU_TASK_KEY)),
            perform: async ({demo, seedResult}, performer) => {
                const page = demo.page;
                const nextAssigneeUsername = demoLoginOf(seedResult, "androidEngineer").username;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(page.getByRole("button", {name: TASK_MENU_ORIGINAL_STATUS, exact: true}).first());
                await performer.pause(500);
                await performer.click(page.getByRole("menu").getByText(TASK_MENU_NEXT_STATUS, {exact: true}));
                await performer.pause(700);
                await performer.click(page.getByRole("button", {name: /^Assigned to/}).first());
                await performer.pause(500);
                await performer.click(page.getByRole("menu").getByText(nextAssigneeUsername, {exact: true}));
                await performer.pause(500);
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: async (context) => {
        const {retrieveTask, moveTaskToStatus} = await context.apiOf(LOGIN);
        const task = await retrieveTask(context.paths.taskReference(TASK_MENU_TASK_KEY));
        await moveTaskToStatus(task.taskId, "product", TASK_MENU_ORIGINAL_STATUS);
        await changeAssignee(context, TASK_MENU_TASK_KEY, accountIdOf(context, "designer"));
    }
};

const SELECTED_TASK_KEYS = ["starterHabits", "csvExport", "rateLimit"];
const SELECTED_TASKS_ORIGINAL_STATUS = "Backlog";
const SELECTED_TASKS_NEXT_STATUS = "Not Started";

const topToBottom = async (page: Page, taskTitles: string[]) => {
    const rows = await Promise.all(taskTitles.map(async (taskTitle) => ({taskTitle, box: await taskRowOf(page, taskTitle).boundingBox()})));
    return rows.sort((left, right) => (left.box?.y ?? 0) - (right.box?.y ?? 0)).map(({taskTitle}) => taskTitle);
};

const selectTasksWithShiftClick = async (page: Page, performer: Performer, firstTaskTitle: string, lastTaskTitle: string) => {
    const firstRow = taskRowOf(page, firstTaskTitle);
    await performer.moveToElement(firstRow);
    await performer.click(firstRow.getByRole("checkbox"));
    await performer.pause(400);
    await performer.moveToElement(page.getByText(lastTaskTitle, {exact: true}).first());
    await page.keyboard.down("Shift");
    await performer.click(page.getByText(lastTaskTitle, {exact: true}).first());
    await page.keyboard.up("Shift");
};

const selectTasks: BlogClip = {
    name: "select-tasks",
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(`${paths.project("product")}${LIST_VIEW_QUERY}`),
            perform: async (context, performer) => {
                const page = context.demo.page;
                const taskTitles = await topToBottom(page, SELECTED_TASK_KEYS.map((taskKey) => taskTitleOf(context, taskKey)));
                await performer.pause(OPENING_HOLD_MILLIS);
                await selectTasksWithShiftClick(page, performer, taskTitles[0], taskTitles[taskTitles.length - 1]);
                await performer.pause(700);
                await performer.rightClick(page.getByText(taskTitles[1], {exact: true}).first());
                await performer.pause(900);
                await performer.click(page.getByRole("menuitem", {name: /^Status/}));
                await performer.pause(500);
                await performer.click(page.getByRole("menu").getByText(SELECTED_TASKS_NEXT_STATUS, {exact: true}));
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: async (context) => {
        const {retrieveTask, moveTaskToStatus} = await context.apiOf(LOGIN);
        for (const taskKey of SELECTED_TASK_KEYS) {
            const task = await retrieveTask(context.paths.taskReference(taskKey));
            await moveTaskToStatus(task.taskId, "product", SELECTED_TASKS_ORIGINAL_STATUS);
        }
    }
};

const MOVED_FILE_NAME = "release-checklist.pdf";
const TARGET_FOLDER_NAME = "Releases";

const moveFileBackToMainDirectory = async (context: BlogClipContext) => {
    const {session} = await context.apiOf(LOGIN);
    const workspaceId = context.seedResult.workspace.workspaceId;
    const materialsIn = async (parentMaterialId?: string) => {
        const searchRequest: MaterialSearchRequest = {page: 0, workspaceId, parentMaterialId};
        const response = await session.send<ParentMaterialDtoResponse>("POST", "v1/material/list/search", searchRequest);
        return response.data.content.content;
    };
    const targetFolder = (await materialsIn()).find((material) => material.name === TARGET_FOLDER_NAME);
    const movedFile = targetFolder && (await materialsIn(targetFolder.materialId)).find((material) => material.name === MOVED_FILE_NAME);
    if (movedFile) {
        const moveRequest: MaterialMoveRequest = {materialId: movedFile.materialId, parentMaterialId: null};
        await session.send<BaseResponse>("PUT", "v1/material/operation/move", moveRequest);
    }
};

const fileMenu: BlogClip = {
    name: "file-menu",
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.files()),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.rightClick(page.getByText(MOVED_FILE_NAME, {exact: true}).first());
                await performer.pause(1_000);
                await performer.click(page.getByRole("menuitem", {name: "Move Item", exact: true}));
                await performer.pause(600);
                await performer.click(page.getByRole("button", {name: TARGET_FOLDER_NAME, exact: true}).last());
                await performer.pause(700);
                await performer.click(page.getByRole("button", {name: "Select Current Folder", exact: true}));
                await performer.pause(700);
                await performer.doubleClick(page.getByText(TARGET_FOLDER_NAME, {exact: true}).first());
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: moveFileBackToMainDirectory
};

const VISITED_SECTION_NAMES = ["Comments", "Sub Tasks"];

const taskSections: BlogClip = {
    name: "task-sections",
    scenes: [
        {
            login: LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.task("widgets")),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                const sectionNavigator = page.getByRole("navigation").filter({has: page.getByRole("button", {name: "Checklists", exact: true})});
                await performer.pause(OPENING_HOLD_MILLIS);
                for (const sectionName of VISITED_SECTION_NAMES) {
                    await performer.click(sectionNavigator.getByRole("button", {name: sectionName, exact: true}));
                    await performer.pause(1_700);
                }
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ]
};

export const projectClips: BlogClip[] = [projects, projectHeader, filterBar, taskMenus, selectTasks, fileMenu, taskSections];
