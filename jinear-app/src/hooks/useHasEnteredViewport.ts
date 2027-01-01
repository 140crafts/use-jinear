import {type RefObject, useEffect, useState} from "react";

export const useHasEnteredViewport = (elementRef: RefObject<HTMLElement | null>) => {
    const [hasEnteredViewport, setHasEnteredViewport] = useState(false);

    useEffect(() => {
        const element = elementRef.current;
        if (!element || hasEnteredViewport) {
            return;
        }
        const observer = new IntersectionObserver((entries) => {
            if (entries.some(entry => entry.isIntersecting)) {
                setHasEnteredViewport(true);
            }
        });
        observer.observe(element);
        return () => observer.disconnect();
    }, [elementRef, hasEnteredViewport]);

    return hasEnteredViewport;
};
