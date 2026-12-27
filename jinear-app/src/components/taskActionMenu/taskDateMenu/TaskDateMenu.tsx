import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import useTranslation from "@/locales/useTranslation";
import type {TaskDateUpdateRequest} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useUpdateTaskDatesMutation} from "@/store/api/taskUpdateApi";
import {popChangeTaskDateModal} from "@/store/slice/modalSlice";
import {format, isAfter, isSameDay, nextMonday, set, startOfToday, startOfTomorrow} from "date-fns";
import React from "react";
import {LuCalendar, LuCalendarClock, LuCheck, LuX} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";

interface TaskDateMenuProps extends TaskActionMenuProps {
    label: string;
    date?: Date | null;
    hasPreciseDate: boolean;
    datesOfTaskWithNewDate: (newDate: Date | null, newDateIsPrecise: boolean) => TaskDateUpdateRequest;
}

const dueDateIsBeforeAssignedDate = ({assignedDate, dueDate, hasPreciseDueDate}: TaskDateUpdateRequest) => {
    if (!assignedDate || !dueDate || !isAfter(new Date(assignedDate), new Date(dueDate))) {
        return false;
    }
    return hasPreciseDueDate || !isSameDay(new Date(assignedDate), new Date(dueDate));
};

const TaskDateMenu: React.FC<TaskDateMenuProps> = ({
                                                       task,
                                                       anchor,
                                                       onClose,
                                                       label,
                                                       date,
                                                       hasPreciseDate,
                                                       datesOfTaskWithNewDate
                                                   }) => {
    const {t, dateFnsLocale} = useTranslation();
    const dispatch = useAppDispatch();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [updateTaskDates] = useUpdateTaskDatesMutation();
    const currentDate = date ? new Date(date) : null;

    const quickChoices = [
        {label: t("changeTaskDateToday"), day: startOfToday()},
        {label: t("changeTaskDateTomorrow"), day: startOfTomorrow()},
        ...(isSameDay(startOfTomorrow(), nextMonday(startOfToday()))
            ? []
            : [{label: t("taskDateMenuNextMonday"), day: nextMonday(startOfToday())}])
    ];

    const withTimeOfCurrentDate = (day: Date) =>
        currentDate && hasPreciseDate
            ? set(day, {hours: currentDate.getHours(), minutes: currentDate.getMinutes()})
            : day;

    const changeDates = (body: TaskDateUpdateRequest) => {
        const changes = {
            assignedDate: body.assignedDate ?? undefined,
            dueDate: body.dueDate ?? undefined,
            hasPreciseAssignedDate: body.hasPreciseAssignedDate ?? false,
            hasPreciseDueDate: body.hasPreciseDueDate ?? false
        };
        updateTaskOptimistically(changes, () => updateTaskDates({taskId: task.taskId, body}));
    };

    return (
        <DropdownMenuPanel label={label} anchor={anchor} onClose={onClose}>
            {quickChoices.map(({label: choiceLabel, day}) => {
                const isCurrent = currentDate != null && isSameDay(currentDate, day);
                const newDates = datesOfTaskWithNewDate(withTimeOfCurrentDate(day), hasPreciseDate);
                const choiceIsNotAllowed = dueDateIsBeforeAssignedDate(newDates);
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
                        onSelect={() => !isCurrent && changeDates(newDates)}
                    />
                );
            })}
            <DropdownMenuSeparator/>
            <DropdownMenuItem
                icon={<LuCalendarClock/>}
                label={t("taskDateMenuChooseDateAndTime")}
                onSelect={() => dispatch(popChangeTaskDateModal({visible: true, task}))}
            />
            {currentDate && (
                <DropdownMenuItem
                    icon={<LuX/>}
                    label={t("changeTaskDateDateLabelRemove")}
                    onSelect={() => changeDates(datesOfTaskWithNewDate(null, false))}
                />
            )}
        </DropdownMenuPanel>
    );
};

export default TaskDateMenu;
