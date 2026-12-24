import Logger from "@/util/logger";
import {type PayloadAction, createSlice} from "@reduxjs/toolkit";
import type {FirebaseApp} from "firebase/app";
import type {Messaging} from "firebase/messaging";
import type {RootState} from "@/store";

const initialState = {
    firebase: undefined,
    messaging: undefined,
    notificationPromptDecisionPending: true,
} as {
    firebase?: FirebaseApp;
    messaging?: Messaging;
    notificationPromptDecisionPending: boolean;
};

const logger = Logger("FirebaseSlice");

const slice = createSlice({
    name: "firebaseSlice",
    initialState,
    reducers: {
        setFirebase: (state, action: PayloadAction<FirebaseApp>) => {
            state.firebase = action.payload;
        },
        setMessaging: (state, action: PayloadAction<Messaging>) => {
            state.messaging = action.payload;
        },
        markNotificationPromptDecided: (state, action: PayloadAction<void>) => {
            state.notificationPromptDecisionPending = false;
        },
        // Firebase starts only once per page load, so no prompt decision follows a reset.
        resetFirebaseSlice: () => ({...initialState, notificationPromptDecisionPending: false}),
    },
});

export const {setFirebase, setMessaging, markNotificationPromptDecided, resetFirebaseSlice} = slice.actions;
export default slice.reducer;

export const selectFirebase = (state: RootState) => state.firebase.firebase;
export const selectMessaging = (state: RootState) => state.firebase.messaging;
export const selectNotificationPromptDecisionPending = (state: RootState) => state.firebase.notificationPromptDecisionPending;
