import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TaskRow from "@/components/taskRow/TaskRow";
import type {CalendarEventDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {format, isSameDay} from "date-fns";
import React, {useMemo} from "react";
import {IoAdd, IoCalendarClearOutline} from "react-icons/io5";
import NonTaskCalendarEventItem from "./nonTaskCalendarEventItem/NonTaskCalendarEventItem";
import styles from "./DayAgenda.module.scss";

interface DayAgendaProps {
    viewingDate: Date;
    viewingDayEvents?: CalendarEventDto[];
    isFetching: boolean;
    onNewTaskClick: () => void;
}

const hasPreciseTime = (event: CalendarEventDto) => event.hasPreciseAssignedDate || event.hasPreciseDueDate;

const startTimeOf = (event: CalendarEventDto) => new Date(event.assignedDate ?? event.dueDate).getTime();

const DayAgenda: React.FC<DayAgendaProps> = ({viewingDate, viewingDayEvents, isFetching, onNewTaskClick}) => {
    const {t, dateFnsLocale} = useTranslation();

    const allDayEvents = useMemo(() => viewingDayEvents?.filter((event) => !hasPreciseTime(event)) ?? [], [viewingDayEvents]);
    const scheduledEventsSortedByStart = useMemo(
        () => viewingDayEvents?.filter(hasPreciseTime).sort((a, b) => startTimeOf(a) - startTimeOf(b)) ?? [],
        [viewingDayEvents]
    );

    const formatTimeIfOnViewingDate = (date: Date | undefined, isPrecise: boolean) =>
        date && isPrecise && isSameDay(new Date(date), viewingDate) ? format(new Date(date), t("timeFormat")) : "";

    const renderEvent = (event: CalendarEventDto) =>
        event.calendarEventSourceType == "TASK" && event.relatedTask ? (
            <TaskRow task={event.relatedTask} withBottomBorderLine={false} customFieldValuesAreShown/>
        ) : (
            <NonTaskCalendarEventItem calendarEvent={event} withBottomBorderLine={false}/>
        );

    const renderItemWithTimeRangeOnTop = (event: CalendarEventDto) => {
        const startTime = formatTimeIfOnViewingDate(event.assignedDate, event.hasPreciseAssignedDate);
        const endTime = formatTimeIfOnViewingDate(event.dueDate, event.hasPreciseDueDate);
        return (
            <div key={event.calendarEventId} className={styles.item}>
                {(startTime || endTime) && (
                    <div className={styles.timeRange}>
                        {startTime && <span className={styles.startTime}>{startTime}</span>}
                        {startTime && endTime && <span className={styles.endTime}>-</span>}
                        {endTime && <span className={styles.endTime}>{endTime}</span>}
                    </div>
                )}
                {renderEvent(event)}
            </div>
        );
    };

    return (
        <div className={styles.container}>
            {!isFetching && viewingDayEvents?.length === 0 && (
                <div className={styles.emptyDay}>
                    <IoCalendarClearOutline size={24}/>
                    <h3>
                        {t("calendarDayViewNothingPlannedLabel").replace("${weekday}", format(viewingDate, "EEEE", {locale: dateFnsLocale}))}
                    </h3>
                    <Button onClick={onNewTaskClick} variant={ButtonVariants.contrast} heightVariant={ButtonHeight.short}>
                        <IoAdd/>
                        {t("calendarDayViewNewTaskButton")}
                    </Button>
                </div>
            )}

            {allDayEvents.length > 0 && <h4 className={styles.sectionTitle}>{t("calendarWeekViewAllDayLabel")}</h4>}
            {allDayEvents.map(renderItemWithTimeRangeOnTop)}

            {scheduledEventsSortedByStart.length > 0 &&
                <h4 className={styles.sectionTitle}>{t("calendarDayViewScheduledSectionLabel")}</h4>}
            {scheduledEventsSortedByStart.map(renderItemWithTimeRangeOnTop)}
        </div>
    );
};

export default DayAgenda;
