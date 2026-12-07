import type {FullSeedResult} from "../pipelineEnvironment";

export interface DemoPaths {
    team: (teamUsername: string) => string;
    teamTasks: (teamUsername: string) => string;
    teamBoards: (teamUsername: string) => string;
    board: (teamUsername: string, boardKey: string) => string;
    task: (taskKey: string) => string;
    taskReference: (taskKey: string) => string;
    calendar: () => string;
    note: (notebookKey: string, noteKey: string) => string;
    files: () => string;
    inbox: () => string;
}

const requireValue = <TValue>(value: TValue | undefined, description: string): TValue => {
    if (value === undefined) {
        throw new Error(`The seed result has no ${description}.`);
    }
    return value;
};

export const demoPathsOf = (seedResult: FullSeedResult): DemoPaths => {
    const handle = seedResult.workspace.handle;
    const content = seedResult.content;
    const taskReference = (taskKey: string) => {
        const seededTask = content.tasks.find((task) => task.key === taskKey);
        return requireValue(seededTask, `task ${taskKey}`).reference;
    };
    return {
        team: (teamUsername) => `/${handle}/tasks/${teamUsername}`,
        teamTasks: (teamUsername) => `/${handle}/tasks/${teamUsername}/tasks`,
        teamBoards: (teamUsername) => `/${handle}/tasks/${teamUsername}?tab=boards`,
        board: (teamUsername, boardKey) => `/${handle}/tasks/${teamUsername}/task-boards/${requireValue(content.boards[boardKey], `board ${boardKey}`)}`,
        task: (taskKey) => `/${handle}/task/${taskReference(taskKey)}`,
        taskReference,
        calendar: () => `/${handle}/calendar`,
        note: (notebookKey, noteKey) =>
            `/${handle}/notebook/${requireValue(content.notebooks[notebookKey], `notebook ${notebookKey}`)}/note/${requireValue(content.notes[noteKey], `note ${noteKey}`)}`,
        files: () => `/${handle}/files`,
        inbox: () => `/${handle}/inbox`
    };
};
