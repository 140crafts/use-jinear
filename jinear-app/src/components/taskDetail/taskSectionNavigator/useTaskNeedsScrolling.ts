import {type RefObject, useLayoutEffect, useState} from "react";
import {retrieveScrollContainer} from "./retrieveScrollContainer";

const ROUNDING_TOLERANCE_PX = 1;

const heightTakenByNavigator = (navigator: HTMLElement | null, taskLayout: HTMLElement) =>
    navigator ? navigator.offsetHeight + parseFloat(getComputedStyle(taskLayout).rowGap) : 0;

export const useTaskNeedsScrolling = (
    taskLayoutRef: RefObject<HTMLElement | null>,
    navigatorRef: RefObject<HTMLElement | null>
) => {
    const [taskNeedsScrolling, setTaskNeedsScrolling] = useState(false);

    useLayoutEffect(() => {
        const taskLayout = taskLayoutRef.current;
        if (!taskLayout) {
            return;
        }
        // Measured without the navigator, else showing and hiding it would change the result and it would flicker.
        const update = () => {
            const scrollContainer = retrieveScrollContainer(taskLayout);
            const contentHeight = scrollContainer.scrollHeight - heightTakenByNavigator(navigatorRef.current, taskLayout);
            const heightOutsideView = contentHeight - scrollContainer.clientHeight;
            setTaskNeedsScrolling((neededScrolling) =>
                heightOutsideView > (neededScrolling ? -ROUNDING_TOLERANCE_PX : ROUNDING_TOLERANCE_PX)
            );
        };
        const taskLayoutResizeObserver = new ResizeObserver(update);
        taskLayoutResizeObserver.observe(taskLayout);
        window.addEventListener("resize", update);
        update();
        return () => {
            taskLayoutResizeObserver.disconnect();
            window.removeEventListener("resize", update);
        };
    }, [taskLayoutRef, navigatorRef]);

    return taskNeedsScrolling;
};
