import {type TouchEvent, useRef} from "react";

interface HorizontalSwipeHandlers {
    onSwipeLeft: () => void;
    onSwipeRight: () => void;
}

const MIN_SWIPE_DISTANCE_IN_PIXELS = 50;
const MIN_HORIZONTAL_TO_VERTICAL_RATIO = 1.5;
const ELEMENTS_WITH_THEIR_OWN_HORIZONTAL_DRAG = "video, audio";

const isPageZoomedIn = () => (window.visualViewport?.scale ?? 1) > 1;

export const useHorizontalSwipe = ({onSwipeLeft, onSwipeRight}: HorizontalSwipeHandlers) => {
    const startOfSwipeRef = useRef<{ clientX: number, clientY: number } | null>(null);

    const onTouchStart = (event: TouchEvent<HTMLElement>) => {
        const canStartSwipe = event.touches.length == 1 && !isPageZoomedIn() &&
            !(event.target as HTMLElement).closest(ELEMENTS_WITH_THEIR_OWN_HORIZONTAL_DRAG);
        startOfSwipeRef.current = canStartSwipe
            ? {clientX: event.touches[0].clientX, clientY: event.touches[0].clientY}
            : null;
    };

    const onTouchEnd = (event: TouchEvent<HTMLElement>) => {
        const startOfSwipe = startOfSwipeRef.current;
        startOfSwipeRef.current = null;
        if (!startOfSwipe) {
            return;
        }
        const touch = event.changedTouches[0];
        const distanceX = touch.clientX - startOfSwipe.clientX;
        const distanceY = touch.clientY - startOfSwipe.clientY;
        const isHorizontalSwipe = Math.abs(distanceX) >= MIN_SWIPE_DISTANCE_IN_PIXELS &&
            Math.abs(distanceX) >= Math.abs(distanceY) * MIN_HORIZONTAL_TO_VERTICAL_RATIO;
        if (isHorizontalSwipe) {
            (distanceX < 0 ? onSwipeLeft : onSwipeRight)();
        }
    };

    const onTouchCancel = () => {
        startOfSwipeRef.current = null;
    };

    return {onTouchStart, onTouchEnd, onTouchCancel};
};
