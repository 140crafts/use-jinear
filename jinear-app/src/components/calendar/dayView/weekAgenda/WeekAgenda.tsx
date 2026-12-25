import Button, {ButtonHeight} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {addDays, format} from "date-fns";
import React, {useMemo, useRef} from "react";
import {IoAdd, IoChevronDown, IoChevronUp} from "react-icons/io5";
import {filterEventsThatIntersectDay} from "../../calendarUtils";
import OverlayLoading from "../../common/overlayLoading/OverlayLoading";
import {useFilteredCalendarEvents} from "../../common/useFilteredCalendarEvents";
import DayAgenda from "../dayAgenda/DayAgenda";
import AdjacentWeekButton from "./adjacentWeekButton/AdjacentWeekButton";
import {useElementDocumentTopCssVariable} from "./useElementDocumentTopCssVariable";
import {DAY_SECTION_DAY_TIME_ATTRIBUTE, useViewingDateAndScrolledDaySectionSync} from "./useViewingDateAndScrolledDaySectionSync";
import styles from "./WeekAgenda.module.scss";

interface WeekAgendaProps {
    workspace: WorkspaceDto;
    periodStart: Date;
    periodEnd: Date;
    days: Date[];
    viewingDate: Date;
    onNewTaskClick: (assignedDate: Date) => void;
}

const WeekAgenda: React.FC<WeekAgendaProps> = ({workspace, periodStart, periodEnd, days, viewingDate, onNewTaskClick}) => {
    const {t, dateFnsLocale} = useTranslation();
    const scrollerRef = useRef<HTMLDivElement>(null);

    const {eventsOfVisibleProjectsAndCalendars, isFetching} = useFilteredCalendarEvents({
        workspaceId: workspace?.workspaceId,
        periodStart,
        periodEnd
    });

    const eventsByDayTime = useMemo(
        () => new Map(days.map((day) => [day.getTime(), filterEventsThatIntersectDay(eventsOfVisibleProjectsAndCalendars, day)])),
        [days, eventsOfVisibleProjectsAndCalendars]
    );

    useElementDocumentTopCssVariable(scrollerRef, "--week-agenda-scroller-document-top");
    useViewingDateAndScrolledDaySectionSync(scrollerRef, viewingDate, eventsOfVisibleProjectsAndCalendars != null);

    const firstDay = days[0];
    const lastDay = days[days.length - 1];
    const lastDayOfPreviousWeek = addDays(firstDay, -1);
    const firstDayOfNextWeek = addDays(lastDay, 1);

    const eventCountLabelOf = (eventCount: number) =>
        eventCount == 1
            ? t("calendarDayViewSingleEventCountLabel")
            : t("calendarDayViewEventCountLabel").replace("${count}", `${eventCount}`);

    return (
        <div ref={scrollerRef} className={styles.scroller}>
            <div className={styles.previousWeekButtonRow}>
                <AdjacentWeekButton
                    label={t("calendarWeekAgendaPreviousWeekButton")}
                    icon={<IoChevronUp/>}
                    adjacentWeekFirstDay={addDays(firstDay, -days.length)}
                    adjacentWeekLastDay={lastDayOfPreviousWeek}
                    dayToViewOnClick={lastDayOfPreviousWeek}
                />
            </div>
            {days.map((day) => {
                const dayEvents = eventsByDayTime.get(day.getTime());
                const daySectionAttributes = {[DAY_SECTION_DAY_TIME_ATTRIBUTE]: day.getTime()};
                return (
                    <section key={day.getTime()} className={styles.daySection} {...daySectionAttributes}>
                        <div className={styles.dayHeading}>
                            <h3 className={styles.weekday}>{format(day, "EEEE", {locale: dateFnsLocale})}</h3>
                            <span className={styles.date}>{format(day, "d MMMM", {locale: dateFnsLocale})}</span>
                            {!!dayEvents?.length && <span className={styles.eventCount}>{eventCountLabelOf(dayEvents.length)}</span>}
                            <Button
                                onClick={() => onNewTaskClick(day)}
                                heightVariant={ButtonHeight.short}
                                className={styles.newTaskButton}
                                title={t("calendarDayViewNewTaskButton")}
                            >
                                <IoAdd/>
                            </Button>
                        </div>
                        {dayEvents?.length === 0 && (
                            <div className={styles.nothingPlanned}>{t("calendarWeekAgendaNothingPlannedLabel")}</div>
                        )}
                        {!!dayEvents?.length && (
                            <DayAgenda
                                viewingDate={day}
                                viewingDayEvents={dayEvents}
                                isFetching={isFetching}
                                onNewTaskClick={() => onNewTaskClick(day)}
                            />
                        )}
                    </section>
                );
            })}
            <div className={styles.spaceForLastDayToReachScrollerTop}>
                <AdjacentWeekButton
                    label={t("calendarWeekAgendaNextWeekButton")}
                    icon={<IoChevronDown/>}
                    adjacentWeekFirstDay={firstDayOfNextWeek}
                    adjacentWeekLastDay={addDays(lastDay, days.length)}
                    dayToViewOnClick={firstDayOfNextWeek}
                />
            </div>
            <OverlayLoading isFetching={isFetching}/>
        </div>
    );
};

export default WeekAgenda;
