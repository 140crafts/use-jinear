import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import InlineEditablePill from "../inlineEditableValue/InlineEditablePill";
import {useTaskCustomFieldTextEditRules} from "./useTaskCustomFieldTextEditRules";

interface TaskCustomFieldTextPillProps {
    taskCustomField: TaskCustomFieldDto;
    textOrNull: string | null;
    disabled?: boolean;
    onTextChange: (nextTextOrNull: string | null) => void;
}

const TaskCustomFieldTextPill: React.FC<TaskCustomFieldTextPillProps> = ({taskCustomField, textOrNull, disabled, onTextChange}) => {
    const textEditRules = useTaskCustomFieldTextEditRules({taskCustomField, textOrNull, onTextChange});

    return (
        <InlineEditablePill
            taskCustomField={taskCustomField}
            inlineTextEditRules={textEditRules}
            disabled={disabled}
            onClear={() => onTextChange(null)}
        />
    );
};

export default TaskCustomFieldTextPill;
