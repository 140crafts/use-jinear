import type {Locator, Page} from "playwright";
import type {Point} from "../record/performer";
import type {ClipContext} from "../record/productClips";
import type {TutorialDirector} from "../tutorials/tutorialDirector";
import type {FocusBox} from "../video/tutorialTimeline";
import {unionBoxOf} from "./tourSpotlight";
import type {TourCaptionTexts, TourCaptionValues, TourText} from "./tourText";

export interface TourDirector extends Omit<TutorialDirector, "caption" | "timelineOf"> {
    caption: (key: string, values?: TourCaptionValues) => Promise<void>;
    spotlight: (target: Locator | FocusBox) => Promise<void>;
    clearSpotlight: () => Promise<void>;
}

export interface TourStep {
    name: string;
    title: TourText;
    explanation: TourText;
    captions: TourCaptionTexts;
    startPoint: Point;
    open: (context: ClipContext) => Promise<void>;
    perform: (context: ClipContext, director: TourDirector) => Promise<void>;
    resetState?: (context: ClipContext) => Promise<void>;
}

const PROJECT_USERNAME = "product";
const OTHER_PROJECT_NAME = "Marketing";
const OTHER_PROJECT_USERNAME = "marketing";
const LAST_PROJECT_NAME = "Support";
const PROJECT_NAME = "Product";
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

const sideMenuProjectsTitle = (page: Page) => page.getByText("Projects", {exact: true}).filter({visible: true});

const sideMenuProject = (page: Page, projectName: string) => page.getByText(projectName, {exact: true}).first();

const taskCards = (page: Page, taskTitle: string) => page.locator("[draggable='true']").filter({hasText: taskTitle});

const taskCard = (page: Page, taskTitle: string) => taskCards(page, taskTitle).first();

const statusColumnTitle = (page: Page, statusName: string) => lowestOf(page.getByText(statusName, {exact: true}));

const seededTaskTitleOf = ({demo, paths}: ClipContext, taskKey: string) =>
    demo.seedResult.content.tasks.find((task) => task.key === taskKey)?.title ?? paths.taskReference(taskKey);

const workspaceButton = (page: Page, workspaceTitle: string) => page.getByRole("button", {name: workspaceTitle, exact: true}).first();

const workspace: TourStep = {
    name: "workspace",
    title: {en: "Your workspace", tr: "Çalışma alanınız"},
    explanation: {
        en: "Everything in Jinear lives in a workspace: one company, one club or one household. The menu on the left opens its calendar, tasks, notes and files. If you are in more than one workspace, switch at the top left.",
        tr: "Jinear'daki her şey bir çalışma alanında durur: bir şirket, bir kulüp ya da bir aile. Soldaki menü onun takvimini, görevlerini, notlarını ve dosyalarını açar. Birden fazla çalışma alanındaysanız sol üstten aralarında geçiş yapın."
    },
    captions: {
        home: {en: "{workspace} is a workspace: the home of one company.", tr: "{workspace} bir çalışma alanı: bir şirketin evi."},
        switch: {en: "You can be in more than one workspace. Switch between them here.", tr: "Birden fazla çalışma alanında olabilirsiniz. Aralarında buradan geçiş yapın."},
        menu: {en: "The menu on the left opens what is in the workspace.", tr: "Soldaki menü, çalışma alanındaki her şeyi açar."}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        const workspaceTitle = demo.seedResult.workspace.title;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("home", {workspace: workspaceTitle});
        await director.zoomTo(workspaceButton(page, workspaceTitle), 2.2);
        await director.spotlight(workspaceButton(page, workspaceTitle));
        await performer.pause(600);
        await director.clearSpotlight();
        await performer.click(workspaceButton(page, workspaceTitle));
        await director.caption("switch");
        await director.zoomTo(page.getByRole("menu"), 1.5);
        await director.finish();
        await performer.press("Escape");
        director.zoomOut();
        await director.caption("menu");
        const menuItems = await Promise.all(["Calendar", "Tasks", "Notes", "Files"].map((label) => mainMenuItem(page, label)));
        const menuBox = await unionBoxOf(menuItems);
        await director.zoomTo(menuBox, 1.9);
        await director.spotlight(menuBox);
        for (const menuItem of menuItems) {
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

const projects: TourStep = {
    name: "projects",
    title: {en: "Projects", tr: "Projeler"},
    explanation: {
        en: "A workspace is split into projects, for example Product and Marketing. Each project has its own members, its own task numbers and its own steps for the work. Pick a project on the left to see its tasks, and star the ones you use most to keep them at the top.",
        tr: "Bir çalışma alanı projelere ayrılır, örneğin Product ve Marketing. Her projenin kendi üyeleri, kendi görev numaraları ve iş için kendi adımları vardır. Görevlerini görmek için soldan bir proje seçin; en çok kullandıklarınızı yıldızlayın, listenin başında dursunlar."
    },
    captions: {
        split: {en: "A workspace is split into projects.", tr: "Bir çalışma alanı projelere ayrılır."},
        ownPeople: {en: "Each project has its own people and its own tasks.", tr: "Her projenin kendi kişileri ve kendi görevleri vardır."},
        otherProject: {en: `This is the ${OTHER_PROJECT_NAME} project. Its tasks start with MKT.`, tr: `Bu, ${OTHER_PROJECT_NAME} projesi. Görevleri MKT ile başlar.`},
        star: {en: "Star the projects you use most. They stay at the top.", tr: "En çok kullandığınız projeleri yıldızlayın. Listenin en üstünde dururlar."},
        thisProject: {en: `And ${PROJECT_NAME}. Its tasks start with PRD.`, tr: `Bu da ${PROJECT_NAME} projesi. Görevleri PRD ile başlar.`},
        statuses: {en: "Every column is a step of this project's work, called a status.", tr: "Her sütun, bu projenin işindeki bir adımdır. Buna durum denir."}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("split");
        const projectList = await unionBoxOf([sideMenuProjectsTitle(page), sideMenuProject(page, LAST_PROJECT_NAME)]);
        await director.zoomTo(projectList, 2);
        await director.spotlight(projectList);
        await director.caption("ownPeople");
        await director.clearSpotlight();
        await performer.click(sideMenuProject(page, OTHER_PROJECT_NAME));
        director.zoomOut();
        await page.getByRole("heading", {name: OTHER_PROJECT_NAME}).first().waitFor({state: "visible"});
        await director.caption("otherProject");
        await performer.pause(900);
        await director.caption("star");
        await performer.click(page.getByRole("heading", {name: OTHER_PROJECT_NAME}).locator("xpath=..").getByRole("button", {name: "Star project", exact: true}));
        const starredProjects = await unionBoxOf([page.getByText("Starred", {exact: true}), sideMenuProject(page, OTHER_PROJECT_NAME)]);
        await director.zoomTo(starredProjects, 2);
        await director.spotlight(starredProjects);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        await performer.click(sideMenuProject(page, PROJECT_NAME));
        await page.getByText("QA", {exact: true}).first().waitFor({state: "visible"});
        await director.caption("thisProject");
        await performer.pause(600);
        await director.caption("statuses");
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
    },
    resetState: ({api}) => api.removeStarOfProject(OTHER_PROJECT_USERNAME)
};

const NEW_TASK_TITLE = "Send a weekly progress email";

const newTask: TourStep = {
    name: "new-task",
    title: {en: "Create a task", tr: "Görev oluşturun"},
    explanation: {
        en: "A task is one piece of work. Select New Task, give it a title, and it goes to the project you are in. Jinear gives it a number with the project tag, for example PRD-21, so everyone can find it and talk about it.",
        tr: "Görev, tek bir iş parçasıdır. Yeni Görev'i seçin, bir başlık verin; görev bulunduğunuz projeye eklenir. Jinear ona proje etiketiyle bir numara verir, örneğin PRD-21. Böylece herkes onu bulabilir ve onun hakkında konuşabilir."
    },
    captions: {
        intro: {en: "A task is one piece of work. Let's add one.", tr: "Görev, tek bir iş parçasıdır. Hadi bir tane ekleyelim."},
        project: {en: `It goes to the project you are in: ${PROJECT_NAME}.`, tr: `Görev, bulunduğunuz projeye eklenir: ${PROJECT_NAME}.`},
        optional: {en: "A topic, people, dates and boards are optional. Add them now or later.", tr: "Konu, kişiler, tarihler ve panolar isteğe bağlıdır. Şimdi ya da daha sonra ekleyin."},
        number: {en: "It gets the project tag and the next number: {reference}.", tr: "Proje etiketini ve sıradaki numarayı alır: {reference}."}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("intro");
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
        await director.caption("project");
        await director.spotlight(form.getByText(PROJECT_NAME, {exact: true}));
        await director.caption("optional");
        await director.spotlight(await unionBoxOf(["Assign a topic", "Pick collaborators", "Pick due date"].map((label) => form.getByText(label, {exact: true}))));
        await director.finish();
        await director.clearSpotlight();
        const cardsWithSameTitle = taskCards(page, NEW_TASK_TITLE);
        const previousCardCount = await cardsWithSameTitle.count();
        await performer.click(form.getByRole("button", {name: "Create Task", exact: true}));
        director.zoomOut();
        await cardsWithSameTitle.nth(previousCardCount).waitFor({state: "visible"});
        const createdCard = cardsWithSameTitle.first();
        await createdCard.scrollIntoViewIfNeeded();
        await performer.moveTo(RESTING_POINT);
        const createdTaskReference = createdCard.getByText(/^[a-z]+-\d+$/i).first();
        const createdTaskReferenceText = (await createdTaskReference.innerText()).trim().toUpperCase();
        await director.caption("number", {reference: createdTaskReferenceText});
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
    resetState: ({api}) => api.cancelOpenTasksTitled(PROJECT_USERNAME, NEW_TASK_TITLE)
};

const OPENED_TASK_KEY = "onboarding";
const OPENED_TASK_STATUS = "Started";
const OPENED_TASK_NEXT_STATUS = "In review";

const taskDetail: TourStep = {
    name: "task",
    title: {en: "Inside a task", tr: "Görevin içi"},
    explanation: {
        en: "Open a task to see everything about it: who does it, when it is due, the checklist and the comments. The status tells where the work stands. Change it when the work moves on, and the card moves to that column.",
        tr: "Bir görevi açtığınızda onunla ilgili her şeyi görürsünüz: kimin yaptığı, son tarihi, kontrol listesi ve yorumlar. Durum, işin nerede olduğunu gösterir. İş ilerleyince durumu değiştirin; kart da o sütuna geçer."
    },
    captions: {
        open: {en: "Select a card to open the task.", tr: "Görevi açmak için bir kart seçin."},
        reference: {en: "{reference}: the project tag and the number of the task.", tr: "{reference}: proje etiketi ve görevin numarası."},
        people: {en: "Who does it, and when.", tr: "Kim yapıyor ve ne zamana kadar."},
        status: {en: "The status tells where the work stands. Move it on when the work moves on.", tr: "Durum, işin nerede olduğunu gösterir. İş ilerleyince durumu da ilerletin."},
        moved: {en: `The card is now in ${OPENED_TASK_NEXT_STATUS}.`, tr: `Kart artık ${OPENED_TASK_NEXT_STATUS} sütununda.`}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async (context, director) => {
        const page = context.demo.page;
        const performer = director.performer;
        const taskTitle = seededTaskTitleOf(context, OPENED_TASK_KEY);
        const taskReference = context.paths.taskReference(OPENED_TASK_KEY);
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("open");
        await performer.click(taskCard(page, taskTitle));
        const modalTitle = page.locator("h3", {hasText: taskTitle});
        await modalTitle.waitFor({state: "visible"});
        const tagButton = page.getByRole("button", {name: taskReference, exact: true}).last();
        await director.caption("reference", {reference: taskReference.toUpperCase()});
        await director.zoomTo(await unionBoxOf([tagButton, modalTitle]), 1.9);
        await director.spotlight(tagButton);
        await director.caption("people");
        const assigneeButton = page.getByRole("button", {name: /^Assigned to/}).first();
        const dueDateButton = page.getByRole("button", {name: /^Due date/}).first();
        const peopleAndDates = await unionBoxOf([assigneeButton, dueDateButton]);
        await director.zoomTo(peopleAndDates, 1.7);
        await director.spotlight(peopleAndDates);
        await director.finish();
        director.zoomOut();
        await director.caption("status");
        const statusButton = page.getByRole("button", {name: OPENED_TASK_STATUS, exact: true}).last();
        await director.spotlight(statusButton);
        await performer.pause(500);
        await director.clearSpotlight();
        await performer.click(statusButton);
        await performer.click(page.getByRole("menu").getByText(OPENED_TASK_NEXT_STATUS, {exact: true}));
        await page.getByRole("button", {name: OPENED_TASK_NEXT_STATUS, exact: true}).last().waitFor({state: "visible"});
        await performer.pause(700);
        await performer.click(modalTitle.locator("xpath=preceding-sibling::div[1]//button"));
        await director.caption("moved");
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
        await api.moveTaskToStatus(task.taskId, PROJECT_USERNAME, OPENED_TASK_STATUS);
    }
};

const PARENT_TASK_KEY = "widgets";
const SUBTASK_KEY = "widgetCheckButton";
const OTHER_SUBTASK_KEY = "widgetDarkMode";
const TASK_PAGE_SCROLL_POINT = {x: 660, y: 520};
const SUB_TASKS_TOP_PIXELS = 180;

const subtasks: TourStep = {
    name: "subtasks",
    title: {en: "Subtasks", tr: "Alt görevler"},
    explanation: {
        en: "Large work splits into subtasks. A subtask is a normal task, with its own number, status and person, linked to its parent. The parent shows all of its subtasks, and each subtask links back.",
        tr: "Büyük işler alt görevlere bölünür. Alt görev, kendi numarası, durumu ve sorumlusu olan normal bir görevdir ve üst görevine bağlıdır. Üst görev tüm alt görevlerini gösterir, her alt görev de üst görevine bağlantı verir."
    },
    captions: {
        parent: {en: "Large work splits into smaller tasks. This is \"{parent}\".", tr: "Büyük işler daha küçük görevlere bölünür. Bu görev: \"{parent}\"."},
        list: {en: "Its subtasks are listed under Sub Tasks.", tr: "Alt görevleri, görevin altında listelenir."},
        normal: {en: "A subtask is a normal task, with its own number, status and person.", tr: "Alt görev de normal bir görevdir: kendi numarası, durumu ve sorumlusu vardır."},
        linksBack: {en: "It links back to its parent.", tr: "Üst görevine geri bağlantı verir."}
    },
    startPoint: TASK_PAGE_SCROLL_POINT,
    open: ({demo, paths}) => demo.openApp(paths.task(PARENT_TASK_KEY)),
    perform: async (context, director) => {
        const page = context.demo.page;
        const performer = director.performer;
        const parentTitle = seededTaskTitleOf(context, PARENT_TASK_KEY);
        const subtaskTitle = seededTaskTitleOf(context, SUBTASK_KEY);
        const otherSubtaskTitle = seededTaskTitleOf(context, OTHER_SUBTASK_KEY);
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("parent", {parent: parentTitle});
        const parentTitleHeading = page.locator("h1, h2, h3", {hasText: parentTitle}).first();
        await director.zoomTo(parentTitleHeading, 1.6);
        await director.spotlight(parentTitleHeading);
        await director.finish();
        await director.clearSpotlight();
        director.zoomOut();
        const subTasksHeading = page.getByRole("heading", {name: "Sub Tasks", exact: true});
        const subTasksBox = await subTasksHeading.boundingBox();
        await performer.scrollBy((subTasksBox?.y ?? SUB_TASKS_TOP_PIXELS) - SUB_TASKS_TOP_PIXELS);
        await director.caption("list");
        const subtaskList = await unionBoxOf([subTasksHeading, page.getByText("Existing Task", {exact: true}), page.getByText(otherSubtaskTitle, {exact: false}).first()]);
        await director.zoomTo(subtaskList, 1.6);
        await director.spotlight(subtaskList);
        await director.caption("normal");
        await director.clearSpotlight();
        await performer.click(page.getByText(subtaskTitle, {exact: false}).first());
        director.zoomOut();
        const relations = page.getByText("Relations", {exact: true}).first();
        await relations.waitFor({state: "visible"});
        await director.caption("linksBack");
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
    title: {en: "Topics", tr: "Konular"},
    explanation: {
        en: "Topics are colored labels for what a task is about, such as iOS app or Design. Each project has its own topics, and a task has one topic at most. Filter by a topic to see only that part of the work.",
        tr: "Konular, bir görevin ne hakkında olduğunu gösteren renkli etiketlerdir, örneğin iOS app ya da Design. Her projenin kendi konuları vardır ve bir görevin en fazla bir konusu olur. İşin yalnızca o kısmını görmek için konuya göre filtreleyin."
    },
    captions: {
        labels: {en: "The colored labels on the cards are topics.", tr: "Kartlardaki renkli etiketler konulardır."},
        about: {en: "A topic tells what a task is about. A task has one topic at most.", tr: "Konu, görevin ne hakkında olduğunu söyler. Bir görevin en fazla bir konusu olur."},
        filter: {en: "Filter by a topic to see only that part of the work.", tr: "İşin yalnızca o kısmını görmek için konuya göre filtreleyin."},
        filtered: {en: `Now the board shows only the ${FILTER_TOPIC_NAME} tasks.`, tr: `Artık yalnızca ${FILTER_TOPIC_NAME} görevleri görünüyor.`}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("labels");
        const topicChip = page.locator("[draggable='true']").getByText(FILTER_TOPIC_NAME, {exact: true}).first();
        const firstCardWithTopic = page.locator("[draggable='true']").filter({has: page.getByText(FILTER_TOPIC_NAME, {exact: true})}).first();
        await director.zoomTo(firstCardWithTopic, 2);
        await director.spotlight(topicChip);
        await director.caption("about");
        await director.clearSpotlight();
        director.zoomOut();
        await director.caption("filter");
        await performer.click(page.getByRole("button", {name: "Filter", exact: true}));
        await performer.click(page.getByRole("menuitem", {name: "Topic", exact: true}));
        const selectButton = page.getByRole("button", {name: "Select", exact: true});
        await selectButton.waitFor({state: "visible"});
        const topicPicker = selectButton.locator("xpath=ancestor::*[.//input][1]");
        await performer.click(topicPicker.getByText(FILTER_TOPIC_NAME, {exact: true}).first());
        await performer.click(selectButton);
        await performer.moveTo(RESTING_POINT);
        await director.caption("filtered");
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
    title: {en: "Boards", tr: "Panolar"},
    explanation: {
        en: "A board is a hand-picked list of tasks for one goal or one period, such as a sprint or a launch. It can have an end date. A task can be on many boards, and removing it from a board does not delete it.",
        tr: "Pano, tek bir hedef ya da dönem için seçilmiş görevlerin listesidir, örneğin bir sprint ya da bir lansman. Bir bitiş tarihi olabilir. Bir görev birçok panoda olabilir ve görevi panodan çıkarmak onu silmez."
    },
    captions: {
        collect: {en: "Boards collect hand-picked tasks for one goal, such as a sprint.", tr: "Panolar, tek bir hedef için seçilmiş görevleri toplar, örneğin bir sprint."},
        endDate: {en: "A board can have an end date.", tr: "Bir panonun bitiş tarihi olabilir."},
        manyBoards: {en: "A task can be on more than one board. Remove it from a board, and the task stays.", tr: "Bir görev birden fazla panoda olabilir. Panodan çıkarsanız da görev silinmez."}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("collect");
        await performer.click(page.getByText("Boards", {exact: true}).first());
        const boardSection = page.locator("section", {has: page.getByRole("heading", {name: SHOWN_BOARD_TITLE, exact: true})}).first();
        await boardSection.waitFor({state: "visible"});
        await director.zoomTo(boardSection, 1.25);
        await director.spotlight(boardSection);
        await director.caption("endDate");
        const remainingDays = boardSection.getByText(/days? remain/).first();
        await director.spotlight(remainingDays);
        await performer.moveToElement(remainingDays);
        await director.caption("manyBoards");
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
const LAST_MENTIONED_TASK_KEY = "appStoreScreens";

const notes: TourStep = {
    name: "notes",
    title: {en: "Notebooks and notes", tr: "Defterler ve notlar"},
    explanation: {
        en: "Write plans, meeting notes and docs in notes. Notes are kept in notebooks. Notebooks belong to the whole workspace, not to one project, and you choose who can see each one. Mention a task in a note, and the note lists it at the top.",
        tr: "Planları, toplantı notlarını ve belgeleri notlara yazın. Notlar defterlerde durur. Defterler tek bir projeye değil, tüm çalışma alanına aittir ve her birini kimin görebileceğini siz seçersiniz. Bir notta bir görevden bahsederseniz not, o görevi en üstte listeler."
    },
    captions: {
        hold: {en: "Notes hold plans, meeting notes and docs.", tr: "Notlar; planları, toplantı notlarını ve belgeleri tutar."},
        notebooks: {en: "Notes are kept in notebooks. Notebooks belong to the whole workspace.", tr: "Notlar defterlerde durur. Defterler tüm çalışma alanına aittir."},
        mention: {en: "Mention a task in a note, and the note lists it at the top.", tr: "Bir notta bir görevden bahsedin, not onu en üstte listeler."}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async (context, director) => {
        const page = context.demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("hold");
        await performer.click(await mainMenuItem(page, "Notes"));
        const notebooksTitle = await leftmostOf(page.getByText("Notebooks", {exact: true}));
        await director.caption("notebooks");
        const notebooksTitleRow = notebooksTitle.locator("xpath=..");
        const notebookList = await unionBoxOf([notebooksTitleRow, page.getByText("General", {exact: true}).last()]);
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
        await director.caption("mention");
        const mentionedTaskList = await unionBoxOf([mentionedTasks, page.getByText(seededTaskTitleOf(context, LAST_MENTIONED_TASK_KEY), {exact: true}).first()]);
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
    title: {en: "Calendar and files", tr: "Takvim ve dosyalar"},
    explanation: {
        en: "The calendar shows the tasks of all your projects on their dates. Files keeps the documents of the workspace in folders. Now you know the parts of Jinear: a workspace, its projects and their tasks, with topics, boards and notes around them.",
        tr: "Takvim, tüm projelerinizin görevlerini tarihlerinde gösterir. Dosyalar, çalışma alanının belgelerini klasörlerde tutar. Artık Jinear'ın parçalarını biliyorsunuz: bir çalışma alanı, projeleri ve onların görevleri; çevrelerinde de konular, panolar ve notlar."
    },
    captions: {
        calendar: {en: "The calendar shows the tasks on their dates.", tr: "Takvim, görevleri tarihlerinde gösterir."},
        files: {en: "Files keeps the documents of the workspace in folders.", tr: "Dosyalar, çalışma alanının belgelerini klasörlerde tutar."},
        summary: {en: "That is Jinear: a workspace, its projects and their tasks.", tr: "İşte Jinear: bir çalışma alanı, projeleri ve onların görevleri."}
    },
    startPoint: RESTING_POINT,
    open: ({demo, paths}) => demo.openApp(paths.project(PROJECT_USERNAME)),
    perform: async ({demo}, director) => {
        const page = demo.page;
        const performer = director.performer;
        await performer.pause(OPENING_HOLD_MILLIS);
        await director.caption("calendar");
        await performer.click(await mainMenuItem(page, "Calendar"));
        await demo.waitForQuietPage();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(1_200);
        await director.caption("files");
        await performer.click(await mainMenuItem(page, "Files"));
        await demo.waitForQuietPage();
        await performer.moveTo(RESTING_POINT);
        await performer.pause(1_200);
        await director.caption("summary");
        await director.finish();
        await performer.pause(CLOSING_HOLD_MILLIS);
    }
};

export const tourSteps: TourStep[] = [workspace, projects, newTask, taskDetail, subtasks, topics, boards, notes, calendarAndFiles];
