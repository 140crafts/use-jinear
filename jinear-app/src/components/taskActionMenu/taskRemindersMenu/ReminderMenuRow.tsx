import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import useTranslation from "@/locales/useTranslation";
import type {TaskDto, TaskReminderDto} from "@/model/be/jinear-core";
import {usePassivizeTaskReminderMutation, useRetrieveNextJobQuery} from "@/store/api/taskReminderApi";
import {format} from "date-fns";
import React from "react";
import toast from "react-hot-toast";
import {LuBell, LuX} from "react-icons/lu";
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";
import styles from "./ReminderMenuRow.module.css";

interface ReminderMenuRowProps {
    task: TaskDto;
    taskReminder: TaskReminderDto;
}

const ReminderMenuRow: React.FC<ReminderMenuRowProps> = ({task, taskReminder}) => {
    const {t} = useTranslation();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [passivizeTaskReminder] = usePassivizeTaskReminderMutation();
    const {taskReminderId, taskReminderType, reminder} = taskReminder;
    const {currentData: nextJobResponse, isLoading} = useRetrieveNextJobQuery({taskReminderId});
    const nextReminderDate = nextJobResponse?.data?.date;
    const typeAndRepeat = [
        t(`taskReminderType_${taskReminderType}`),
        ...(reminder.repeatType == "NONE" ? [] : [t(`taskNewReminderModalReminderRepeatType_${reminder.repeatType}`)])
    ].join(", ");

    const removeReminder = async () => {
        const remainingReminders = task.taskReminders?.filter((reminderOfTask) => reminderOfTask.taskReminderId != taskReminderId);
        const isRemoved = await updateTaskOptimistically(
            {taskReminders: remainingReminders},
            () => passivizeTaskReminder({taskReminderId})
        );
        if (isRemoved) {
            toast(t("genericSuccess"));
        }
    };

    return (
        <div className={styles.container}>
            <LuBell className={styles.icon}/>
            <span className={styles.typeAndRepeat}>{typeAndRepeat}</span>
            {isLoading && <CircularLoading size={10}/>}
            {nextReminderDate && (
                <span className={styles.date}>{format(new Date(nextReminderDate), t("dateTimeFormat"))}</span>
            )}
            <Button
                role="menuitem"
                variant={ButtonVariants.hoverFilled2}
                heightVariant={ButtonHeight.short}
                onClick={removeReminder}
                aria-label={t("taskRemindersMenuRemoveReminder")}
            >
                <LuX/>
            </Button>
        </div>
    );
};

export default ReminderMenuRow;
