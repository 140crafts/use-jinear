import type {TaskCustomFieldType, WorkspaceActivityDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import {format, isValid, parseISO} from "date-fns";
import React from "react";
import {LuSquare, LuSquareCheck} from "react-icons/lu";
import BasicTextDiff from "../basicTextDiff/BasicTextDiff";
import styles from "./TaskCustomFieldValueDiffInfo.module.css";
import {labelsOf, parseTaskCustomFieldActivityStateOrNull, type TaskCustomFieldActivityState} from "./taskCustomFieldActivityState";

const TEXT_LENGTH_THAT_MAY_NOT_FIT_IN_CELL = 36;
const NO_VALUE_TEXT = "-";

interface TaskCustomFieldValueDiffInfoProps {
    activity: WorkspaceActivityDto;
}

const TaskCustomFieldValueDiffInfo: React.FC<TaskCustomFieldValueDiffInfoProps> = ({activity}) => {
    const {t, language} = useTranslation();
    const oldStateOrNull = parseTaskCustomFieldActivityStateOrNull(activity.oldState);
    const newStateOrNull = parseTaskCustomFieldActivityStateOrNull(activity.newState);
    const stateWithFieldType = newStateOrNull ?? oldStateOrNull;

    if (stateWithFieldType == null) {
        return null;
    }

    const formatNumberLabel = (numberLabel: string) => {
        const number = Number(numberLabel);
        return Number.isNaN(number)
            ? numberLabel
            : number.toLocaleString(language, {maximumFractionDigits: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD});
    };

    const formatLocalDateLabel = (localDateLabel: string) => {
        const dateInLocalTime = parseISO(localDateLabel);
        return isValid(dateInLocalTime) ? format(dateInLocalTime, t("dateFormat")) : localDateLabel;
    };

    const describeCheckedState = (checked: boolean) => (
        <span className={styles.checkedState}>
            {checked ? <LuSquareCheck size={14}/> : <LuSquare size={14}/>}
            {checked ? t("taskCustomFieldValueChecked") : t("taskCustomFieldValueUnchecked")}
        </span>
    );

    const describeText = (text: string) => (
        <span data-tooltip-multiline={text.length > TEXT_LENGTH_THAT_MAY_NOT_FIT_IN_CELL ? text : undefined}>
            <span className={styles.singleLineText}>{text}</span>
        </span>
    );

    const describeValues = (fieldType: TaskCustomFieldType, stateOrNull: TaskCustomFieldActivityState | null) => {
        const labels = stateOrNull ? labelsOf(stateOrNull) : [];
        if (fieldType == "CHECKBOX") {
            return describeCheckedState(labels[0] == "true");
        }
        if (labels.length == 0) {
            return NO_VALUE_TEXT;
        }
        switch (fieldType) {
            case "NUMBER":
                return formatNumberLabel(labels[0]);
            case "DATE":
                return formatLocalDateLabel(labels[0]);
            default:
                return describeText(labels.join(", "));
        }
    };

    return (
        <BasicTextDiff
            oldState={describeValues(stateWithFieldType.fieldType, oldStateOrNull)}
            newState={describeValues(stateWithFieldType.fieldType, newStateOrNull)}
        />
    );
};

export default TaskCustomFieldValueDiffInfo;
