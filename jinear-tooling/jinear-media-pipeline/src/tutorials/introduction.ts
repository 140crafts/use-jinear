export interface RecordingExcerpt {
    sceneName: string;
    fromCaption?: string;
    throughCaption?: string;
}

export interface Introduction {
    name: string;
    title: string;
    subtitle: string;
    chapters: {title: string; excerpts: RecordingExcerpt[]}[];
}

export const introduction: Introduction = {
    name: "introduction",
    title: "Get started with Jinear",
    subtitle: "The workspace, projects, tasks, boards, notes, calendar and files, in under three minutes.",
    chapters: [
        {title: "Your workspace", excerpts: [{sceneName: "tour-light-workspace"}]},
        {title: "Projects", excerpts: [{sceneName: "tour-light-projects"}]},
        {title: "Create a task", excerpts: [{sceneName: "tour-light-new-task"}]},
        {title: "Inside a task", excerpts: [{sceneName: "tour-light-task"}]},
        {title: "Boards", excerpts: [{sceneName: "tour-light-boards"}]},
        {title: "Notebooks and notes", excerpts: [{sceneName: "tour-light-notes"}]},
        {
            title: "Your own workflow",
            excerpts: [{
                sceneName: "tutorial-project-workflow",
                fromCaption: "To add a status, open Project settings, then Workflow.",
                throughCaption: "The board shows the new status as a column."
            }]
        },
        {
            title: "Custom fields",
            excerpts: [
                {sceneName: "tutorial-custom-fields", throughCaption: "Custom fields add your own data to tasks, like Priority and Estimate here."},
                {sceneName: "tutorial-custom-fields", fromCaption: "Pick a value on the task."}
            ]
        },
        {title: "Calendar and files", excerpts: [{sceneName: "tour-light-calendar-and-files"}]}
    ]
};
