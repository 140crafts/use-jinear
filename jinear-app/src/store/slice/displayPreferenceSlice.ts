import type {AppMenu} from "@/model/app/store/displayPreference/appMenu";
import Logger from "@/util/logger";
import {createSlice, type  PayloadAction} from "@reduxjs/toolkit";
import type {RootState} from "@/store";
import type {MainMenuItemKey} from "@/components/mainFeaturesSideMenu/mainMenuItemOrder";

export type NoteTextWidth = "page" | "full";

const initialState = {
    appMenu: {
        secondLevelMenuVisible: false
    },
    noteTextWidth: "page",
    lastSelectedTeamIdByWorkspaceId: {}
} as {
    appMenu: AppMenu;
    noteTextWidth?: NoteTextWidth;
    lastSelectedTeamIdByWorkspaceId?: Record<string, string>;
    mainMenuItemOrder?: MainMenuItemKey[];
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
        rememberLastSelectedTeam: (state, action: PayloadAction<{ workspaceId: string; teamId: string }>) => {
            // ??= guards state persisted before this field existed (redux-persist merges per-slice).
            state.lastSelectedTeamIdByWorkspaceId ??= {};
            state.lastSelectedTeamIdByWorkspaceId[action.payload.workspaceId] = action.payload.teamId;
        },
        saveMainMenuItemOrder: (state, action: PayloadAction<MainMenuItemKey[]>) => {
            state.mainMenuItemOrder = action.payload;
        },
        resetMainMenuItemOrder: (state, action: PayloadAction<void>) => {
            state.mainMenuItemOrder = undefined;
        },
        resetDisplayPreferences: () => initialState
    }
});

export const {
    popSecondLevelMenu,
    closeSecondLevelMenu,
    closeAllMenus,
    toggleNoteTextWidth,
    rememberLastSelectedTeam,
    saveMainMenuItemOrder,
    resetMainMenuItemOrder,
    resetDisplayPreferences
} = slice.actions;
export default slice.reducer;

export const selectAnyMenuVisible = (state: RootState) =>
    state.displayPreference.appMenu.secondLevelMenuVisible;

export const selectSecondLevelMenuVisible = (state: RootState) =>
    state.displayPreference.appMenu.secondLevelMenuVisible;

export const selectNoteTextWidth = (state: RootState): NoteTextWidth =>
    state.displayPreference.noteTextWidth ?? "page";

export const selectLastSelectedTeamIdOfWorkspace = (workspaceId?: string) => (state: RootState) =>
    workspaceId ? state.displayPreference.lastSelectedTeamIdByWorkspaceId?.[workspaceId] : undefined;

export const selectSavedMainMenuItemOrder = (state: RootState) =>
    state.displayPreference.mainMenuItemOrder;
