import {combineReducers, configureStore, type ConfigureStoreOptions, type Middleware} from '@reduxjs/toolkit'
import {setupListeners} from '@reduxjs/toolkit/query'
import {createMigrate, persistReducer, persistStore, type PersistedState} from 'redux-persist'
import localforage from 'localforage'

import {api} from './api/api.ts'
import account, {isSessionEndedAction, isUnauthorizedActionOfAnotherEndpoint, logout} from "@/slice/accountSlice";
import displayPreference, {resetDisplayPreferences} from "@/slice/displayPreferenceSlice";
import firebase, {resetFirebaseSlice} from "@/slice/firebaseSlice";
import modal, {resetModals} from "@/slice/modalSlice";
import noteDrafts, {resetNoteDrafts} from "@/slice/noteDraftsSlice";
import noteNavigation, {resetNoteNavigation} from "@/slice/noteNavigationSlice";
import sseSlice, {resetSseSlice} from "@/slice/sseSlice";
import taskAdditionalData, {resetTaskAdditionalData} from "@/slice/taskAdditionalDataSlice";
import {type TypedUseSelectorHook, useDispatch, useSelector} from "react-redux";
import {makeStoreAccessibleFromWindow} from "@/util/webviewUtils.ts";
import {accountApi} from "@/api/accountApi.ts";
import {rtkQueryErrorLogger} from "@/api/errorMiddleware.ts";
import {isLogoutPending, markLogoutPending} from "@/api/pendingLogout.ts";
import {deleteAllLocalDocs} from "@/components/tiptap/crdt/deleteAllLocalDocs.ts";
import Logger from "@/util/logger";
import {readTaskAttachmentView, storeTaskAttachmentView} from "@/util/taskAttachmentView.ts";
import {onWindowReactivatedAfterBeingAway} from "@/util/windowReactivation.ts";
import {getTranslatedMessage} from "@/locales/useTranslation.ts";
import {toast} from "react-hot-toast";

const logger = Logger("Store");

const createNoopStorage = () => ({
    getItem: () => Promise.resolve(null),
    setItem: (_key: string, value: unknown) => Promise.resolve(value),
    removeItem: () => Promise.resolve(),
})

// Kept module-level so clearLocalforageStorage empties the instance persistence actually
// writes to; localforage.clear() would hit the global default instance instead.
let localforageStore: LocalForage | null = null

const createLocalforageStorage = () => {
    const store = localforage.createInstance({name: 'jinear-app', storeName: 'redux-persist'})
    localforageStore = store
    // Old storage backend; clear it so the stale multi-MB payload doesn't linger.
    window.localStorage.removeItem('persist:jinear-app')
    return store
}

export const clearLocalforageStorage = () =>
    (localforageStore?.clear() ?? Promise.resolve())
        .then(() => {
            logger.log({message: "Database is now empty."});
        })
        .catch((err: unknown) => {
            logger.error({message: "Persist clear failed", err});
        });

export const resetLocalStorage = () => {
    try {
        if (typeof window === "object") {
            // The pending logout flag must survive the clear, or the old session comes back online.
            const logoutPending = isLogoutPending();
            const taskAttachmentView = readTaskAttachmentView();
            window.localStorage.clear();
            storeTaskAttachmentView(taskAttachmentView);
            if (logoutPending) {
                markLogoutPending();
            }
        }
    } catch (error) {
        logger.error({message: "Error on logout clear. local storage", error});
    }
};

const storage =
    globalThis.window === undefined
        ? createNoopStorage()
        : createLocalforageStorage()

const rootReducer = combineReducers({
    [api.reducerPath]: api.reducer,
    account,
    modal,
    displayPreference,
    taskAdditionalData,
    firebase,
    sseSlice,
    noteDrafts,
    noteNavigation,
})

const removeStoredServerAnswers = (state: PersistedState): PersistedState => {
    const {account: _account, [api.reducerPath]: _serverAnswers, ...remainingState} = (state ?? {}) as Record<string, unknown>;
    return remainingState as unknown as PersistedState;
};

const persistConfig = {
    key: 'jinear-app',
    version: 0,
    // Version 0: answers stored before it have the old "team" field names, and a hard refresh does not clear them.
    migrate: createMigrate({0: removeStoredServerAnswers}),
    storage,
    whitelist: ['account', 'displayPreference', 'taskAdditionalData', 'noteDrafts', 'noteNavigation', api.reducerPath],
    throttle: 2000,
    serialize: false,
    deserialize: false,
    writeFailHandler: (error: Error) => logger.error({message: "Persist write failed", error})
}

const persistedReducer = persistReducer(persistConfig, rootReducer)

const checkIfSessionHasEnded = () => {
    void store.dispatch(accountApi.endpoints.me.initiate(undefined, {forceRefetch: true, subscribe: false}));
};

const sessionEndMiddleware: Middleware = (middlewareApi) => (next) => (action) => {
    const hadAccount = (middlewareApi.getState() as RootState).account.current != null;
    const result = next(action);
    if (hadAccount && isUnauthorizedActionOfAnotherEndpoint(action)) {
        checkIfSessionHasEnded();
    }
    if (hadAccount && isSessionEndedAction(action)) {
        toast(getTranslatedMessage("sessionEndedToast"));
        void performLogoutCleanup(store.dispatch);
    }
    return result;
};

export const createStore = (options?: ConfigureStoreOptions["preloadedState"] | undefined) =>
    configureStore({
        reducer: persistedReducer,
        middleware: (getDefaultMiddleware) =>
            getDefaultMiddleware({
                serializableCheck: false
            })
                .concat(api.middleware)
                .concat(rtkQueryErrorLogger)
                .concat(sessionEndMiddleware),
        ...options
    });

export const store = createStore();
export const persistor = persistStore(store)
setupListeners(store.dispatch, (dispatch, {onFocus, onOnline, onOffline}) => {
    if (globalThis.window === undefined) {
        return () => {};
    }
    const dispatchOnline = () => dispatch(onOnline());
    const dispatchOffline = () => dispatch(onOffline());
    window.addEventListener("online", dispatchOnline);
    window.addEventListener("offline", dispatchOffline);
    const stopRefetchingOnReactivation = onWindowReactivatedAfterBeingAway(() => dispatch(onFocus()));
    return () => {
        window.removeEventListener("online", dispatchOnline);
        window.removeEventListener("offline", dispatchOffline);
        stopRefetchingOnReactivation();
    };
})

// Throttled writes can lag behind by up to 2s; drain them when the tab is
// backgrounded or closed (pagehide also covers mobile/PWA bfcache cases).
if (globalThis.window !== undefined) {
    window.addEventListener('pagehide', () => {
        persistor.flush();
    });
}

export type RootState = ReturnType<typeof rootReducer>
export type AppDispatch = typeof store.dispatch
export const useAppDispatch: () => AppDispatch = useDispatch;
export const useTypedSelector: TypedUseSelectorHook<RootState> = useSelector;

makeStoreAccessibleFromWindow(store);

export const resetAllStates = (dispatch: typeof store.dispatch) => {
    dispatch(logout());
    dispatch(resetModals());
    dispatch(resetDisplayPreferences());
    dispatch(resetTaskAdditionalData());
    dispatch(resetNoteDrafts());
    dispatch(resetNoteNavigation());
    dispatch(resetFirebaseSlice());
    dispatch(resetSseSlice());
    dispatch(api.util.resetApiState());
};

/**
 * The one local-cleanup path for leaving an account: explicit logout, account deletion and a session that ends with a 401.
 * Every entry point must call this, otherwise the previous user's notes stay readable on disk.
 *
 * Order is deliberate: doc keys are read before the reset wipes them, and the reset itself runs
 * before the delete so PendingDraftSubmitter can't resurrect a doc database mid-wipe (it recreates
 * one via readLocalDocState for any draft still in `pending`).
 */
export const performLogoutCleanup = async (dispatch: typeof store.dispatch) => {
    const {pending, docKeyAliases} = (store.getState() as RootState).noteDrafts;
    const knownDocKeys = [
        ...Object.keys(pending),
        ...Object.keys(docKeyAliases),
        ...Object.values(docKeyAliases)
    ];

    resetAllStates(dispatch);
    resetLocalStorage();
    await clearLocalforageStorage();
    await deleteAllLocalDocs(knownDocKeys);
};
