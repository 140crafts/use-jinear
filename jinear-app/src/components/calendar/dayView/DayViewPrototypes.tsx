import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {queryStateArrayParser, useQueryState} from "@/hooks/useQueryState";
import {useWorkspaceLastSelectedTeamOrFirstTeam} from "@/hooks/useWorkspaceLastSelectedTeamOrFirstTeam";
import type {CalendarEventDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useFilterCalendarEventsQuery} from "@/store/api/calendarEventApi";
import {popNewTaskModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import useWindowSize from "@/hooks/useWindowSize";
import WorkflowStatus from "@/components/taskRow/workflowStatus/WorkflowStatus";
import TopicInfo from "@/components/taskRow/topicInfo/TopicInfo";
import AssigneeCell from "@/components/assigneeCell/AssigneeCell";
import {useOpenTaskFromList} from "@/components/taskRow/useOpenTaskFromList";
import {Link} from "react-router-dom";
import type {TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import {endOfDay, format, isSameDay, startOfDay} from "date-fns";
import React, {useMemo} from "react";
import {IoAdd, IoCalendarClearOutline} from "react-icons/io5";
import {computeWeekViewPeriod, isTaskDatesIntersect} from "../calendarUtils";
import DayspanTimelyView from "../common/dayspanTimelyView/DayspanTimelyView";
import {useGhostEvent} from "../context/CalendarContext";
import NonTaskCalendarEventItem from "./taskList/nonTaskCalendarEventItem/NonTaskCalendarEventItem";
import WeekDays from "./weekDays/WeekDays";
import styles from "./DayViewPrototypes.module.scss";

interface DayViewPrototypesProps {
    workspace: WorkspaceDto;
    viewingDate: Date;
    design: string;
}

const EMPTY_ARRAY: string[] = [];

const useDayEvents = (workspace: WorkspaceDto, periodStart: Date, periodEnd: Date) => {
    const hiddenCalendars = useQueryState<string[]>("hiddenCalendars", queryStateArrayParser) || EMPTY_ARRAY;
    const hiddenTeams = useQueryState<string[]>("hiddenTeams", queryStateArrayParser) || EMPTY_ARRAY;
    const taskBoards = useQueryState<string[]>("taskBoards", queryStateArrayParser) || EMPTY_ARRAY;
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser) || EMPTY_ARRAY;
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser) || EMPTY_ARRAY;
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser) || EMPTY_ARRAY;
    const {data} = useFilterCalendarEventsQuery({
        workspaceId: workspace?.workspaceId || "",
        taskboardIds: taskBoards,
        assigneeIds,
        collaboratorIds,
        workflowStatusIdList,
        timespanStart: periodStart,
        timespanEnd: periodEnd
    });
    return useMemo(() => data?.data.filter((val) => {
        const lookUpSource = val.calendarEventSourceType == "TASK" ? hiddenTeams : hiddenCalendars;
        const lookUpValue = val.calendarEventSourceType == "TASK" ? val.relatedTask?.teamId : val.externalCalendarSourceDto?.externalCalendarSourceId;
        return lookUpSource.findIndex((value) => value == lookUpValue) == -1;
    }), [data, hiddenTeams, hiddenCalendars]);
};

const eventsOfDay = (events: CalendarEventDto[] | undefined, day: Date) =>
    events?.filter((event) => isTaskDatesIntersect(event, [startOfDay(day), endOfDay(day)]));

const isTimed = (event: CalendarEventDto) => event.hasPreciseAssignedDate || event.hasPreciseDueDate;

const AgendaTask: React.FC<{ task: TaskDto }> = ({task}) => {
    const {taskPath, openOverviewModalOnPlainDesktopClick} = useOpenTaskFromList(task);
    const isArchived = ["COMPLETED", "CANCELLED"].indexOf(task.workflowStatus.workflowStateGroup) != -1;
    return (
        <Link to={taskPath} onClick={openOverviewModalOnPlainDesktopClick} className={cn(styles.agendaTask, isArchived && styles.agendaTaskArchived)}>
            <div className={styles.agendaTaskTitleRow}>
                <WorkflowStatus task={task} readOnly/>
                <div className={styles.agendaTaskTitle}>{task.title}</div>
            </div>
            <div className={styles.agendaTaskMeta}>
                <span className={styles.agendaTaskTag}>{task.team?.tag}-{task.teamTagNo}</span>
                {task.topic && <TopicInfo topic={task.topic} className={styles.agendaTaskTopic}/>}
                <div className={styles.agendaFlexSpacer}/>
                <AssigneeCell task={task} readOnly/>
            </div>
        </Link>
    );
};

const DayViewPrototypes: React.FC<DayViewPrototypesProps> = ({workspace, viewingDate, design}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const ghostEvent = useGhostEvent();
    const {isTablet} = useWindowSize();
    const team = useWorkspaceLastSelectedTeamOrFirstTeam(workspace?.workspaceId);
    const {periodStart, periodEnd, days: weekDays} = useMemo(() => computeWeekViewPeriod(viewingDate), [viewingDate]);
    const days = useMemo(() => [viewingDate], [viewingDate]);
    const weekEvents = useDayEvents(workspace, periodStart, periodEnd);
    const dayEvents = eventsOfDay(weekEvents, viewingDate);
    const eventCounts = useMemo(
        () => Object.fromEntries(weekDays.map((day) => [day.getTime(), eventsOfDay(weekEvents, day)?.length ?? 0])),
        [weekDays, weekEvents]
    );

    const newTask = () => dispatch(popNewTaskModal({visible: true, workspace, team, initialAssignedDate: viewingDate}));

    const dayTitle = (
        <div className={styles.dayTitleRow}>
            <div className={styles.dayTitle}>
                <span className={styles.dayTitleWeekday}>{format(viewingDate, "EEEE")}</span>
                <span className={styles.dayTitleDate}>{format(viewingDate, "d MMMM yyyy")}</span>
                {dayEvents && <span className={styles.dayTitleCount}>{dayEvents.length} events</span>}
            </div>
            <Button onClick={newTask} variant={ButtonVariants.filled} heightVariant={ButtonHeight.short} className={styles.newTaskButton}>
                <IoAdd/>{t("calendarDayViewNewTaskButton")}
            </Button>
        </div>
    );

    const emptyState = (count: number | undefined) =>
        count === 0 ? (
            <div className={styles.emptyOverlay}>
                <div className={styles.emptyCard}>
                    <IoCalendarClearOutline size={28}/>
                    <div className={styles.emptyTitle}>Nothing planned for {format(viewingDate, "EEEE")}</div>
                    <div className={styles.emptyText}>Click an hour on the grid or add a task for the whole day.</div>
                    <Button onClick={newTask} variant={ButtonVariants.contrast} heightVariant={ButtonHeight.short}>
                        <IoAdd/>{t("calendarDayViewNewTaskButton")}
                    </Button>
                </div>
            </div>
        ) : null;

    if (design == "a") {
        return (
            <div className={styles.container}>
            <DayspanTimelyView
                workspace={workspace}
                ghostEvent={ghostEvent}
                viewingDate={viewingDate}
                periodStart={periodStart}
                periodEnd={periodEnd}
                days={days}
                header={<WeekDays days={weekDays}/>}
            />
            </div>
        );
    }

    const grid = (
        <DayspanTimelyView
            workspace={workspace}
            ghostEvent={ghostEvent}
            viewingDate={viewingDate}
            periodStart={periodStart}
            periodEnd={periodEnd}
            days={days}
            detailed={design == "b"}
            header={design == "b" ? <WeekDays days={weekDays} eventCounts={eventCounts}/> : <div/>}
            overlay={design == "b" ? emptyState : undefined}
        />
    );

    if (design == "b") {
        return (
            <div className={styles.container}>
                {dayTitle}
                {grid}
            </div>
        );
    }

    const allDay = dayEvents?.filter((event) => !isTimed(event)) ?? [];
    const timed = (dayEvents?.filter(isTimed) ?? []).sort((a, b) =>
        new Date(a.assignedDate ?? a.dueDate).getTime() - new Date(b.assignedDate ?? b.dueDate).getTime());
    const agendaRow = (event: CalendarEventDto) =>
        event.calendarEventSourceType == "TASK" && event.relatedTask ? (
            <AgendaTask key={event.calendarEventId} task={event.relatedTask}/>
        ) : (
            <NonTaskCalendarEventItem key={event.calendarEventId} calendarEvent={event}/>
        );
    const agenda = (
        <div className={styles.agenda}>
            {dayEvents?.length === 0 && (
                <div className={styles.agendaEmpty}>
                    <IoCalendarClearOutline size={24}/>
                    <div className={styles.emptyTitle}>Nothing planned for {format(viewingDate, "EEEE")}</div>
                    <Button onClick={newTask} variant={ButtonVariants.contrast} heightVariant={ButtonHeight.short}>
                        <IoAdd/>{t("calendarDayViewNewTaskButton")}
                    </Button>
                </div>
            )}
            {allDay.length > 0 && <div className={styles.agendaSectionTitle}>{t("calendarWeekViewAllDayLabel")}</div>}
            {allDay.map((event) => <div key={event.calendarEventId} className={styles.agendaItem}><div className={styles.agendaRow}>{agendaRow(event)}</div></div>)}
            {timed.length > 0 && <div className={styles.agendaSectionTitle}>Scheduled</div>}
            {timed.map((event) => (
                <div key={event.calendarEventId} className={styles.agendaItem}>
                    <div className={styles.agendaTime}>
                        <div>{event.assignedDate && isSameDay(new Date(event.assignedDate), viewingDate) ? format(new Date(event.assignedDate), t("timeFormat")) : ""}</div>
                        <div className={styles.agendaTimeEnd}>{event.dueDate && isSameDay(new Date(event.dueDate), viewingDate) ? format(new Date(event.dueDate), t("timeFormat")) : ""}</div>
                    </div>
                    <div className={styles.agendaRow}>{agendaRow(event)}</div>
                </div>
            ))}
        </div>
    );

    return (
        <div className={styles.container}>
            <WeekDays days={weekDays} eventCounts={eventCounts}/>
            {dayTitle}
            <div className={cn(styles.split, isTablet && styles.splitStacked)}>
                {!isTablet && <div className={styles.splitGrid}>{grid}</div>}
                <div className={styles.splitAgenda}>{agenda}</div>
            </div>
        </div>
    );
};

export default DayViewPrototypes;
