import type {PaginatedTaskCommentResponse, TaskDateUpdateRequest, ProjectWorkflowStatusListingResponse, BaseResponse} from "@jinear-core/types";
import type {Page} from "playwright";
import {demoLoginOf} from "../browser/demoBrowser";
import {CLAUDE_CLIENT, openMcpClient} from "../mcp/mcpClient";
import type {Performer, Point} from "../record/performer";
import type {BlogClip, BlogClipContext, BlogSceneContext} from "./blogClip";

const OPENING_HOLD_MILLIS = 700;
const CLOSING_HOLD_MILLIS = 1_500;
const REST_POINT: Point = {x: 960, y: 560};
const PHONE_REST_POINT: Point = {x: 70, y: 140};

const taskTitleOf = ({seedResult, paths}: BlogClipContext, taskKey: string) =>
    seedResult.content.tasks.find((task) => task.key === taskKey)?.title ?? paths.taskReference(taskKey);

const projectIdOf = ({seedResult}: BlogClipContext, projectUsername: string) => {
    const project = [seedResult.companyProject, ...seedResult.projects].find((candidate) => candidate.username === projectUsername);
    if (!project) {
        throw new Error(`The seed result has no project ${projectUsername}.`);
    }
    return project.projectId;
};

const SCROLL_STEP_MILLIS = 16;
const SCROLL_MILLIS = 1_100;

const scrollPageBy = async (page: Page, performer: Performer, pixels: number) => {
    const startScrollY = await page.evaluate(() => window.scrollY);
    const stepCount = Math.round(SCROLL_MILLIS / SCROLL_STEP_MILLIS);
    for (let step = 1; step <= stepCount; step += 1) {
        const easedProgress = (1 - Math.cos(Math.PI * step / stepCount)) / 2;
        await page.evaluate((scrollY) => window.scrollTo(0, scrollY), startScrollY + pixels * easedProgress);
        await performer.pause(SCROLL_STEP_MILLIS);
    }
};

const scrollToBottomOf = async (page: Page, performer: Performer) => {
    const remainingPixels = await page.evaluate(() => document.documentElement.scrollHeight - window.innerHeight - window.scrollY);
    await scrollPageBy(page, performer, remainingPixels);
};

const MENTION_TASK_KEY = "widgets";
const MENTION_SEARCH_TEXT = "@ais";
const MENTION_COMMENT_TEXT = " can you send me a build with the large widget?";

const scrollToMentionComment = async (page: Page, performer: Performer) => {
    const commentBox = await page.getByText(MENTION_COMMENT_TEXT.trim()).first().boundingBox();
    if (!commentBox) {
        throw new Error("The task does not show the comment with the mention.");
    }
    await scrollPageBy(page, performer, commentBox.y - REST_POINT.y + 120);
};

const deleteMentionComments = async (context: BlogClipContext) => {
    const {session, retrieveTask} = await context.apiOf("productLead");
    const task = await retrieveTask(context.paths.taskReference(MENTION_TASK_KEY));
    const comments = await session.send<PaginatedTaskCommentResponse>("GET", `v1/task/comment/from-task/${task.taskId}`);
    const mentionComments = comments.data.content.filter((comment) => comment.richText?.value?.includes(MENTION_COMMENT_TEXT.trim()));
    for (const comment of mentionComments) {
        await session.send<BaseResponse>("DELETE", `v1/task/comment/${comment.commentId}`);
    }
};

const mentions: BlogClip = {
    name: "mentions",
    scenes: [
        {
            login: "productLead",
            device: "computer",
            startPoint: REST_POINT,
            open: async ({demo, paths}) => {
                await demo.openApp(paths.task(MENTION_TASK_KEY));
                await demo.page.getByText("New Comment", {exact: true}).scrollIntoViewIfNeeded();
                await demo.page.evaluate(() => window.scrollBy(0, 260));
                await demo.waitForQuietPage();
            },
            perform: async ({demo, seedResult}, performer) => {
                const page = demo.page;
                const mentionedUsername = demoLoginOf(seedResult, "iosEngineer").username;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(page.getByText("New Comment", {exact: true}));
                await performer.pause(500);
                await performer.type(MENTION_SEARCH_TEXT, 170);
                await performer.pause(900);
                await performer.click(page.getByRole("option").filter({hasText: mentionedUsername}));
                await performer.pause(300);
                await performer.type(MENTION_COMMENT_TEXT.trimStart(), 45);
                await performer.pause(400);
                await performer.click(page.getByText("Submit", {exact: true}));
                await performer.moveTo(REST_POINT);
                await performer.pause(1_100);
            }
        },
        {
            login: "iosEngineer",
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.project("product")),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(900);
                await performer.click(page.getByRole("link", {name: "Notifications"}).or(page.getByRole("button", {name: "Notifications"})).first());
                const mentionNotification = page.getByText(/mentioned you/).first();
                await mentionNotification.waitFor({state: "visible"});
                await performer.pause(1_000);
                await performer.moveToElement(mentionNotification);
                await performer.pause(500);
                await performer.click(mentionNotification);
                await performer.moveTo(REST_POINT);
                await performer.pause(700);
                await scrollToMentionComment(page, performer);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: deleteMentionComments
};

const allTasks: BlogClip = {
    name: "all-tasks",
    scenes: [
        {
            login: "productLead",
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.project("product")),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(page.getByText("All Tasks", {exact: true}).first());
                await performer.moveTo({x: 760, y: 420});
                await performer.pause(1_500);
                await performer.click(page.getByText("Project", {exact: true}).first());
                await performer.pause(500);
                const picker = page.getByPlaceholder(/./).last().locator("xpath=ancestor::*[.//button[normalize-space()='Select']][1]");
                await performer.click(picker.getByText("Product", {exact: true}).first());
                await performer.click(picker.getByText("Marketing", {exact: true}).first());
                await performer.click(picker.getByText("Select", {exact: true}));
                await performer.moveTo({x: 760, y: 420});
                await performer.pause(1_200);
                await performer.click(page.getByText("Assigned to me", {exact: true}).first());
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ]
};

const CALENDAR_DAY_LOGIN = "productLead" as const;
const CALENDAR_DAY_DRAGGED_TASK_KEY = "designReview";
const CALENDAR_DAY_SCHEDULE = [
    {taskKey: "launchPlan", startHour: 8, endHour: 9},
    {taskKey: "designReview", startHour: 11, endHour: 12},
    {taskKey: "paywallTest", startHour: 13, endHour: 14}
];
const CALENDAR_DAY_OFFSET_FROM_NEXT_MONDAY = 17;
const CALENDAR_DAY_SCROLL_PIXELS = 600;
const CALENDAR_DAY_ORIGINAL_DATES_STATE_KEY = "calendarDayOriginalDates";
const HOUR_MILLIS = 60 * 60 * 1000;
const CALENDAR_DAY_DRAG_HOURS = 4;

const nextDayWithHour = (dayStartMillis: number, hour: number) => new Date(dayStartMillis + hour * HOUR_MILLIS);

const calendarDayStartMillisOf = ({seedResult}: BlogClipContext) => {
    const seededAt = new Date(seedResult.seededAt);
    const daysUntilMonday = ((8 - seededAt.getUTCDay()) % 7) || 7;
    return Date.UTC(seededAt.getUTCFullYear(), seededAt.getUTCMonth(), seededAt.getUTCDate() + daysUntilMonday + CALENDAR_DAY_OFFSET_FROM_NEXT_MONDAY);
};

const calendarDayParameterOf = (dayStartMillis: number) => {
    const [year, month, dayOfMonth] = new Date(dayStartMillis).toISOString().slice(0, 10).split("-");
    return `${year}-${dayOfMonth}-${month}`;
};

const calendarDay: BlogClip = {
    name: "calendar-day",
    prepare: async (context) => {
        const api = await context.apiOf(CALENDAR_DAY_LOGIN);
        const dayStartMillis = calendarDayStartMillisOf(context);
        const originalDates = new Map<string, TaskDateUpdateRequest>();
        context.state.set(CALENDAR_DAY_ORIGINAL_DATES_STATE_KEY, originalDates);
        for (const {taskKey, startHour, endHour} of CALENDAR_DAY_SCHEDULE) {
            const task = await api.retrieveTask(context.paths.taskReference(taskKey));
            originalDates.set(task.taskId, {
                assignedDate: task.assignedDate,
                dueDate: task.dueDate,
                hasPreciseAssignedDate: task.hasPreciseAssignedDate,
                hasPreciseDueDate: task.hasPreciseDueDate
            });
            await api.updateTaskDates(task.taskId, {
                assignedDate: nextDayWithHour(dayStartMillis, startHour),
                dueDate: nextDayWithHour(dayStartMillis, endHour),
                hasPreciseAssignedDate: true,
                hasPreciseDueDate: true
            });
        }
    },
    scenes: [
        {
            login: CALENDAR_DAY_LOGIN,
            device: "computer",
            startPoint: REST_POINT,
            open: async (context) => {
                await context.demo.openApp(`${context.paths.calendar()}?viewType=w&viewingDate=${calendarDayParameterOf(calendarDayStartMillisOf(context))}`);
            },
            perform: async (context, performer) => {
                const page = context.demo.page;
                const viewTypeSelect = page.locator("#calendar-view-type-select");
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.moveToElement(viewTypeSelect);
                await performer.pause(200);
                await viewTypeSelect.selectOption("d");
                await performer.pause(900);
                await performer.moveTo({x: 480, y: 480});
                await scrollPageBy(page, performer, CALENDAR_DAY_SCROLL_PIXELS);
                await performer.pause(700);
                const draggedTask = page.locator("[draggable='true']").filter({hasText: taskTitleOf(context, CALENDAR_DAY_DRAGGED_TASK_KEY)}).first();
                const taskBox = await draggedTask.boundingBox();
                if (!taskBox) {
                    throw new Error("The day view does not show the task to drag.");
                }
                const hourHeight = taskBox.height;
                await performer.drag(draggedTask, {x: taskBox.x + taskBox.width / 2, y: taskBox.y + taskBox.height / 2 + hourHeight * CALENDAR_DAY_DRAG_HOURS}, 1_300);
                await performer.moveTo(REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: async (context) => {
        const originalDates = context.state.get(CALENDAR_DAY_ORIGINAL_DATES_STATE_KEY) as Map<string, TaskDateUpdateRequest> | undefined;
        const api = await context.apiOf(CALENDAR_DAY_LOGIN);
        for (const [taskId, dates] of originalDates ?? []) {
            await api.updateTaskDates(taskId, dates);
        }
        context.state.delete(CALENDAR_DAY_ORIGINAL_DATES_STATE_KEY);
    }
};

const ICON_STATUS_NAME = "In review";
const ICON_SEARCH_TEXT = "eye";

const clearStatusIcon = async (context: BlogClipContext) => {
    const {session} = await context.apiOf("productLead");
    const projectId = projectIdOf(context, "product");
    const statuses = await session.send<ProjectWorkflowStatusListingResponse>("GET", `v1/project/workflow-status/${projectId}/list`);
    const status = Object.values(statuses.data.groupedProjectWorkflowStatuses).flat().find((candidate) => candidate.name === ICON_STATUS_NAME);
    if (status?.icon || status?.iconColor) {
        await session.send<BaseResponse>("PUT", `v1/project/workflow-status/${projectId}/${status.projectWorkflowStatusId}/icon`, {});
    }
};

const statusIcons: BlogClip = {
    name: "status-icons",
    scenes: [
        {
            login: "productLead",
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, paths}) => demo.openApp(`${paths.project("product")}/settings?tab=workflow`),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                const statusRow = page.locator("[draggable='true']").filter({hasText: ICON_STATUS_NAME}).first();
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(statusRow.getByRole("button", {name: "Change icon and color"}));
                await performer.pause(900);
                await performer.type(ICON_SEARCH_TEXT, 150);
                await performer.pause(600);
                await performer.click(page.getByRole("button", {name: /^eye$/i}));
                await performer.click(page.getByRole("button", {name: "#8a4fc4", exact: true}));
                await performer.pause(500);
                await performer.click(page.getByText("Done", {exact: true}));
                await performer.pause(900);
                await performer.click(page.getByText("Product", {exact: true}).first());
                await page.getByText(ICON_STATUS_NAME, {exact: true}).first().waitFor({state: "visible"});
                await performer.pause(300);
                await performer.moveToElement(page.getByText(ICON_STATUS_NAME, {exact: true}).first(), {y: 34});
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: clearStatusIcon
};

const ASSISTANT_TASK_TITLE = "Check the widget battery use on older iPhones";
const ASSISTANT_TASK_REFERENCE_STATE_KEY = "assistantTaskReference";

const assistantLabel: BlogClip = {
    name: "assistant-label",
    prepare: async (context) => {
        const mcpClient = await openMcpClient(context.profile, context.seedResult.apiUrl, demoLoginOf(context.seedResult, "productLead"), CLAUDE_CLIENT);
        const callTool = async (toolName: string, toolArguments: Record<string, unknown>) => {
            const result = await mcpClient.callTool(toolName, toolArguments);
            if (result.isError) {
                throw new Error(`${toolName} failed: ${result.text}`);
            }
            return JSON.parse(result.text) as {task?: {taskId: string; reference: string}};
        };
        const {task} = await callTool("create_task", {
            workspaceId: context.seedResult.workspace.workspaceId,
            projectId: projectIdOf(context, "product"),
            title: ASSISTANT_TASK_TITLE,
            description: "<p>The widget timeline reloads after each check. Measure the battery use over one day on an iPhone 12 and an iPhone 13.</p>"
        });
        if (!task) {
            throw new Error("create_task returned no task.");
        }
        await callTool("add_task_comment", {
            taskId: task.taskId,
            comment: "<p>From the release notes: iOS limits widget reloads to about 40 to 70 per day. The current plan stays under that.</p>"
        });
        context.state.set(ASSISTANT_TASK_REFERENCE_STATE_KEY, task.reference);
    },
    scenes: [
        {
            login: "productLead",
            device: "computer",
            startPoint: REST_POINT,
            open: ({demo, seedResult, state}) => demo.openApp(`/${seedResult.workspace.handle}/task/${state.get(ASSISTANT_TASK_REFERENCE_STATE_KEY)}`),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                const viaLabels = page.getByText("via Claude");
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.moveToElement(viaLabels.first());
                await performer.pause(1_300);
                await performer.moveTo({x: 620, y: 480});
                await scrollToBottomOf(page, performer);
                await performer.pause(400);
                await performer.moveToElement(viaLabels.last());
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ],
    resetState: async ({apiOf}) => (await apiOf("productLead")).cancelOpenTasksTitled("product", ASSISTANT_TASK_TITLE)
};

const SAMPLE_BROWSERS = [
    {
        userAgent: "Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.5 Mobile/15E148 Safari/604.1",
        address: "203.0.113.24"
    },
    {
        userAgent: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0",
        address: "198.51.100.7"
    },
    {
        userAgent: "Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:145.0) Gecko/20100101 Firefox/145.0",
        address: "192.0.2.61"
    }
];
const THIS_BROWSER = {
    userAgent: "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36",
    address: "203.0.113.10"
};

const headersOfBrowser = ({userAgent, address}: {userAgent: string; address: string}) => ({"User-Agent": userAgent, "X-Forwarded-For": address});

const logInFromSampleBrowsers = async ({demo, seedResult}: BlogSceneContext) => {
    const {email, password} = demo.login;
    const apiUrl = seedResult.apiUrl.replace(/\/+$/, "");
    const logInUrl = `${apiUrl}/v1/auth/password/email`;
    const logInRequest = {data: {email, password, locale: "EN"}};
    const thisBrowserLogin = await demo.context.request.post(logInUrl, {...logInRequest, headers: headersOfBrowser(THIS_BROWSER)});
    if (!thisBrowserLogin.ok()) {
        throw new Error(`The login for the sessions clip failed with ${thisBrowserLogin.status()}.`);
    }
    await demo.context.request.post(`${apiUrl}/v1/account/session/end-others`);
    for (const browser of SAMPLE_BROWSERS) {
        await fetch(logInUrl, {
            method: "POST",
            headers: {"Content-Type": "application/json", ...headersOfBrowser(browser)},
            body: JSON.stringify(logInRequest.data)
        });
    }
};

const sessions: BlogClip = {
    name: "sessions",
    prepare: async ({profile, seedResult}) => {
        await openMcpClient(profile, seedResult.apiUrl, demoLoginOf(seedResult, "owner"), CLAUDE_CLIENT);
    },
    scenes: [
        {
            login: "owner",
            device: "computer",
            startPoint: REST_POINT,
            open: async (context) => {
                await logInFromSampleBrowsers(context);
                await context.demo.openApp(context.paths.project("product"));
            },
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(page.getByRole("button", {name: "Account menu"}));
                await performer.click(page.getByText("Profile", {exact: true}));
                await performer.pause(600);
                await performer.click(page.getByText("Sessions", {exact: true}).first());
                await performer.pause(1_600);
                await performer.click(page.getByRole("button", {name: "End", exact: true}).last());
                await performer.moveTo({x: 640, y: 640});
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ]
};

const mainMenuItemOf = (page: Page, label: string) => page.locator("[data-pointer-drag-to-reorder-index]").filter({hasText: label});

const menuOrder: BlogClip = {
    name: "menu-order",
    scenes: [
        {
            login: "productLead",
            device: "computer",
            startPoint: {x: 420, y: 420},
            open: ({demo, paths}) => demo.openApp(paths.note("product", "weeklySync")),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.drag(mainMenuItemOf(page, "Notes"), mainMenuItemOf(page, "Calendar"), 900);
                await performer.moveTo({x: 420, y: 420});
                await performer.pause(1_200);
            }
        },
        {
            login: "productLead",
            device: "phone",
            startPoint: PHONE_REST_POINT,
            open: ({demo, paths}) => demo.openApp(paths.calendar()),
            perform: async ({demo}, performer) => {
                const page = demo.page;
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.drag(mainMenuItemOf(page, "Notes"), mainMenuItemOf(page, "Calendar"), 1_000);
                await performer.moveTo(PHONE_REST_POINT);
                await performer.pause(CLOSING_HOLD_MILLIS);
            }
        }
    ]
};

const TOUR_VIDEO_PLAYBACK_RATE = 0.2;

const playVideosAtRate = (playbackRate: number) => {
    document.addEventListener("play", (event) => {
        (event.target as HTMLVideoElement).playbackRate = playbackRate;
    }, true);
};

const offerTourToAccount = async ({demo}: BlogSceneContext) => {
    let tourIsAnswered = false;
    await demo.context.route(/\/v1\/account\/flag\/tour-state$/, (route) => {
        tourIsAnswered = true;
        return route.continue();
    });
    await demo.context.route(/\/v1\/account(\?.*)?$/, async (route) => {
        const response = await route.fetch();
        if (tourIsAnswered) {
            await route.fulfill({response});
            return;
        }
        const body = await response.json();
        await route.fulfill({response, json: {...body, data: {...body.data, accountFlags: []}}});
    });
};

const tour: BlogClip = {
    name: "tour",
    scenes: [
        {
            login: "productLead",
            device: "computer",
            startPoint: REST_POINT,
            open: async (context) => {
                await context.demo.context.addInitScript(playVideosAtRate, TOUR_VIDEO_PLAYBACK_RATE);
                await offerTourToAccount(context);
                await context.demo.openApp(context.paths.project("product"));
            },
            perform: async ({demo}, performer) => {
                const page = demo.page;
                const nextButton = page.getByRole("button", {name: "Next", exact: true});
                await performer.pause(OPENING_HOLD_MILLIS);
                await performer.click(page.getByText("Watch the tour", {exact: true}));
                await nextButton.waitFor({state: "visible"});
                await performer.pause(3_200);
                await performer.click(nextButton);
                await performer.pause(2_600);
                await performer.click(nextButton);
                await performer.pause(2_600);
                await performer.click(nextButton);
                await performer.pause(3_000);
                await performer.click(page.getByText("Skip tour", {exact: true}));
                await performer.moveTo(REST_POINT);
                await performer.pause(700);
            }
        }
    ]
};

export const blogClips: BlogClip[] = [mentions, allTasks, calendarDay, statusIcons, assistantLabel, sessions, menuOrder, tour];
