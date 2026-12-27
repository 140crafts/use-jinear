import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import useTranslation from "@/locales/useTranslation";
import type {TaskDateUpdateRequest, TaskDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useUpdateDatesOfTasksMutation} from "@/store/api/taskBatchUpdateApi";
import {closeDatePickerModal, popChangeTaskDateModal, popDatePickerModal} from "@/store/slice/modalSlice";
import {format, isAfter, isSameDay, nextMonday, set, startOfToday, startOfTomorrow} from "date-fns";
import React from "react";
import toast from "react-hot-toast";
import {LuCalendar, LuCalendarClock, LuCheck, LuX} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import {useUpdateTasksOptimistically} from "@/hooks/useUpdateTaskOptimistically";

interface TaskDateMenuProps extends TaskActionMenuProps {
    label: string;
    dateOfTask: (task: TaskDto) => Date | null | undefined;
    taskHasPreciseDate: (task: TaskDto) => boolean;
    datesOfTaskWithNewDate: (task: TaskDto, newDate: Date | null, newDateIsPrecise: boolean) => TaskDateUpdateRequest;
}

const dueDateIsBeforeAssignedDate = ({assignedDate, dueDate, hasPreciseDueDate}: TaskDateUpdateRequest) => {
    if (!assignedDate || !dueDate || !isAfter(new Date(assignedDate), new Date(dueDate))) {
        return false;
    }
    return hasPreciseDueDate || !isSameDay(new Date(assignedDate), new Date(dueDate));
};

const TaskDateMenu: React.FC<TaskDateMenuProps> = ({
                                                       tasks,
                                                       anchor,
                                                       onClose,
                                                       label,
                                                       dateOfTask,
                                                       taskHasPreciseDate,
                                                       datesOfTaskWithNewDate
                                                   }) => {
    const {t, dateFnsLocale} = useTranslation();
    const dispatch = useAppDispatch();
    const updateTasksOptimistically = useUpdateTasksOptimistically();
    const [updateDatesOfTasks] = useUpdateDatesOfTasksMutation();
    const hasManyTasks = tasks.length > 1;
    const someTaskHasDate = tasks.some((task) => dateOfTask(task) != null);

    const quickChoices = [
        {label: t("changeTaskDateToday"), day: startOfToday()},
        {label: t("changeTaskDateTomorrow"), day: startOfTomorrow()},
        ...(isSameDay(startOfTomorrow(), nextMonday(startOfToday()))
            ? []
            : [{label: t("taskDateMenuNextMonday"), day: nextMonday(startOfToday())}])
    ];

    const taskIsOnDay = (task: TaskDto, day: Date) => {
        const date = dateOfTask(task);
        return date != null && isSameDay(new Date(date), day);
    };

    const datesOfTaskMovedToDay = (task: TaskDto, day: Date) => {
        const date = dateOfTask(task);
        if (!date || !taskHasPreciseDate(task)) {
            return datesOfTaskWithNewDate(task, day, false);
        }
        const currentDate = new Date(date);
        const dayWithCurrentTime = set(day, {hours: currentDate.getHours(), minutes: currentDate.getMinutes()});
        return datesOfTaskWithNewDate(task, dayWithCurrentTime, true);
    };

    const dayIsNotAllowed = (day: Date) =>
        tasks.some((task) => dueDateIsBeforeAssignedDate(datesOfTaskMovedToDay(task, day)));

    const changeDates = (tasksToChange: TaskDto[], newDatesOfTask: (task: TaskDto) => TaskDateUpdateRequest) => {
        updateTasksOptimistically(
            tasksToChange,
            (task) => {
                const newDates = newDatesOfTask(task);
                return {
                    assignedDate: newDates.assignedDate ?? undefined,
                    dueDate: newDates.dueDate ?? undefined,
                    hasPreciseAssignedDate: newDates.hasPreciseAssignedDate ?? false,
                    hasPreciseDueDate: newDates.hasPreciseDueDate ?? false
                };
            },
            () => updateDatesOfTasks({
                workspaceId: tasks[0].workspaceId,
                datesOfTasks: tasksToChange.map((task) => ({taskId: task.taskId, ...newDatesOfTask(task)}))
            })
        );
    };

    const moveTasksToDay = (day: Date) => {
        changeDates(tasks.filter((task) => !taskIsOnDay(task, day)), (task) => datesOfTaskMovedToDay(task, day));
    };

    const removeDate = () => {
        changeDates(tasks.filter((task) => dateOfTask(task) != null), (task) => datesOfTaskWithNewDate(task, null, false));
    };

    const pickDayForManyTasks = () => {
        dispatch(popDatePickerModal({
            visible: true,
            title: label,
            onDateChange: (day) => {
                if (day && dayIsNotAllowed(day)) {
                    toast(t("changeTaskDateDueDateIsBeforeAssignedDate"));
                    return;
                }
                dispatch(closeDatePickerModal());
                if (day) {
                    moveTasksToDay(day);
                }
            }
        }));
    };

    return (
        <DropdownMenuPanel label={label} anchor={anchor} onClose={onClose}>
            {quickChoices.map(({label: choiceLabel, day}) => {
                const isCurrent = tasks.every((task) => taskIsOnDay(task, day));
                const choiceIsNotAllowed = dayIsNotAllowed(day);
                return (
                    <DropdownMenuItem
                        key={choiceLabel}
                        icon={<LuCalendar/>}
                        label={choiceLabel}
                        value={format(day, "EEE d MMM", {locale: dateFnsLocale})}
                        title={choiceIsNotAllowed ? t("changeTaskDateDueDateIsBeforeAssignedDate") : undefined}
                        disabled={choiceIsNotAllowed}
                        isCurrent={isCurrent}
                        endIcon={isCurrent && <LuCheck/>}
                        onSelect={() => moveTasksToDay(day)}
                    />
                );
            })}
            <DropdownMenuSeparator/>
            <DropdownMenuItem
                icon={<LuCalendarClock/>}
                label={t(hasManyTasks ? "datePickerSelectDate" : "taskDateMenuChooseDateAndTime")}
                onSelect={() => hasManyTasks ? pickDayForManyTasks() : dispatch(popChangeTaskDateModal({visible: true, task: tasks[0]}))}
            />
            {someTaskHasDate && (
                <DropdownMenuItem
                    icon={<LuX/>}
                    label={t("changeTaskDateDateLabelRemove")}
                    onSelect={removeDate}
                />
            )}
        </DropdownMenuPanel>
    );
};

export default TaskDateMenu;
