import type {CalendarEventDto, TaskDateUpdateRequest} from "@/model/be/jinear-core";
import type {AppDispatch, RootState} from "@/store";
import {calendarEventApi} from "./calendarEventApi";

const withoutEmptyDates = ({assignedDate, dueDate, hasPreciseAssignedDate, hasPreciseDueDate}: TaskDateUpdateRequest) => ({
    ...(assignedDate && {assignedDate}),
    ...(dueDate && {dueDate}),
    ...(hasPreciseAssignedDate && {hasPreciseAssignedDate}),
    ...(hasPreciseDueDate && {hasPreciseDueDate})
});

export const patchTaskDatesInCachedCalendarEvents = (taskId: string, newDates: TaskDateUpdateRequest) =>
    (dispatch: AppDispatch, getState: () => RootState) => {
        const changedDates = withoutEmptyDates(newDates);
        const patchEvent = (event: CalendarEventDto) => {
            if (event.calendarEventSourceType == "TASK" && event.relatedTask?.taskId == taskId) {
                Object.assign(event, changedDates);
                Object.assign(event.relatedTask, changedDates);
            }
        };

        const patches = calendarEventApi.util.selectInvalidatedBy(getState(), ["v1/calendar/event/filter"])
            .filter(({endpointName}) => endpointName == "filterCalendarEvents")
            .map(({originalArgs}) => dispatch(
                calendarEventApi.util.updateQueryData("filterCalendarEvents", originalArgs, (draft) => draft.data.forEach(patchEvent))
            ));

        return {undo: () => patches.forEach((patch) => patch.undo())};
    };
