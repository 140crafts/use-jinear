import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {format} from "date-fns";
import React from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import {useTaskCustomFieldDatePicker} from "./useTaskCustomFieldDatePicker";

interface TaskCustomFieldDateEditorProps {
    taskCustomField: TaskCustomFieldDto;
    localDateOrNull: string | null;
    disabled: boolean;
    onLocalDateChange: (nextLocalDateOrNull: string | null) => void;
}

const TaskCustomFieldDateEditor: React.FC<TaskCustomFieldDateEditorProps> = ({
                                                                                 taskCustomField,
                                                                                 localDateOrNull,
                                                                                 disabled,
                                                                                 onLocalDateChange
                                                                             }) => {
    const {t} = useTranslation();
    const {dateInLocalTimeOrNull, popDatePicker} = useTaskCustomFieldDatePicker({taskCustomField, localDateOrNull, onLocalDateChange});

    return (
        <TaskCustomFieldValueButton shownValueIsEmpty={dateInLocalTimeOrNull == null} disabled={disabled} onClick={popDatePicker}>
            {dateInLocalTimeOrNull && format(dateInLocalTimeOrNull, t("dateFormat"))}
        </TaskCustomFieldValueButton>
    );
};

export default TaskCustomFieldDateEditor;
