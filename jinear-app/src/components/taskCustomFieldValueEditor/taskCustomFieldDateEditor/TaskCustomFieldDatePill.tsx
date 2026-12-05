import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {format} from "date-fns";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import {useTaskCustomFieldDatePicker} from "./useTaskCustomFieldDatePicker";

interface TaskCustomFieldDatePillProps {
    taskCustomField: TaskCustomFieldDto;
    localDateOrNull: string | null;
    onLocalDateChange: (nextLocalDateOrNull: string | null) => void;
}

const TaskCustomFieldDatePill: React.FC<TaskCustomFieldDatePillProps> = ({taskCustomField, localDateOrNull, onLocalDateChange}) => {
    const {t} = useTranslation();
    const {dateInLocalTimeOrNull, popDatePicker} = useTaskCustomFieldDatePicker({taskCustomField, localDateOrNull, onLocalDateChange});

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            shownValueOrNullWhenEmpty={dateInLocalTimeOrNull && format(dateInLocalTimeOrNull, t("dateFormat"))}
            onClick={popDatePicker}
            onClear={() => onLocalDateChange(null)}
        />
    );
};

export default TaskCustomFieldDatePill;
