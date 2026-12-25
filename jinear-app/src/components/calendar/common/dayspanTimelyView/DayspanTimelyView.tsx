import type {CalendarEventDto, WorkspaceDto} from "@/model/be/jinear-core";
import {getOffset, getSize} from "@/util/htmlUtils";
import Logger from "@/util/logger";
import cn from "classnames";
import React, {useEffect, useMemo, useRef} from "react";
import {type ICalendarWeekRowCell, calculateHitMissTable, isDateBetween} from "../../calendarUtils";
import AllDayTasks from "../../weekView/allDayTasks/AllDayTasks";
import TimelyView from "../../weekView/timelyView/TimelyView";
import WeekDays from "../../weekView/weekDays/WeekDays";
import OverlayLoading from "../overlayLoading/OverlayLoading";
import {useFilteredCalendarEvents} from "../useFilteredCalendarEvents";
import styles from "./DayspanTimelyView.module.scss";

interface DayspanTimelyViewProps {
    workspace: WorkspaceDto;
    viewingDate: Date;
    periodStart: Date;
    periodEnd: Date;
    days: Date[];
    ghostEvent?: CalendarEventDto;
    withDayHeaders?: boolean;
}

const logger = Logger("DayspanTimelyView");

const DayspanTimelyView: React.FC<DayspanTimelyViewProps> = ({
                                                                 workspace,
                                                                 ghostEvent,
                                                                 viewingDate,
                                                                 periodStart,
                                                                 periodEnd,
                                                                 days,
                                                                 withDayHeaders = true
                                                             }) => {
    const weekViewContainerRef = useRef<HTMLDivElement>(null);
    const {eventsOfVisibleProjectsAndCalendars, isFetching} = useFilteredCalendarEvents({
        workspaceId: workspace?.workspaceId,
        periodStart,
        periodEnd
    });

    const weekTableWithoutPreciseDates: ICalendarWeekRowCell[][][] | undefined = useMemo(() => {
        if (!eventsOfVisibleProjectsAndCalendars) {
            return;
        }
        const events = [...eventsOfVisibleProjectsAndCalendars];
        if (ghostEvent) {
            events.unshift(ghostEvent);
        }

        return calculateHitMissTable({
            events,
            days,
            excludePreciseAssignedDates: true,
            excludePreciseDueDates: true,
            rowCount: 1
        });
    }, [days, eventsOfVisibleProjectsAndCalendars, ghostEvent]);

    const weekTasksWithPreciseDates = useMemo(
        () =>
            eventsOfVisibleProjectsAndCalendars?.filter((event) => event.hasPreciseAssignedDate || event.hasPreciseDueDate) || [],
        [eventsOfVisibleProjectsAndCalendars]
    );

    useEffect(() => {
        setTimeout(() => {
            const todayTitle = document.getElementById("calendar-weekday-title-today");
            const currentTimeLine = document.getElementById("calendar-week-view-current-time-line");
            logger.log({daySpanTimelyView: "onScroll effect", todayTitle, currentTimeLine, viewingDate});

            if (viewingDate && isDateBetween(periodStart, viewingDate, periodEnd)) {
                if (todayTitle && currentTimeLine) {
                    const currentTimeLineOffset = getOffset(currentTimeLine);
                    window.scrollTo(currentTimeLineOffset);
                }
            }
        }, 500);
    }, [periodStart?.getTime(), viewingDate?.getTime(), periodEnd?.getTime(), JSON.stringify(ghostEvent)]);

    return (
        <div ref={weekViewContainerRef} className={styles.weekViewContainer}>
            <div className={cn(styles.weekViewContentContainer)}>
                {withDayHeaders && <WeekDays days={days}/>}
                <AllDayTasks days={days} weekTable={weekTableWithoutPreciseDates}/>
                <TimelyView days={days} events={weekTasksWithPreciseDates}/>
                <OverlayLoading isFetching={isFetching}/>
            </div>
        </div>
    );
};

export default DayspanTimelyView;
