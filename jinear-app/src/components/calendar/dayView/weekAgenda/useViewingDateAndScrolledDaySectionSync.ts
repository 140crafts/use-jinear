import {queryStateDateToShortDateConverter, useSetQueryState} from "@/hooks/useQueryState";
import {type RefObject, useEffect, useLayoutEffect, useRef} from "react";
import {useLocation, useNavigationType} from "react-router-dom";

export const DAY_SECTION_DAY_TIME_ATTRIBUTE = "data-day-time";

const DAY_SECTION_TOP_TOLERANCE_IN_PIXELS = 2;
const VIEWING_DATE_SET_FROM_SCROLL_LOCATION_STATE = {isViewingDateSetFromWeekAgendaScroll: true};

const findDaySectionAtScrollerTop = (scroller: HTMLElement) => {
    const daySections = Array.from(scroller.querySelectorAll<HTMLElement>(`[${DAY_SECTION_DAY_TIME_ATTRIBUTE}]`));
    const daySectionsAtScrollerTopOrAbove = daySections.filter(
        (daySection) => daySection.offsetTop <= scroller.scrollTop + DAY_SECTION_TOP_TOLERANCE_IN_PIXELS
    );
    return daySectionsAtScrollerTopOrAbove[daySectionsAtScrollerTopOrAbove.length - 1] ?? daySections[0];
};

export const useViewingDateAndScrolledDaySectionSync = (
    scrollerRef: RefObject<HTMLElement | null>,
    viewingDate: Date,
    isDaySectionContentLoaded: boolean
) => {
    const setQueryState = useSetQueryState();
    const location = useLocation();
    const navigationType = useNavigationType();
    const viewingDayTime = viewingDate.getTime();
    const setQueryStateRef = useRef(setQueryState);
    const viewingDayTimeRef = useRef(viewingDayTime);
    const isViewingDaySectionScrolledToTopOnceRef = useRef(false);
    const isViewingDateSetFromScroll =
        location.state?.isViewingDateSetFromWeekAgendaScroll === true && navigationType != "POP";

    useLayoutEffect(() => {
        setQueryStateRef.current = setQueryState;
        viewingDayTimeRef.current = viewingDayTime;
    });

    useLayoutEffect(() => {
        const scroller = scrollerRef.current;
        if (!scroller || (isViewingDaySectionScrolledToTopOnceRef.current && isViewingDateSetFromScroll)) {
            return;
        }
        const viewingDaySection = scroller.querySelector<HTMLElement>(
            `[${DAY_SECTION_DAY_TIME_ATTRIBUTE}="${viewingDayTime}"]`
        );
        const isFirstScrollToViewingDaySection = !isViewingDaySectionScrolledToTopOnceRef.current;
        const isAnotherDaySectionAtScrollerTop = viewingDaySection != findDaySectionAtScrollerTop(scroller);
        if (viewingDaySection && (isFirstScrollToViewingDaySection || isAnotherDaySectionAtScrollerTop)) {
            scroller.scrollTop = viewingDaySection.offsetTop;
        }
        isViewingDaySectionScrolledToTopOnceRef.current = true;
    }, [scrollerRef, viewingDayTime, isDaySectionContentLoaded, isViewingDateSetFromScroll]);

    useEffect(() => {
        const scroller = scrollerRef.current;
        if (!scroller) {
            return;
        }
        const setViewingDateToDayScrolledToTop = () => {
            const dayTimeScrolledToTop = Number(findDaySectionAtScrollerTop(scroller)?.getAttribute(DAY_SECTION_DAY_TIME_ATTRIBUTE));
            if (!dayTimeScrolledToTop || dayTimeScrolledToTop == viewingDayTimeRef.current) {
                return;
            }
            viewingDayTimeRef.current = dayTimeScrolledToTop;
            setQueryStateRef.current("viewingDate", queryStateDateToShortDateConverter(new Date(dayTimeScrolledToTop)), {
                replace: true,
                state: VIEWING_DATE_SET_FROM_SCROLL_LOCATION_STATE
            });
        };
        scroller.addEventListener("scroll", setViewingDateToDayScrolledToTop, {passive: true});
        return () => scroller.removeEventListener("scroll", setViewingDateToDayScrolledToTop);
    }, [scrollerRef]);
};
