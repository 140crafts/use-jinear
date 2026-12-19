import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {CalendarEventDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {format, isSameDay} from "date-fns";
import React, {useMemo} from "react";
import {IoAdd, IoCalendarClearOutline} from "react-icons/io5";
import AgendaTaskItem from "./agendaTaskItem/AgendaTaskItem";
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
            <AgendaTaskItem task={event.relatedTask}/>
        ) : (
            <NonTaskCalendarEventItem calendarEvent={event} withBottomBorderLine={false}/>
        );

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
            {allDayEvents.map((event) => (
                <div key={event.calendarEventId} className={styles.item}>
                    <div className={styles.itemContent}>{renderEvent(event)}</div>
                </div>
            ))}

            {scheduledEventsSortedByStart.length > 0 &&
                <h4 className={styles.sectionTitle}>{t("calendarDayViewScheduledSectionLabel")}</h4>}
            {scheduledEventsSortedByStart.map((event) => (
                <div key={event.calendarEventId} className={styles.item}>
                    <div className={styles.timeRange}>
                        <div className={styles.startTime}>{formatTimeIfOnViewingDate(event.assignedDate, event.hasPreciseAssignedDate)}</div>
                        <div className={styles.endTime}>{formatTimeIfOnViewingDate(event.dueDate, event.hasPreciseDueDate)}</div>
                    </div>
                    <div className={styles.itemContent}>{renderEvent(event)}</div>
                </div>
            ))}
        </div>
    );
};

export default DayAgenda;
