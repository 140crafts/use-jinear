import {type RefObject, useCallback, useEffect, useState} from "react";

const LONGEST_IGNORED_DISTANCE_IN_PIXELS = 8;

export const useHasMoreToScrollHorizontally = (elementRef: RefObject<HTMLElement | null>) => {
    const [hasMoreOnLeft, setHasMoreOnLeft] = useState(false);
    const [hasMoreOnRight, setHasMoreOnRight] = useState(false);

    const update = useCallback(() => {
        const element = elementRef.current;
        if (!element) {
            return;
        }
        const {scrollLeft, scrollWidth, clientWidth} = element;
        setHasMoreOnLeft(scrollLeft > LONGEST_IGNORED_DISTANCE_IN_PIXELS);
        setHasMoreOnRight(scrollWidth - clientWidth - scrollLeft > LONGEST_IGNORED_DISTANCE_IN_PIXELS);
    }, [elementRef]);

    // No dependency list: a render can change the width of the content, and no scroll or resize event tells about it.
    useEffect(update);

    useEffect(() => {
        const element = elementRef.current;
        if (!element) {
            return;
        }
        const resizeObserver = new ResizeObserver(update);
        resizeObserver.observe(element);
        element.addEventListener("scroll", update, {passive: true});
        return () => {
            resizeObserver.disconnect();
            element.removeEventListener("scroll", update);
        };
    }, [elementRef, update]);

    return {hasMoreOnLeft, hasMoreOnRight};
};
