import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {queryStateShortDateParser, useQueryState} from "@/hooks/useQueryState";
import useWindowSize from "@/hooks/useWindowSize";
import {useWorkspaceLastSelectedTeamOrFirstTeam} from "@/hooks/useWorkspaceLastSelectedTeamOrFirstTeam";
import type {CalendarEventDto, WorkspaceDto} from "@/model/be/jinear-core";
import {popNewTaskModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {endOfDay, format, startOfDay} from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo} from "react";
import {IoAdd} from "react-icons/io5";
import {computeWeekViewPeriod, isTaskDatesIntersect} from "../calendarUtils";
import DayspanTimelyView from "../common/dayspanTimelyView/DayspanTimelyView";
import OverlayLoading from "../common/overlayLoading/OverlayLoading";
import {useFilteredCalendarEvents} from "../common/useFilteredCalendarEvents";
import {useGhostEvent} from "../context/CalendarContext";
import DayAgenda from "./dayAgenda/DayAgenda";
import styles from "./DayView.module.scss";
import WeekDays from "./weekDays/WeekDays";

interface DayViewProps {
    workspace: WorkspaceDto;
}

const eventsOfDay = (events: CalendarEventDto[] | undefined, day: Date) =>
    events?.filter((event) => isTaskDatesIntersect(event, [startOfDay(day), endOfDay(day)]));

const DayView: React.FC<DayViewProps> = ({workspace}) => {
    const {t, dateFnsLocale} = useTranslation();
    const dispatch = useAppDispatch();
    const ghostEvent = useGhostEvent();
    const {isTablet} = useWindowSize();
    const defaultDate = useMemo(() => startOfDay(new Date()), []);
    const viewingDate = useQueryState<Date>("viewingDate", queryStateShortDateParser) || defaultDate;
    const viewingDays = useMemo(() => [viewingDate], [viewingDate]);

    const {periodStart, periodEnd, days: weekDays} = useMemo(() => computeWeekViewPeriod(viewingDate), [viewingDate]);

    const lastSelectedTeamOrFirstTeam = useWorkspaceLastSelectedTeamOrFirstTeam(workspace?.workspaceId);

    const {eventsOfVisibleTeamsAndCalendars, isFetching} = useFilteredCalendarEvents({
        workspaceId: workspace?.workspaceId,
        periodStart,
        periodEnd
    });

    const viewingDayEvents = useMemo(
        () => eventsOfDay(eventsOfVisibleTeamsAndCalendars, viewingDate),
        [eventsOfVisibleTeamsAndCalendars, viewingDate]
    );

    const eventCountsByDayTime = useMemo(
        () => Object.fromEntries(weekDays.map((day) => [day.getTime(), eventsOfDay(eventsOfVisibleTeamsAndCalendars, day)?.length ?? 0])),
        [weekDays, eventsOfVisibleTeamsAndCalendars]
    );

    const eventCountLabel =
        viewingDayEvents?.length == 1
            ? t("calendarDayViewSingleEventCountLabel")
            : t("calendarDayViewEventCountLabel").replace("${count}", `${viewingDayEvents?.length ?? 0}`);

    const popNewTaskModalWithAssignedDatePreSelected = () => {
        dispatch(popNewTaskModal({
            visible: true,
            workspace,
            team: lastSelectedTeamOrFirstTeam,
            initialAssignedDate: viewingDate
        }));
    };

    return (
        <div className={styles.container}>
            <WeekDays days={weekDays} eventCountsByDayTime={eventCountsByDayTime}/>
            <div className={styles.dayTitleRow}>
                <div className={styles.dayTitle}>
                    <h2 className={styles.weekday}>{format(viewingDate, "EEEE", {locale: dateFnsLocale})}</h2>
                    <span className={styles.date}>{format(viewingDate, "d MMMM yyyy", {locale: dateFnsLocale})}</span>
                    {!isFetching && !!viewingDayEvents?.length && <span className={styles.eventCount}>{eventCountLabel}</span>}
                </div>
                <Button
                    onClick={popNewTaskModalWithAssignedDatePreSelected}
                    variant={ButtonVariants.filled}
                    heightVariant={ButtonHeight.short}
                    className={styles.newTaskButton}
                >
                    <IoAdd/>
                    {t("calendarDayViewNewTaskButton")}
                </Button>
            </div>
            <div className={styles.gridAndAgenda}>
                {!isTablet && (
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
                )}
                <div className={styles.agenda}>
                    <DayAgenda
                        viewingDate={viewingDate}
                        viewingDayEvents={viewingDayEvents}
                        isFetching={isFetching}
                        onNewTaskClick={popNewTaskModalWithAssignedDatePreSelected}
                    />
                    {isTablet && <OverlayLoading isFetching={isFetching}/>}
                </div>
            </div>
        </div>
    );
};

export default DayView;
