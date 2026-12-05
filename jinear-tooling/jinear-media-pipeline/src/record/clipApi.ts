import type {
    BaseResponse,
    InstanceFlagListingResponse,
    InstanceFlagOperationRequest,
    InstanceFlagType,
    NoteInitializeRequest,
    NoteInitializeResponse,
    TaskDateUpdateRequest,
    TaskCustomFieldListingResponse,
    TaskDto,
    TaskResponse,
    TeamWorkflowStatusListingResponse
} from "@jinear-core/types";
import type {FullSeedResult} from "../pipelineEnvironment";
import {type JinearSession, logIn} from "../seed/jinearSession";
import type {DemoLogin} from "../browser/demoBrowser";
import {noteBodyStateOf} from "../seed/content/noteBodyState";

export interface ClipApi {
    session: JinearSession;
    retrieveTask: (taskReference: string) => Promise<TaskDto>;
    moveTaskToStatus: (taskId: string, teamUsername: string, statusName: string) => Promise<void>;
    updateTaskDates: (taskId: string, dates: TaskDateUpdateRequest) => Promise<void>;
    createNote: (notebookKey: string, title: string, html: string) => Promise<string>;
    deleteNote: (noteId: string) => Promise<void>;
    deleteWorkflowStatusNamed: (teamUsername: string, statusName: string) => Promise<void>;
    deleteTeamCustomFieldNamed: (teamUsername: string, fieldName: string) => Promise<void>;
    retrieveInstanceFlags: () => Promise<InstanceFlagListingResponse["data"]>;
    setInstanceFlag: (instanceFlagType: InstanceFlagType, value: unknown) => Promise<void>;
}

const teamIdOf = (seedResult: FullSeedResult, teamUsername: string) => {
    const team = [seedResult.companyTeam, ...seedResult.teams].find((candidate) => candidate.username === teamUsername);
    if (!team) {
        throw new Error(`The seed result has no team ${teamUsername}.`);
    }
    return team.teamId;
};

export const openClipApi = async (seedResult: FullSeedResult, login: DemoLogin): Promise<ClipApi> => {
    const session = await logIn(seedResult.apiUrl, login.email, login.password, "EN");
    const workspaceId = seedResult.workspace.workspaceId;
    const retrieveTask = async (taskReference: string) => {
        const response = await session.send<TaskResponse>("GET", `v1/task/from-workspace/${seedResult.workspace.handle}/${taskReference}`);
        return response.data;
    };
    const findWorkflowStatus = async (teamUsername: string, statusName: string) => {
        const response = await session.send<TeamWorkflowStatusListingResponse>("GET", `v1/team/workflow-status/${teamIdOf(seedResult, teamUsername)}/list`);
        const statuses = Object.values(response.data.groupedTeamWorkflowStatuses).flat();
        return statuses.find((candidate) => candidate.name === statusName);
    };
    const moveTaskToStatus = async (taskId: string, teamUsername: string, statusName: string) => {
        const status = await findWorkflowStatus(teamUsername, statusName);
        if (!status) {
            throw new Error(`The team ${teamUsername} has no status ${statusName}.`);
        }
        await session.send<BaseResponse>("PUT", `v1/task/workflow-status/${taskId}/${status.teamWorkflowStatusId}`);
    };
    const deleteWorkflowStatusNamed = async (teamUsername: string, statusName: string) => {
        const status = await findWorkflowStatus(teamUsername, statusName);
        if (status) {
            await session.send<BaseResponse>("DELETE", `v1/team/workflow-status/${status.teamId}/${status.teamWorkflowStatusId}`);
        }
    };
    const deleteTeamCustomFieldNamed = async (teamUsername: string, fieldName: string) => {
        const response = await session.send<TaskCustomFieldListingResponse>("GET", `v1/task/custom-field/team/${teamIdOf(seedResult, teamUsername)}/workspace-and-team-fields`);
        const matchingFields = response.data.filter((field) => field.name === fieldName && field.teamId);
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
    const createNote = async (notebookKey: string, title: string, html: string) => {
        const notebookId = seedResult.content.notebooks[notebookKey];
        const noteRequest: NoteInitializeRequest = {notebookId, title, bodyState: noteBodyStateOf(title, html)};
        const response = await session.send<NoteInitializeResponse>("POST", `v1/note/workspace/${workspaceId}/operation`, noteRequest);
        return response.data.noteId;
    };
    const deleteNote = async (noteId: string) => {
        await session.send<BaseResponse>("DELETE", `v1/note/workspace/${workspaceId}/operation/${noteId}`);
    };
    return {
        session,
        retrieveTask,
        moveTaskToStatus,
        updateTaskDates,
        createNote,
        deleteNote,
        deleteWorkflowStatusNamed,
        deleteTeamCustomFieldNamed,
        retrieveInstanceFlags,
        setInstanceFlag
    };
};
