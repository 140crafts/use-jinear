import type {AppMenu} from "@/model/app/store/displayPreference/appMenu";
import Logger from "@/util/logger";
import {createSlice, type  PayloadAction} from "@reduxjs/toolkit";
import type {RootState} from "@/store";

export type NoteTextWidth = "page" | "full";

export type TaskAttachmentView = "list" | "icons";

export type MainMenuItem = "calendar" | "tasks" | "notes" | "files" | "search";

export const DEFAULT_MAIN_MENU_ORDER: MainMenuItem[] = ["calendar", "tasks", "notes", "files", "search"];

const initialState = {
    appMenu: {
        secondLevelMenuVisible: false
    },
    noteTextWidth: "page",
    lastSelectedProjectIdByWorkspaceId: {}
} as {
    appMenu: AppMenu;
    noteTextWidth?: NoteTextWidth;
    lastSelectedProjectIdByWorkspaceId?: Record<string, string>;
    mainMenuOrder?: MainMenuItem[];
    taskAttachmentView?: TaskAttachmentView;
};

const logger = Logger("displayPreferenceSlice");

const slice = createSlice({
    name: "displayPreference",
    initialState,
    reducers: {
        popSecondLevelMenu: (state, action: PayloadAction<void>) => {
            state.appMenu.secondLevelMenuVisible = true;
        },
        closeSecondLevelMenu: (state, action: PayloadAction<void>) => {
            state.appMenu.secondLevelMenuVisible = false;
        },
        closeAllMenus: (state, action: PayloadAction<void>) => {
            state.appMenu.secondLevelMenuVisible = false;
        },
        toggleNoteTextWidth: (state, action: PayloadAction<void>) => {
            state.noteTextWidth = state.noteTextWidth === "full" ? "page" : "full";
        },
        rememberLastSelectedProject: (state, action: PayloadAction<{ workspaceId: string; projectId: string }>) => {
            // ??= guards state persisted before this field existed (redux-persist merges per-slice).
            state.lastSelectedProjectIdByWorkspaceId ??= {};
            state.lastSelectedProjectIdByWorkspaceId[action.payload.workspaceId] = action.payload.projectId;
        },
        changeMainMenuOrder: (state, action: PayloadAction<MainMenuItem[]>) => {
            state.mainMenuOrder = action.payload;
        },
        changeTaskAttachmentView: (state, action: PayloadAction<TaskAttachmentView>) => {
            state.taskAttachmentView = action.payload;
        },
        resetDisplayPreferences: () => initialState
    }
});

export const {
    popSecondLevelMenu,
    closeSecondLevelMenu,
    closeAllMenus,
    toggleNoteTextWidth,
    rememberLastSelectedProject,
    changeMainMenuOrder,
    changeTaskAttachmentView,
    resetDisplayPreferences
} = slice.actions;
export default slice.reducer;

export const selectAnyMenuVisible = (state: RootState) =>
    state.displayPreference.appMenu.secondLevelMenuVisible;

export const selectSecondLevelMenuVisible = (state: RootState) =>
    state.displayPreference.appMenu.secondLevelMenuVisible;

export const selectNoteTextWidth = (state: RootState): NoteTextWidth =>
    state.displayPreference.noteTextWidth ?? "page";

export const selectLastSelectedProjectIdOfWorkspace = (workspaceId?: string) => (state: RootState) =>
    workspaceId ? state.displayPreference.lastSelectedProjectIdByWorkspaceId?.[workspaceId] : undefined;

export const selectSavedMainMenuOrder = (state: RootState) =>
    state.displayPreference.mainMenuOrder;

export const selectTaskAttachmentView = (state: RootState): TaskAttachmentView =>
    state.displayPreference.taskAttachmentView ?? "list";
