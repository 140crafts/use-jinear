export type TaskAttachmentView = "list" | "icons";

const STORAGE_KEY = "TASK_ATTACHMENT_VIEW";
const VIEWS: TaskAttachmentView[] = ["list", "icons"];
const DEFAULT_VIEW: TaskAttachmentView = "list";

export const readTaskAttachmentView = (): TaskAttachmentView =>
    VIEWS.find((view) => view == localStorage.getItem(STORAGE_KEY)) ?? DEFAULT_VIEW;

export const storeTaskAttachmentView = (view: TaskAttachmentView) => localStorage.setItem(STORAGE_KEY, view);
