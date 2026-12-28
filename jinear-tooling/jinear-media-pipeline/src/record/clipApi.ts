import type {
    BaseResponse,
    InstanceFlagListingResponse,
    InstanceFlagOperationRequest,
    InstanceFlagType,
    MaterialSearchRequest,
    MaterialType,
    ParentMaterialDtoResponse,
    TaskBoardEntryFilterRequest,
    TaskBoardEntryPaginatedResponse,
    TaskDateUpdateRequest,
    TaskCustomFieldListingResponse,
    TaskFilterRequest,
    TaskListingPaginatedResponse,
    TaskDto,
    TaskResponse,
    ProjectWorkflowStatusListingResponse
} from "@jinear-core/types";
import type {FullSeedResult} from "../pipelineEnvironment";
import {type JinearSession, logIn} from "../seed/jinearSession";
import type {DemoLogin} from "../browser/demoBrowser";

export interface ClipApi {
    session: JinearSession;
    markNotificationsAsRead: () => Promise<void>;
    retrieveTask: (taskReference: string) => Promise<TaskDto>;
    moveTaskToStatus: (taskId: string, projectUsername: string, statusName: string) => Promise<void>;
    cancelOpenTasksTitled: (projectUsername: string, title: string) => Promise<void>;
    updateTaskDates: (taskId: string, dates: TaskDateUpdateRequest) => Promise<void>;
    setChecklistItemChecked: (checklistItemId: string, checked: boolean) => Promise<void>;
    retrieveTaskBoardEntries: (taskBoardId: string) => Promise<TaskBoardEntryPaginatedResponse["data"]["content"]>;
    changeTaskBoardEntryOrder: (taskBoardEntryId: string, order: number) => Promise<void>;
    deleteWorkspaceFilesNamed: (folderName: string, fileName: string) => Promise<void>;
    deleteWorkflowStatusNamed: (projectUsername: string, statusName: string) => Promise<void>;
    removeStarOfProject: (projectUsername: string) => Promise<void>;
    deleteProjectCustomFieldNamed: (projectUsername: string, fieldName: string) => Promise<void>;
    retrieveInstanceFlags: () => Promise<InstanceFlagListingResponse["data"]>;
    setInstanceFlag: (instanceFlagType: InstanceFlagType, value: unknown) => Promise<void>;
}

const OPEN_TASK_PAGE_SIZE = 200;

const projectIdOf = (seedResult: FullSeedResult, projectUsername: string) => {
    const project = [seedResult.companyProject, ...seedResult.projects].find((candidate) => candidate.username === projectUsername);
    if (!project) {
        throw new Error(`The seed result has no project ${projectUsername}.`);
    }
    return project.projectId;
};

export const openClipApi = async (seedResult: FullSeedResult, login: DemoLogin): Promise<ClipApi> => {
    const session = await logIn(seedResult.apiUrl, login.email, login.password, "EN");
    const workspaceId = seedResult.workspace.workspaceId;
    const markNotificationsAsRead = async () => {
        // The list endpoint marks the notifications as read; there is no other endpoint for it.
        await session.send<BaseResponse>("GET", `v1/notification/event/${workspaceId}`);
    };
    const retrieveTask = async (taskReference: string) => {
        const response = await session.send<TaskResponse>("GET", `v1/task/from-workspace/${seedResult.workspace.handle}/${taskReference}`);
        return response.data;
    };
    const findWorkflowStatusesOf = async (projectUsername: string) => {
        const response = await session.send<ProjectWorkflowStatusListingResponse>("GET", `v1/project/workflow-status/${projectIdOf(seedResult, projectUsername)}/list`);
        return Object.values(response.data.groupedProjectWorkflowStatuses).flat();
    };
    const findWorkflowStatus = async (projectUsername: string, statusName: string) =>
        (await findWorkflowStatusesOf(projectUsername)).find((candidate) => candidate.name === statusName);
    const moveTaskToStatus = async (taskId: string, projectUsername: string, statusName: string) => {
        const status = await findWorkflowStatus(projectUsername, statusName);
        if (!status) {
            throw new Error(`The project ${projectUsername} has no status ${statusName}.`);
        }
        await session.send<BaseResponse>("PUT", `v1/task/workflow-status/${taskId}/${status.projectWorkflowStatusId}`);
    };
    const cancelOpenTasksTitled = async (projectUsername: string, title: string) => {
        const cancelledStatus = (await findWorkflowStatusesOf(projectUsername)).find((status) => status.workflowStateGroup === "CANCELLED");
        if (!cancelledStatus) {
            throw new Error(`The project ${projectUsername} has no cancelled status.`);
        }
        const filterRequest: TaskFilterRequest = {
            page: 0,
            size: OPEN_TASK_PAGE_SIZE,
            workspaceId,
            projectIdList: [projectIdOf(seedResult, projectUsername)],
            workflowStateGroups: ["BACKLOG", "NOT_STARTED", "STARTED"]
        };
        const response = await session.send<TaskListingPaginatedResponse>("POST", "v1/task/list/filter", filterRequest);
        const matchingTasks = response.data.content.filter((task) => task.title === title);
        for (const task of matchingTasks) {
            await session.send<BaseResponse>("PUT", `v1/task/workflow-status/${task.taskId}/${cancelledStatus.projectWorkflowStatusId}`);
        }
    };
    const deleteWorkflowStatusNamed = async (projectUsername: string, statusName: string) => {
        const status = await findWorkflowStatus(projectUsername, statusName);
        if (status) {
            await session.send<BaseResponse>("DELETE", `v1/project/workflow-status/${status.projectId}/${status.projectWorkflowStatusId}`);
        }
    };
    const removeStarOfProject = async (projectUsername: string) => {
        await session.send<BaseResponse>("DELETE", `v1/project/member/star/${projectIdOf(seedResult, projectUsername)}`);
    };
    const deleteProjectCustomFieldNamed = async (projectUsername: string, fieldName: string) => {
        const response = await session.send<TaskCustomFieldListingResponse>("GET", `v1/task/custom-field/project/${projectIdOf(seedResult, projectUsername)}/workspace-and-project-fields`);
        const matchingFields = response.data.filter((field) => field.name === fieldName && field.projectId);
        for (const field of matchingFields) {
            await session.send<BaseResponse>("DELETE", `v1/task/custom-field/${field.taskCustomFieldId}`);
        }
    };
    const retrieveInstanceFlags = async () => {
        const response = await session.send<InstanceFlagListingResponse>("GET", "v1/instance-flag/list");
        return response.data;
    };
    const setInstanceFlag = async (instanceFlagType: InstanceFlagType, value: unknown) => {
        const flagRequest: InstanceFlagOperationRequest = {instanceFlagType, value};
        await session.send<BaseResponse>("POST", "v1/admin/instance-flag/operation", flagRequest);
    };
    const updateTaskDates = async (taskId: string, dates: TaskDateUpdateRequest) => {
        await session.send<TaskResponse>("PUT", `v1/task/update/${taskId}/dates`, dates);
    };
    const setChecklistItemChecked = async (checklistItemId: string, checked: boolean) => {
        await session.send<BaseResponse>("PUT", `v1/task/checklist/item/${checklistItemId}/${checked}`);
    };
    const retrieveTaskBoardEntries = async (taskBoardId: string) => {
        const filterRequest: TaskBoardEntryFilterRequest = {};
        const response = await session.send<TaskBoardEntryPaginatedResponse>("POST", `v1/task-board/entry/from-task-board/${taskBoardId}/filter`, filterRequest);
        return response.data.content;
    };
    const changeTaskBoardEntryOrder = async (taskBoardEntryId: string, order: number) => {
        await session.send<BaseResponse>("PUT", `v1/task-board/entry/${taskBoardEntryId}/change-order?newOrder=${order}`);
    };
    const searchMaterials = async (parentMaterialId: string | undefined, materialType?: MaterialType) => {
        const searchRequest: MaterialSearchRequest = {page: 0, workspaceId, parentMaterialId, materialType};
        const response = await session.send<ParentMaterialDtoResponse>("POST", "v1/material/list/search", searchRequest);
        return response.data.content.content;
    };
    const deleteWorkspaceFilesNamed = async (folderName: string, fileName: string) => {
        const folders = await searchMaterials(undefined, "FOLDER");
        const folder = folders.find((material) => material.name === folderName);
        if (!folder) {
            throw new Error(`The workspace has no folder ${folderName}.`);
        }
        const folderContent = await searchMaterials(folder.materialId, "FILE");
        const matchingFiles = folderContent.filter((material) => material.name === fileName);
        for (const file of matchingFiles) {
            await session.send<BaseResponse>("DELETE", `v1/material/operation/${file.materialId}/permanent`);
        }
    };
    return {
        session,
        markNotificationsAsRead,
        retrieveTask,
        moveTaskToStatus,
        cancelOpenTasksTitled,
        updateTaskDates,
        setChecklistItemChecked,
        retrieveTaskBoardEntries,
        changeTaskBoardEntryOrder,
        deleteWorkspaceFilesNamed,
        deleteWorkflowStatusNamed,
        removeStarOfProject,
        deleteProjectCustomFieldNamed,
        retrieveInstanceFlags,
        setInstanceFlag
    };
};
