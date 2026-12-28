import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {queryStateShortDateParser, useQueryState} from "@/hooks/useQueryState";
import useWindowSize from "@/hooks/useWindowSize";
import {useWorkspaceLastSelectedProjectOrFirstProject} from "@/hooks/useWorkspaceLastSelectedProjectOrFirstProject";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {popNewTaskModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {format, startOfDay} from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo} from "react";
import {IoAdd} from "react-icons/io5";
import {computeWeekViewPeriod, filterEventsThatIntersectDay} from "../calendarUtils";
import DayspanTimelyView from "../common/dayspanTimelyView/DayspanTimelyView";
import {useFilteredCalendarEvents} from "../common/useFilteredCalendarEvents";
import {useGhostEvent} from "../context/CalendarContext";
import DayAgenda from "./dayAgenda/DayAgenda";
import styles from "./DayView.module.scss";
import WeekAgenda from "./weekAgenda/WeekAgenda";
import WeekDays from "./weekDays/WeekDays";

interface DayViewProps {
    workspace: WorkspaceDto;
}

const DayView: React.FC<DayViewProps> = ({workspace}) => {
    const {t, dateFnsLocale} = useTranslation();
    const dispatch = useAppDispatch();
    const ghostEvent = useGhostEvent();
    const {isTablet, width: windowWidth} = useWindowSize();
    const isWindowWidthMeasured = windowWidth !== undefined;
    const defaultDate = useMemo(() => startOfDay(new Date()), []);
    const viewingDate = useQueryState<Date>("viewingDate", queryStateShortDateParser) || defaultDate;
    const viewingDays = useMemo(() => [viewingDate], [viewingDate]);

    const {periodStart, periodEnd, days: weekDays} = useMemo(() => computeWeekViewPeriod(viewingDate), [viewingDate]);

    const lastSelectedProjectOrFirstProject = useWorkspaceLastSelectedProjectOrFirstProject(workspace?.workspaceId);

    const {eventsOfVisibleProjectsAndCalendars, isFetching} = useFilteredCalendarEvents({
        workspaceId: workspace?.workspaceId,
        periodStart,
        periodEnd
    });

    const viewingDayEvents = useMemo(
        () => filterEventsThatIntersectDay(eventsOfVisibleProjectsAndCalendars, viewingDate),
        [eventsOfVisibleProjectsAndCalendars, viewingDate]
    );

    const eventCountsByDayTime = useMemo(
        () => Object.fromEntries(weekDays.map((day) => [day.getTime(), filterEventsThatIntersectDay(eventsOfVisibleProjectsAndCalendars, day)?.length ?? 0])),
        [weekDays, eventsOfVisibleProjectsAndCalendars]
    );

    const eventCountLabel =
        viewingDayEvents?.length == 1
            ? t("calendarDayViewSingleEventCountLabel")
            : t("calendarDayViewEventCountLabel").replace("${count}", `${viewingDayEvents?.length ?? 0}`);

    const popNewTaskModalWithAssignedDatePreSelected = (assignedDate: Date) => {
        dispatch(popNewTaskModal({
            visible: true,
            workspace,
            project: lastSelectedProjectOrFirstProject,
            initialAssignedDate: assignedDate
        }));
    };

    const popNewTaskModalWithViewingDatePreSelected = () => popNewTaskModalWithAssignedDatePreSelected(viewingDate);

    return (
        <div className={styles.container}>
            <WeekDays days={weekDays} eventCountsByDayTime={eventCountsByDayTime}/>
            {isTablet && isWindowWidthMeasured && (
                <WeekAgenda
                    key={periodStart.getTime()}
                    workspace={workspace}
                    periodStart={periodStart}
                    periodEnd={periodEnd}
                    days={weekDays}
                    viewingDate={viewingDate}
                    onNewTaskClick={popNewTaskModalWithAssignedDatePreSelected}
                />
            )}
            {!isTablet && (
                <>
                    <div className={styles.dayTitleRow}>
                        <div className={styles.dayTitle}>
                            <h2 className={styles.weekday}>{format(viewingDate, "EEEE", {locale: dateFnsLocale})}</h2>
                            <span className={styles.date}>{format(viewingDate, "d MMMM yyyy", {locale: dateFnsLocale})}</span>
                            {!isFetching && !!viewingDayEvents?.length && <span className={styles.eventCount}>{eventCountLabel}</span>}
                        </div>
                        <Button
                            onClick={popNewTaskModalWithViewingDatePreSelected}
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short}
                            className={styles.newTaskButton}
                        >
                            <IoAdd/>
                            {t("calendarDayViewNewTaskButton")}
                        </Button>
                    </div>
                    <div className={styles.gridAndAgenda}>
                        <div className={styles.grid}>
                            <DayspanTimelyView
                                workspace={workspace}
                                ghostEvent={ghostEvent}
                                viewingDate={viewingDate}
                                periodStart={periodStart}
                                periodEnd={periodEnd}
                                days={viewingDays}
                                withDayHeaders={false}
                            />
                        </div>
                        <div className={styles.agenda}>
                            <DayAgenda
                                viewingDate={viewingDate}
                                viewingDayEvents={viewingDayEvents}
                                isFetching={isFetching}
                                onNewTaskClick={popNewTaskModalWithViewingDatePreSelected}
                            />
                        </div>
                    </div>
                </>
            )}
        </div>
    );
};

export default DayView;
