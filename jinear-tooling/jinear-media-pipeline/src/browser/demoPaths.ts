import type {FullSeedResult} from "../pipelineEnvironment";

export interface DemoPaths {
    project: (projectUsername: string) => string;
    projectTasks: (projectUsername: string) => string;
    projectBoards: (projectUsername: string) => string;
    board: (projectUsername: string, boardKey: string) => string;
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
        project: (projectUsername) => `/${handle}/tasks/${projectUsername}`,
        projectTasks: (projectUsername) => `/${handle}/tasks/${projectUsername}/tasks`,
        projectBoards: (projectUsername) => `/${handle}/tasks/${projectUsername}?tab=boards`,
        board: (projectUsername, boardKey) => `/${handle}/tasks/${projectUsername}/task-boards/${requireValue(content.boards[boardKey], `board ${boardKey}`)}`,
        task: (taskKey) => `/${handle}/task/${taskReference(taskKey)}`,
        taskReference,
        calendar: () => `/${handle}/calendar`,
        note: (notebookKey, noteKey) =>
            `/${handle}/notebook/${requireValue(content.notebooks[notebookKey], `notebook ${notebookKey}`)}/note/${requireValue(content.notes[noteKey], `note ${noteKey}`)}`,
        files: () => `/${handle}/files`,
        inbox: () => `/${handle}/inbox`
    };
};
