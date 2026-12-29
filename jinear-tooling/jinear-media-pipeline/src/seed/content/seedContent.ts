import type {
    AssignNoteTagRequest,
    BaseResponse,
    ChecklistItemLabelRequest,
    ChecklistItemResponse,
    InitializeChecklistRequest,
    InitializeTaskCommentRequest,
    InitializeProjectWorkflowStatusRequest,
    MaterialInitializeFileUploadRequest,
    MaterialInitializeFileUploadResponse,
    MaterialInitializeFolderRequest,
    MaterialSearchRequest,
    MediaUploadUrlRequest,
    MediaUploadUrlResponse,
    NoteInitializeRequest,
    NoteInitializeResponse,
    NotebookInitializeRequest,
    NotebookInitializeResponse,
    NotebookListingResponse,
    NotebookUpdateRequest,
    NoteTagInitializeRequest,
    NoteTagInitializeResponse,
    ParentMaterialDtoResponse,
    RetrieveChecklistResponse,
    TaskBoardInitializeRequest,
    TaskBoardResponse,
    TaskCustomFieldInitializeRequest,
    TaskCustomFieldResponse,
    TaskInitializeCustomFieldValueRequest,
    TaskInitializeRequest,
    TaskReminderInitializeRequest,
    TaskResponse,
    ProjectWorkflowStatusListingResponse,
    TopicInitializeRequest,
    TopicResponse
} from "@jinear-core/types";
import {type JinearSession, putToPresignedUrl} from "../jinearSession";
import type {PersonRole} from "../scenario";
import type {SeededPerson, SeededProject, SeededWorkspace} from "../seedWorkspace";
import {dateOf, hasTimeOfDay} from "./demoDays";
import type {
    DemoBoard,
    DemoContent,
    DemoCustomField,
    DemoFieldValue,
    DemoFolder,
    DemoNote,
    DemoTask,
    DemoProject,
    DemoTopic,
    DemoWorkspaceFile
} from "./demoContentTypes";
import type {DemoFile} from "./demoFiles";
import {noteBodyStateOf} from "./noteBodyState";

export interface SeededTask {
    key: string;
    taskId: string;
    reference: string;
    title: string;
}

export interface SeededContent {
    boards: Record<string, string>;
    tasks: SeededTask[];
    notebooks: Record<string, string>;
    notes: Record<string, string>;
}

interface CustomFieldIds {
    taskCustomFieldId: string;
    optionIdsByKey: Map<string, string>;
}

interface ContentContext {
    now: Date;
    workspaceId: string;
    workspaceHandle: string;
    seededWorkspace: SeededWorkspace;
    demoFiles: Map<string, DemoFile>;
    statusIdsByProject: Map<DemoProject, Map<string, string>>;
    topicIds: Map<string, string>;
    boardIds: Map<string, string>;
    customFields: Map<string, CustomFieldIds>;
    tasks: Map<string, SeededTask>;
    notebookIds: Map<string, string>;
    noteTagIds: Map<string, string>;
    noteIds: Map<string, string>;
    folderIds: Map<string, string>;
}

const GENERAL_NOTEBOOK_TITLE = "General";
const GENERAL_NOTEBOOK_DESCRIPTION = "Everything that has no other place.";

const sessionOf = ({seededWorkspace}: ContentContext, role: PersonRole): JinearSession => {
    const session = seededWorkspace.sessionsByRole.get(role);
    if (!session) {
        throw new Error(`There is no session for the role ${role}.`);
    }
    return session;
};

const personOf = ({seededWorkspace}: ContentContext, role: PersonRole): SeededPerson => {
    const person = seededWorkspace.result.people.find((seededPerson) => seededPerson.role === role);
    if (!person) {
        throw new Error(`There is no person with the role ${role}.`);
    }
    return person;
};

const projectOf = ({seededWorkspace}: ContentContext, demoProject: DemoProject): SeededProject => {
    if (demoProject === "company") {
        return seededWorkspace.result.companyProject;
    }
    const project = seededWorkspace.result.projects.find((seededProject) => seededProject.username === demoProject);
    if (!project) {
        throw new Error(`There is no project for ${demoProject}.`);
    }
    return project;
};

const requiredOf = <TValue>(map: Map<string, TValue>, key: string, kind: string): TValue => {
    const value = map.get(key);
    if (value === undefined) {
        throw new Error(`The demo content uses the ${kind} "${key}", but it does not exist.`);
    }
    return value;
};

const createWorkflowStatuses = async (context: ContentContext, content: DemoContent) => {
    const owner = sessionOf(context, "owner");
    for (const status of content.workflowStatuses) {
        const statusRequest: InitializeProjectWorkflowStatusRequest = {workflowStateGroup: status.group, name: status.name};
        await owner.send<BaseResponse>("POST", `v1/project/workflow-status/${projectOf(context, status.project).projectId}`, statusRequest);
    }
};

const retrieveStatusIds = async (context: ContentContext, demoProject: DemoProject): Promise<Map<string, string>> => {
    const owner = sessionOf(context, "owner");
    const response = await owner.send<ProjectWorkflowStatusListingResponse>("GET", `v1/project/workflow-status/${projectOf(context, demoProject).projectId}/list`);
    const statuses = Object.values(response.data.groupedProjectWorkflowStatuses).flat();
    return new Map(statuses.map((status) => [status.name, status.projectWorkflowStatusId]));
};

const createTopic = async (context: ContentContext, topic: DemoTopic) => {
    const topicRequest: TopicInitializeRequest = {
        workspaceId: context.workspaceId,
        projectId: projectOf(context, topic.project).projectId,
        name: topic.name,
        tag: topic.tag,
        color: topic.color
    };
    const response = await sessionOf(context, topic.createdBy).send<TopicResponse>("POST", "v1/topic", topicRequest);
    context.topicIds.set(topic.key, response.data.topicId);
};

const createBoard = async (context: ContentContext, board: DemoBoard) => {
    const boardRequest: TaskBoardInitializeRequest = {
        workspaceId: context.workspaceId,
        projectId: projectOf(context, board.project).projectId,
        title: board.title,
        dueDate: dateOf(context.now, board.due),
        color: board.color
    };
    const response = await sessionOf(context, board.createdBy).send<TaskBoardResponse>("POST", "v1/task-board", boardRequest);
    context.boardIds.set(board.key, response.data.taskBoardId);
};

const customFieldPathOf = (context: ContentContext, customField: DemoCustomField) =>
    customField.project
        ? `v1/task/custom-field/project/${projectOf(context, customField.project).projectId}`
        : `v1/task/custom-field/workspace/${context.workspaceId}`;

const createCustomField = async (context: ContentContext, customField: DemoCustomField) => {
    const options = customField.options ?? [];
    const fieldRequest: TaskCustomFieldInitializeRequest = {
        name: customField.name,
        description: customField.description,
        fieldType: customField.fieldType,
        allowMultipleValues: customField.allowMultipleValues ?? false,
        showOnCard: customField.showOnCard ?? false,
        initialOptions: options.map(({label, color}) => ({label, color}))
    };
    const response = await sessionOf(context, customField.createdBy).send<TaskCustomFieldResponse>("POST", customFieldPathOf(context, customField), fieldRequest);
    const savedOptions = response.data.activeOptions ?? [];
    const optionIdsByKey = new Map(options.map((option) => {
        const savedOption = savedOptions.find((candidate) => candidate.label === option.label);
        return [option.key, savedOption?.taskCustomFieldOptionId ?? ""];
    }));
    context.customFields.set(customField.key, {taskCustomFieldId: response.data.taskCustomFieldId, optionIdsByKey});
};

const fieldValueRequestOf = (context: ContentContext, fieldValue: DemoFieldValue): TaskInitializeCustomFieldValueRequest => {
    const customField = requiredOf(context.customFields, fieldValue.field, "custom field");
    return {
        taskCustomFieldId: customField.taskCustomFieldId,
        optionIds: fieldValue.options?.map((optionKey) => requiredOf(customField.optionIdsByKey, optionKey, "custom field option")),
        numberValue: fieldValue.number,
        accountIds: fieldValue.people?.map((role) => personOf(context, role).accountId)
    };
};

const taskRequestOf = (context: ContentContext, task: DemoTask): TaskInitializeRequest => ({
    workspaceId: context.workspaceId,
    projectId: projectOf(context, task.project).projectId,
    title: task.title,
    description: task.description,
    topicId: task.topic ? requiredOf(context.topicIds, task.topic, "topic") : undefined,
    boardId: task.board ? requiredOf(context.boardIds, task.board, "board") : undefined,
    subTaskOf: task.parent ? requiredOf(context.tasks, task.parent, "task").taskId : undefined,
    assignedTo: task.assignee ? personOf(context, task.assignee).accountId : undefined,
    collaboratorIds: task.collaborators?.map((role) => personOf(context, role).accountId),
    assignedDate: task.start ? dateOf(context.now, task.start) : undefined,
    hasPreciseAssignedDate: hasTimeOfDay(task.start),
    dueDate: task.due ? dateOf(context.now, task.due) : undefined,
    hasPreciseDueDate: hasTimeOfDay(task.due),
    customFieldValues: task.fields?.map((fieldValue) => fieldValueRequestOf(context, fieldValue))
});

const moveToStatus = async (context: ContentContext, task: DemoTask, seededTask: SeededTask, currentStatusId: string) => {
    const statusId = requiredOf(requiredOf(context.statusIdsByProject, task.project, "project"), task.status, "workflow status");
    if (statusId === currentStatusId) {
        return;
    }
    const mover = sessionOf(context, task.assignee ?? task.createdBy);
    await mover.send<TaskResponse>("PUT", `v1/task/workflow-status/${seededTask.taskId}/${statusId}`);
};

const createChecklist = async (context: ContentContext, task: DemoTask, seededTask: SeededTask) => {
    if (!task.checklist) {
        return;
    }
    const session = sessionOf(context, task.checklist.by);
    const [firstItem, ...otherItems] = task.checklist.items;
    const checklistRequest: InitializeChecklistRequest = {taskId: seededTask.taskId, title: task.checklist.title, initialItemLabel: firstItem.label};
    const checklistResponse = await session.send<RetrieveChecklistResponse>("POST", "v1/task/checklist", checklistRequest);
    const checklistId = checklistResponse.data.checklistId;
    const itemIds = [checklistResponse.data.checklistItems[0].checklistItemId];
    for (const item of otherItems) {
        const itemRequest: ChecklistItemLabelRequest = {checklistId, label: item.label};
        const itemResponse = await session.send<ChecklistItemResponse>("POST", "v1/task/checklist/item", itemRequest);
        itemIds.push(itemResponse.data.checklistItemId);
    }
    const doneItemIds = itemIds.filter((_itemId, index) => task.checklist?.items[index].done);
    for (const itemId of doneItemIds) {
        await session.send<BaseResponse>("PUT", `v1/task/checklist/item/${itemId}/true`);
    }
};

const taskLinkOf = (context: ContentContext, taskKey: string) => {
    const seededTask = requiredOf(context.tasks, taskKey, "task");
    return `<a href="/${context.workspaceHandle}/task/${seededTask.reference}">${seededTask.reference.toUpperCase()}</a>`;
};

const withTaskLinks = (context: ContentContext, html: string) =>
    html.replace(/\{\{task:([A-Za-z0-9]+)\}\}/g, (_placeholder, taskKey: string) => taskLinkOf(context, taskKey));

const createComments = async (context: ContentContext, task: DemoTask, seededTask: SeededTask) => {
    for (const comment of task.comments ?? []) {
        const commentRequest: InitializeTaskCommentRequest = {taskId: seededTask.taskId, comment: withTaskLinks(context, comment.html)};
        await sessionOf(context, comment.by).send<BaseResponse>("POST", "v1/task/comment", commentRequest);
    }
};

const createReminder = async (context: ContentContext, task: DemoTask, seededTask: SeededTask) => {
    if (!task.remindBeforeDue) {
        return;
    }
    const reminderRequest: TaskReminderInitializeRequest = {taskId: seededTask.taskId, beforeDueDate: true};
    await sessionOf(context, task.assignee ?? task.createdBy).send<BaseResponse>("POST", "v1/task/reminder", reminderRequest);
};

const uploadTaskAttachment = async (context: ContentContext, session: JinearSession, seededTask: SeededTask, fileKey: string) => {
    const demoFile = requiredOf(context.demoFiles, fileKey, "demo file");
    const uploadUrlRequest: MediaUploadUrlRequest = {
        originalName: demoFile.fileName,
        fileSize: demoFile.bytes.length,
        contentType: demoFile.contentType
    };
    const uploadUrlResponse = await session.send<MediaUploadUrlResponse>("POST", `v1/task/media/${seededTask.taskId}/upload-url`, uploadUrlRequest);
    await putToPresignedUrl(uploadUrlResponse.data.presignedUrl, demoFile.contentType, demoFile.bytes);
    await session.send<BaseResponse>("POST", `v1/task/media/${seededTask.taskId}/upload-url/notify/${uploadUrlResponse.data.mediaId}`);
};

const uploadTaskAttachments = async (context: ContentContext, task: DemoTask, seededTask: SeededTask) => {
    const uploader = sessionOf(context, task.assignee ?? task.createdBy);
    for (const fileKey of task.attachments ?? []) {
        await uploadTaskAttachment(context, uploader, seededTask, fileKey);
    }
};

const createTask = async (context: ContentContext, task: DemoTask) => {
    const response = await sessionOf(context, task.createdBy).send<TaskResponse>("POST", "v1/task", taskRequestOf(context, task));
    const reference = `${projectOf(context, task.project).tag}-${response.data.projectTagNo}`;
    const seededTask: SeededTask = {key: task.key, taskId: response.data.taskId, reference, title: task.title};
    context.tasks.set(task.key, seededTask);
    await moveToStatus(context, task, seededTask, response.data.workflowStatusId);
    await createChecklist(context, task, seededTask);
    await createComments(context, task, seededTask);
    await createReminder(context, task, seededTask);
    await uploadTaskAttachments(context, task, seededTask);
};

const renameGeneralNotebook = async (context: ContentContext) => {
    const owner = sessionOf(context, "owner");
    const response = await owner.send<NotebookListingResponse>("GET", `v1/notebook/workspace/${context.workspaceId}`);
    const [generalNotebook] = response.data.content;
    if (!generalNotebook) {
        return;
    }
    const updateRequest: NotebookUpdateRequest = {
        notebookId: generalNotebook.notebookId,
        title: GENERAL_NOTEBOOK_TITLE,
        description: GENERAL_NOTEBOOK_DESCRIPTION,
        visibility: generalNotebook.visibility
    };
    await owner.send<BaseResponse>("PUT", "v1/notebook/operation", updateRequest);
};

const createNotebooks = async (context: ContentContext, content: DemoContent) => {
    for (const notebook of content.notebooks) {
        const notebookRequest: NotebookInitializeRequest = {
            title: notebook.title,
            description: notebook.description,
            visibility: notebook.visibility
        };
        const response = await sessionOf(context, notebook.createdBy).send<NotebookInitializeResponse>(
            "POST",
            `v1/notebook/operation/workspace/${context.workspaceId}`,
            notebookRequest
        );
        context.notebookIds.set(notebook.key, response.data);
    }
};

const createNoteTags = async (context: ContentContext, content: DemoContent) => {
    for (const noteTag of content.noteTags) {
        const notebook = requiredOf(new Map(content.notebooks.map((demoNotebook) => [demoNotebook.key, demoNotebook])), noteTag.notebook, "notebook");
        const tagRequest: NoteTagInitializeRequest = {
            notebookId: requiredOf(context.notebookIds, noteTag.notebook, "notebook"),
            name: noteTag.name,
            color: noteTag.color
        };
        const response = await sessionOf(context, notebook.createdBy).send<NoteTagInitializeResponse>("POST", "v1/note/tag", tagRequest);
        context.noteTagIds.set(noteTag.key, response.data);
    }
};

const createNote = async (context: ContentContext, note: DemoNote) => {
    const session = sessionOf(context, note.createdBy);
    const html = withTaskLinks(context, note.html.replace(/\n/g, ""));
    const noteRequest: NoteInitializeRequest = {
        notebookId: requiredOf(context.notebookIds, note.notebook, "notebook"),
        parentNoteId: note.parent ? requiredOf(context.noteIds, note.parent, "note") : undefined,
        title: note.title,
        bodyState: noteBodyStateOf(note.title, html)
    };
    const response = await session.send<NoteInitializeResponse>("POST", `v1/note/workspace/${context.workspaceId}/operation`, noteRequest);
    const noteId = response.data.noteId;
    context.noteIds.set(note.key, noteId);
    for (const tagKey of note.tags ?? []) {
        const assignRequest: AssignNoteTagRequest = {noteId, noteTagId: requiredOf(context.noteTagIds, tagKey, "note tag")};
        await session.send<BaseResponse>("POST", "v1/note/tag/assign", assignRequest);
    }
};

const findFolderId = async (context: ContentContext, session: JinearSession, folder: DemoFolder, parentMaterialId: string | undefined) => {
    const searchRequest: MaterialSearchRequest = {page: 0, workspaceId: context.workspaceId, parentMaterialId, materialType: "FOLDER"};
    const response = await session.send<ParentMaterialDtoResponse>("POST", "v1/material/list/search", searchRequest);
    const createdFolder = response.data.content.content.find((material) => material.name === folder.name);
    if (!createdFolder) {
        throw new Error(`The folder "${folder.name}" was created, but the search does not find it.`);
    }
    return createdFolder.materialId;
};

const createFolder = async (context: ContentContext, folder: DemoFolder) => {
    const session = sessionOf(context, folder.createdBy);
    const parentMaterialId = folder.parent ? requiredOf(context.folderIds, folder.parent, "folder") : undefined;
    const folderRequest: MaterialInitializeFolderRequest = {
        name: folder.name,
        color: folder.color,
        parentMaterialId,
        materialAccessType: "WORKSPACE_MEMBERS"
    };
    await session.send<BaseResponse>("POST", `v1/material/operation/workspace/${context.workspaceId}/folder`, folderRequest);
    context.folderIds.set(folder.key, await findFolderId(context, session, folder, parentMaterialId));
};

const uploadWorkspaceFile = async (context: ContentContext, workspaceFile: DemoWorkspaceFile) => {
    const session = sessionOf(context, workspaceFile.createdBy);
    const demoFile = requiredOf(context.demoFiles, workspaceFile.file, "demo file");
    const uploadRequest: MaterialInitializeFileUploadRequest = {
        name: demoFile.fileName,
        contentType: demoFile.contentType,
        fileSize: demoFile.bytes.length,
        parentMaterialId: workspaceFile.folder ? requiredOf(context.folderIds, workspaceFile.folder, "folder") : undefined,
        materialAccessType: "WORKSPACE_MEMBERS"
    };
    const path = `v1/material/operation/workspace/${context.workspaceId}/file/upload-url`;
    const uploadResponse = await session.send<MaterialInitializeFileUploadResponse>("POST", path, uploadRequest);
    await putToPresignedUrl(uploadResponse.data.presignedUrl, demoFile.contentType, demoFile.bytes);
    await session.send<BaseResponse>("POST", `${path}/notify/${uploadResponse.data.materialId}`);
};

const makeWorkspacePro = async ({seededWorkspace, workspaceId}: ContentContext) => {
    await seededWorkspace.admin.send<BaseResponse>("PUT", `v1/admin/workspace/${workspaceId}/tier/PRO`);
};

const createTaskStructure = async (context: ContentContext, content: DemoContent) => {
    await createWorkflowStatuses(context, content);
    for (const demoProject of ["company", "product", "marketing"] as const) {
        context.statusIdsByProject.set(demoProject, await retrieveStatusIds(context, demoProject));
    }
    for (const topic of content.topics) {
        await createTopic(context, topic);
    }
    for (const board of content.boards) {
        await createBoard(context, board);
    }
    for (const customField of content.customFields) {
        await createCustomField(context, customField);
    }
};

const createNotesAndNotebooks = async (context: ContentContext, content: DemoContent) => {
    await renameGeneralNotebook(context);
    await createNotebooks(context, content);
    await createNoteTags(context, content);
    for (const note of content.notes) {
        await createNote(context, note);
    }
};

const createWorkspaceFiles = async (context: ContentContext, content: DemoContent) => {
    for (const folder of content.folders) {
        await createFolder(context, folder);
    }
    for (const workspaceFile of content.workspaceFiles) {
        await uploadWorkspaceFile(context, workspaceFile);
    }
};

const markNotificationsOfAllPeopleAsRead = async (context: ContentContext) => {
    for (const session of context.seededWorkspace.sessionsByRole.values()) {
        // The list endpoint marks the notifications as read; there is no other endpoint for it.
        await session.send<BaseResponse>("GET", `v1/notification/event/${context.workspaceId}`);
    }
};

export const seedContent = async (
    seededWorkspace: SeededWorkspace,
    content: DemoContent,
    demoFiles: Map<string, DemoFile>,
    now: Date
): Promise<SeededContent> => {
    const context: ContentContext = {
        now,
        workspaceId: seededWorkspace.result.workspace.workspaceId,
        workspaceHandle: seededWorkspace.result.workspace.handle,
        seededWorkspace,
        demoFiles,
        statusIdsByProject: new Map(),
        topicIds: new Map(),
        boardIds: new Map(),
        customFields: new Map(),
        tasks: new Map(),
        notebookIds: new Map(),
        noteTagIds: new Map(),
        noteIds: new Map(),
        folderIds: new Map()
    };
    await makeWorkspacePro(context);
    await createTaskStructure(context, content);
    console.log(`Created ${content.workflowStatuses.length} statuses, ${content.topics.length} topics, ${content.boards.length} boards and ${content.customFields.length} custom fields.`);
    for (const task of content.tasks) {
        await createTask(context, task);
    }
    console.log(`Created ${content.tasks.length} tasks with their comments, checklists and attachments.`);
    await createNotesAndNotebooks(context, content);
    console.log(`Created ${content.notebooks.length} notebooks and ${content.notes.length} notes.`);
    await createWorkspaceFiles(context, content);
    console.log(`Uploaded ${content.workspaceFiles.length} files into ${content.folders.length} folders.`);
    await markNotificationsOfAllPeopleAsRead(context);
    return {
        boards: Object.fromEntries(context.boardIds),
        tasks: [...context.tasks.values()],
        notebooks: Object.fromEntries(context.notebookIds),
        notes: Object.fromEntries(context.noteIds)
    };
};
