import {queryStateArrayParser, useQueryState} from "@/hooks/useQueryState";
import type {CalendarEventDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useFilterCalendarEventsQuery} from "@/store/api/calendarEventApi";
import {getOffset, getSize} from "@/util/htmlUtils";
import Logger from "@/util/logger";
import cn from "classnames";
import React, {useEffect, useMemo, useRef} from "react";
import {type ICalendarWeekRowCell, calculateHitMissTable, isDateBetween, isTaskDatesIntersect} from "../../calendarUtils";
import {endOfDay, startOfDay} from "date-fns";
import AllDayTasks from "../../weekView/allDayTasks/AllDayTasks";
import TimelyView from "../../weekView/timelyView/TimelyView";
import WeekDays from "../../weekView/weekDays/WeekDays";
import OverlayLoading from "../overlayLoading/OverlayLoading";
import styles from "./DayspanTimelyView.module.scss";

interface DayspanTimelyViewProps {
    workspace: WorkspaceDto;
    viewingDate: Date;
    periodStart: Date;
    periodEnd: Date;
    days: Date[];
    ghostEvent?: CalendarEventDto;
    detailed?: boolean;
    header?: React.ReactNode;
    overlay?: (eventCount: number | undefined) => React.ReactNode;
}

const logger = Logger("DayspanTimelyView");

const EMPTY_ARRAY: string[] = [];

const DayspanTimelyView: React.FC<DayspanTimelyViewProps> = ({
                                                                 workspace,
                                                                 ghostEvent,
                                                                 viewingDate,
                                                                 periodStart,
                                                                 periodEnd,
                                                                 days,
                                                                 detailed,
                                                                 header,
                                                                 overlay
                                                             }) => {
    const weekViewContainerRef = useRef<HTMLDivElement>(null);
    const hiddenCalendars = useQueryState<string[]>("hiddenCalendars", queryStateArrayParser) || EMPTY_ARRAY;
    const hiddenTeams = useQueryState<string[]>("hiddenTeams", queryStateArrayParser) || EMPTY_ARRAY;
    const taskBoards = useQueryState<string[]>("taskBoards", queryStateArrayParser) || EMPTY_ARRAY;
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser) || EMPTY_ARRAY;
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser) || EMPTY_ARRAY;
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser) || EMPTY_ARRAY;

    const {data: filterResponse, isFetching} = useFilterCalendarEventsQuery({
        workspaceId: workspace?.workspaceId || "",
        taskboardIds: taskBoards,
        assigneeIds,
        collaboratorIds,
        workflowStatusIdList,
        timespanStart: periodStart,
        timespanEnd: periodEnd
    });

    const weekTableWithoutPreciseDates: ICalendarWeekRowCell[][][] | undefined = useMemo(() => {
        if (!filterResponse || !filterResponse.data) {
            return;
        }
        const responseEvents = filterResponse.data.filter((val) => {
            const lookUpSource = val.calendarEventSourceType == "TASK" ? hiddenTeams : hiddenCalendars;
            const lookUpValue =
                val.calendarEventSourceType == "TASK" ? val.relatedTask?.teamId : val.externalCalendarSourceDto?.externalCalendarSourceId;
            return lookUpSource.findIndex((value) => value == lookUpValue) == -1;
        });

        const events = [...responseEvents];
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
    }, [days, filterResponse, ghostEvent, hiddenTeams, hiddenCalendars]);

    const weekTasksWithPreciseDates = useMemo(
        () =>
            filterResponse?.data
                .filter((val) => {
                    const lookUpSource = val.calendarEventSourceType == "TASK" ? hiddenTeams : hiddenCalendars;
                    const lookUpValue =
                        val.calendarEventSourceType == "TASK"
                            ? val.relatedTask?.teamId
                            : val.externalCalendarSourceDto?.externalCalendarSourceId;
                    return lookUpSource.findIndex((value) => value == lookUpValue) == -1;
                })
                .filter((event) => event.hasPreciseAssignedDate || event.hasPreciseDueDate) || [],
        [filterResponse, hiddenTeams, hiddenCalendars]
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
                {header ?? <WeekDays days={days}/>}
                <AllDayTasks days={days} weekTable={weekTableWithoutPreciseDates}/>
                <div className={styles.timelyContainer}>
                    <TimelyView days={days} events={weekTasksWithPreciseDates} detailed={detailed}/>
                    {overlay?.(filterResponse?.data?.filter((event) => isTaskDatesIntersect(event, [startOfDay(viewingDate), endOfDay(viewingDate)])).length)}
                </div>
                <OverlayLoading isFetching={isFetching}/>
            </div>
        </div>
    );
};

export default DayspanTimelyView;
