import {queryStateArrayParser, useQueryState} from "@/hooks/useQueryState";
import type {CalendarEventDto} from "@/model/be/jinear-core";
import {useFilterCalendarEventsQuery} from "@/store/api/calendarEventApi";
import {useMemo} from "react";

interface UseFilteredCalendarEventsParams {
    workspaceId?: string;
    periodStart: Date;
    periodEnd: Date;
}

const EMPTY_ARRAY: string[] = [];

export const useFilteredCalendarEvents = ({workspaceId, periodStart, periodEnd}: UseFilteredCalendarEventsParams) => {
    const hiddenCalendars = useQueryState<string[]>("hiddenCalendars", queryStateArrayParser) || EMPTY_ARRAY;
    const hiddenTeams = useQueryState<string[]>("hiddenTeams", queryStateArrayParser) || EMPTY_ARRAY;
    const taskBoards = useQueryState<string[]>("taskBoards", queryStateArrayParser) || EMPTY_ARRAY;
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser) || EMPTY_ARRAY;
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser) || EMPTY_ARRAY;
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser) || EMPTY_ARRAY;

    const {data: filterResponse, isFetching} = useFilterCalendarEventsQuery({
        workspaceId: workspaceId || "",
        taskboardIds: taskBoards,
        assigneeIds,
        collaboratorIds,
        workflowStatusIdList,
        timespanStart: periodStart,
        timespanEnd: periodEnd
    });

    const eventsOfVisibleTeamsAndCalendars: CalendarEventDto[] | undefined = useMemo(
        () =>
            filterResponse?.data.filter((event) => {
                const hiddenSourceIds = event.calendarEventSourceType == "TASK" ? hiddenTeams : hiddenCalendars;
                const sourceId =
                    event.calendarEventSourceType == "TASK"
                        ? event.relatedTask?.teamId
                        : event.externalCalendarSourceDto?.externalCalendarSourceId;
                return hiddenSourceIds.findIndex((hiddenSourceId) => hiddenSourceId == sourceId) == -1;
            }),
        [filterResponse, hiddenTeams, hiddenCalendars]
    );

    return {eventsOfVisibleTeamsAndCalendars, isFetching};
};
