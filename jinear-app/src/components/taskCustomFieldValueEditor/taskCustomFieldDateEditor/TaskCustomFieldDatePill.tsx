import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {format} from "date-fns";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import {useTaskCustomFieldDatePicker} from "./useTaskCustomFieldDatePicker";

interface TaskCustomFieldDatePillProps {
    taskCustomField: TaskCustomFieldDto;
    localDateOrNull: string | null;
    disabled?: boolean;
    onLocalDateChange: (nextLocalDateOrNull: string | null) => void;
}

const TaskCustomFieldDatePill: React.FC<TaskCustomFieldDatePillProps> = ({taskCustomField, localDateOrNull, disabled, onLocalDateChange}) => {
    const {t} = useTranslation();
    const {dateInLocalTimeOrNull, popDatePicker} = useTaskCustomFieldDatePicker({taskCustomField, localDateOrNull, onLocalDateChange});

    return (
        <TaskCustomFieldPill
            taskCustomField={taskCustomField}
            valueTextOrNullWhenEmpty={dateInLocalTimeOrNull && format(dateInLocalTimeOrNull, t("dateFormat"))}
            disabled={disabled}
            onClick={popDatePicker}
            onClear={() => onLocalDateChange(null)}
        />
    );
};

export default TaskCustomFieldDatePill;
