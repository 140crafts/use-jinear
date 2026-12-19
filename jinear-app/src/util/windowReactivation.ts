const MINIMUM_AWAY_DURATION_TO_REFRESH_MS = 15_000;

type WindowReactivationListener = () => void;

const reactivationListeners = new Set<WindowReactivationListener>();
let awaySince: number | undefined;

const markAway = () => {
    awaySince ??= Date.now();
};

const markBackAndNotifyIfAwayLongEnough = () => {
    if (document.visibilityState !== "visible" || awaySince === undefined) {
        return;
    }
    const awayDurationMs = Date.now() - awaySince;
    awaySince = undefined;
    if (awayDurationMs >= MINIMUM_AWAY_DURATION_TO_REFRESH_MS && navigator.onLine) {
        reactivationListeners.forEach((listener) => listener());
    }
};

const markAwayOrBackOnVisibilityChange = () => {
    if (document.visibilityState === "visible") {
        markBackAndNotifyIfAwayLongEnough();
    } else {
        markAway();
    }
};

const startWatchingWindow = () => {
    window.addEventListener("blur", markAway);
    window.addEventListener("focus", markBackAndNotifyIfAwayLongEnough);
    document.addEventListener("visibilitychange", markAwayOrBackOnVisibilityChange);
};

const stopWatchingWindow = () => {
    window.removeEventListener("blur", markAway);
    window.removeEventListener("focus", markBackAndNotifyIfAwayLongEnough);
    document.removeEventListener("visibilitychange", markAwayOrBackOnVisibilityChange);
    awaySince = undefined;
};

export const onWindowReactivatedAfterBeingAway = (listener: WindowReactivationListener): (() => void) => {
    if (globalThis.window === undefined) {
        return () => {};
    }
    if (reactivationListeners.size === 0) {
        startWatchingWindow();
    }
    reactivationListeners.add(listener);
    return () => {
        reactivationListeners.delete(listener);
        if (reactivationListeners.size === 0) {
            stopWatchingWindow();
        }
    };
};
