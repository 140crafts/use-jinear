import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import InlineEditablePill from "../inlineEditableValue/InlineEditablePill";
import {useTaskCustomFieldNumberEditRules} from "./useTaskCustomFieldNumberEditRules";

interface TaskCustomFieldNumberPillProps {
    taskCustomField: TaskCustomFieldDto;
    numberOrNull: number | null;
    disabled?: boolean;
    onNumberChange: (nextNumberOrNull: number | null) => void;
}

const TaskCustomFieldNumberPill: React.FC<TaskCustomFieldNumberPillProps> = ({taskCustomField, numberOrNull, disabled, onNumberChange}) => {
    const numberEditRules = useTaskCustomFieldNumberEditRules({taskCustomField, numberOrNull, onNumberChange});

    return (
        <InlineEditablePill
            taskCustomField={taskCustomField}
            inlineTextEditRules={numberEditRules}
            disabled={disabled}
            onClear={() => onNumberChange(null)}
        />
    );
};

export default TaskCustomFieldNumberPill;
