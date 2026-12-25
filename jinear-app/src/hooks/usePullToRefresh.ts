import {useEffect, useRef, useState} from "react";
import {SCOPE_ATTRIBUTE} from "@/keyboard/keymap";
import {ITEM_INDEX_ATTRIBUTE as POINTER_DRAG_TO_REORDER_ITEM_ATTRIBUTE} from "@/hooks/usePointerDragToReorder";

export const PULL_DISTANCE_TO_REFRESH_IN_PIXELS = 64;
const MAX_PULL_DISTANCE_IN_PIXELS = 96;
const FINGER_MOVE_DISTANCE_TO_START_PULL_IN_PIXELS = 10;
const PULL_DISTANCE_PER_FINGER_MOVE = 0.5;
const LONG_PRESS_THAT_STARTS_A_DRAG_IN_MILLISECONDS = 250;
const TEXT_INPUT_SELECTOR = "input, textarea, select";
const DRAG_ITEM_SELECTOR = `[draggable="true"], [${POINTER_DRAG_TO_REORDER_ITEM_ATTRIBUTE}]`;
const OPEN_MODAL_OR_CONTEXT_MENU_SELECTOR = `[${SCOPE_ATTRIBUTE}]`;

interface TouchThatCanPull {
    startClientX: number;
    startClientY: number;
    startTimeInMilliseconds: number;
    startedOnDragItem: boolean;
    isPulling: boolean;
}

interface UsePullToRefreshProps {
    canStartPull: boolean;
    onPullReleasedPastRefreshDistance: () => void;
}

const isInTextEditor = (element: Element) =>
    element.closest(TEXT_INPUT_SELECTOR) != null || (element instanceof HTMLElement && element.isContentEditable);

const isInVerticalInnerScrollArea = (element: Element) => {
    for (let current: Element | null = element; current && current != document.body; current = current.parentElement) {
        const {overflowY} = getComputedStyle(current);
        if ((overflowY == "auto" || overflowY == "scroll") && current.scrollHeight > current.clientHeight) {
            return true;
        }
    }
    return false;
};

const isPageAtTop = () => window.scrollY <= 0;

const touchCanStartPull = (target: EventTarget | null) =>
    target instanceof Element &&
    isPageAtTop() &&
    document.querySelector(OPEN_MODAL_OR_CONTEXT_MENU_SELECTOR) == null &&
    !isInTextEditor(target) &&
    !isInVerticalInnerScrollArea(target);

const pullDistanceOfFingerMove = (fingerMoveDownInPixels: number) =>
    Math.min(
        Math.max(0, (fingerMoveDownInPixels - FINGER_MOVE_DISTANCE_TO_START_PULL_IN_PIXELS) * PULL_DISTANCE_PER_FINGER_MOVE),
        MAX_PULL_DISTANCE_IN_PIXELS
    );

const usePullToRefresh = ({canStartPull, onPullReleasedPastRefreshDistance}: UsePullToRefreshProps) => {
    const [pullDistance, setPullDistance] = useState(0);
    const pullDistanceRef = useRef(0);
    const touchThatCanPullRef = useRef<TouchThatCanPull | null>(null);
    const latestPropsRef = useRef({canStartPull, onPullReleasedPastRefreshDistance});

    useEffect(() => {
        latestPropsRef.current = {canStartPull, onPullReleasedPastRefreshDistance};
    }, [canStartPull, onPullReleasedPastRefreshDistance]);

    useEffect(() => {
        const changePullDistance = (distance: number) => {
            pullDistanceRef.current = distance;
            setPullDistance(distance);
        };

        const forgetTouch = () => {
            touchThatCanPullRef.current = null;
            changePullDistance(0);
        };

        const onTouchStart = (event: TouchEvent) => {
            forgetTouch();
            if (event.touches.length != 1 || !latestPropsRef.current.canStartPull || !touchCanStartPull(event.target)) {
                return;
            }
            const [touch] = event.touches;
            touchThatCanPullRef.current = {
                startClientX: touch.clientX,
                startClientY: touch.clientY,
                startTimeInMilliseconds: performance.now(),
                startedOnDragItem: (event.target as Element).closest(DRAG_ITEM_SELECTOR) != null,
                isPulling: false
            };
        };

        const onTouchMove = (event: TouchEvent) => {
            const touchThatCanPull = touchThatCanPullRef.current;
            if (!touchThatCanPull) {
                return;
            }
            if (event.touches.length != 1 || !isPageAtTop()) {
                forgetTouch();
                return;
            }
            const [touch] = event.touches;
            const fingerMoveDown = touch.clientY - touchThatCanPull.startClientY;
            if (!touchThatCanPull.isPulling) {
                const fingerMoveSideways = Math.abs(touch.clientX - touchThatCanPull.startClientX);
                if (Math.hypot(fingerMoveSideways, fingerMoveDown) < FINGER_MOVE_DISTANCE_TO_START_PULL_IN_PIXELS) {
                    return;
                }
                const isLongPressOnDragItem = touchThatCanPull.startedOnDragItem &&
                    performance.now() - touchThatCanPull.startTimeInMilliseconds >= LONG_PRESS_THAT_STARTS_A_DRAG_IN_MILLISECONDS;
                if (fingerMoveDown <= fingerMoveSideways || isLongPressOnDragItem) {
                    forgetTouch();
                    return;
                }
                touchThatCanPull.isPulling = true;
            }
            changePullDistance(pullDistanceOfFingerMove(fingerMoveDown));
        };

        const onTouchEnd = () => {
            const releasedPastRefreshDistance = touchThatCanPullRef.current?.isPulling &&
                pullDistanceRef.current >= PULL_DISTANCE_TO_REFRESH_IN_PIXELS;
            forgetTouch();
            if (releasedPastRefreshDistance) {
                latestPropsRef.current.onPullReleasedPastRefreshDistance();
            }
        };

        window.addEventListener("touchstart", onTouchStart, {passive: true});
        window.addEventListener("touchmove", onTouchMove, {passive: true});
        window.addEventListener("touchend", onTouchEnd);
        window.addEventListener("touchcancel", forgetTouch);
        document.addEventListener("dragstart", forgetTouch);
        return () => {
            window.removeEventListener("touchstart", onTouchStart);
            window.removeEventListener("touchmove", onTouchMove);
            window.removeEventListener("touchend", onTouchEnd);
            window.removeEventListener("touchcancel", forgetTouch);
            document.removeEventListener("dragstart", forgetTouch);
        };
    }, []);

    return {
        pullDistance,
        isPulledPastRefreshDistance: pullDistance >= PULL_DISTANCE_TO_REFRESH_IN_PIXELS
    };
};

export default usePullToRefresh;
