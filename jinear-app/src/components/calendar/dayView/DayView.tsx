import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {queryStateArrayParser, queryStateShortDateParser, useQueryState} from "@/hooks/useQueryState";
import {useWorkspaceLastSelectedTeamOrFirstTeam} from "@/hooks/useWorkspaceLastSelectedTeamOrFirstTeam";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {useFilterCalendarEventsQuery} from "@/store/api/calendarEventApi";
import {popNewTaskModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {endOfDay, startOfDay} from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo} from "react";
import {computeWeekViewPeriod, isTaskDatesIntersect} from "../calendarUtils";
import styles from "./DayView.module.css";
import TaskList from "./taskList/TaskList";
import WeekDays from "./weekDays/WeekDays";
import DayViewPrototypes from "./DayViewPrototypes";

interface DayViewProps {
    workspace: WorkspaceDto;
}

const EMPTY_ARRAY: string[] = [];

const DayView: React.FC<DayViewProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const defaultDate = useMemo(() => startOfDay(new Date()), []);
    const viewingDate = useQueryState<Date>("viewingDate", queryStateShortDateParser) || defaultDate;
    const hiddenCalendars = useQueryState<string[]>("hiddenCalendars", queryStateArrayParser) || EMPTY_ARRAY;
    const hiddenTeams = useQueryState<string[]>("hiddenTeams", queryStateArrayParser) || EMPTY_ARRAY;
    const taskBoards = useQueryState<string[]>("taskBoards", queryStateArrayParser) || EMPTY_ARRAY;
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser) || EMPTY_ARRAY;
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser) || EMPTY_ARRAY;
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser) || EMPTY_ARRAY;

    const {periodStart, periodEnd, days} = useMemo(() => computeWeekViewPeriod(viewingDate), [viewingDate]);

    const lastSelectedTeamOrFirstTeam = useWorkspaceLastSelectedTeamOrFirstTeam(workspace?.workspaceId);

    const {currentData: filterResponse, isFetching} = useFilterCalendarEventsQuery(
        {
            workspaceId: workspace?.workspaceId || "",
            taskboardIds: taskBoards,
            assigneeIds,
            collaboratorIds,
            workflowStatusIdList,
            timespanStart: periodStart,
            timespanEnd: periodEnd,
        }
    );

    const viewingDayEvents = useMemo(() => {
        const dateSpan = [startOfDay(viewingDate), endOfDay(viewingDate)];
        return filterResponse?.data
            .filter((val) => {
                const lookUpSource = val.calendarEventSourceType == "TASK" ? hiddenTeams : hiddenCalendars;
                const lookUpValue =
                    val.calendarEventSourceType == "TASK"
                        ? val.relatedTask?.teamId
                        : val.externalCalendarSourceDto?.externalCalendarSourceId;
                return lookUpSource.findIndex((value) => value == lookUpValue) == -1;
            })
            .filter((event) => isTaskDatesIntersect(event, dateSpan));
    }, [filterResponse, viewingDate, hiddenTeams, hiddenCalendars]);

    const popNewTaskModalWithAssignedDatePreSelected = () => {
        dispatch(popNewTaskModal({
            visible: true,
            workspace,
            team: lastSelectedTeamOrFirstTeam,
            initialAssignedDate: viewingDate
        }));
    };

    const dayDesign = useQueryState<string>("dayDesign");
    if (dayDesign) {
        return <DayViewPrototypes workspace={workspace} viewingDate={viewingDate} design={dayDesign}/>;
    }

    return (
        <div className={styles.container}>
            <WeekDays days={days}/>
            <div className={styles.actionContainer}>
                <Button
                    onClick={popNewTaskModalWithAssignedDatePreSelected}
                    variant={ButtonVariants.filled}
                    heightVariant={ButtonHeight.short}
                >
                    {t("calendarDayViewNewTaskButton")}
                </Button>
            </div>
            <div className={styles.listContainer}>
                {isFetching && filterResponse == null && <CircularLoading/>}
                {viewingDayEvents &&
                    <TaskList viewingDayEvents={viewingDayEvents} className={styles.taskList}/>}
            </div>
        </div>
    );
};

export default DayView;
