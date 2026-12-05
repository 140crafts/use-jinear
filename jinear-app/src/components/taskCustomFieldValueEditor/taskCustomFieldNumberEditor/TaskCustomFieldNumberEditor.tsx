import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import InlineEditableValue from "../inlineEditableValue/InlineEditableValue";
import {useTaskCustomFieldNumberEditRules} from "./useTaskCustomFieldNumberEditRules";

interface TaskCustomFieldNumberEditorProps {
    taskCustomField: TaskCustomFieldDto;
    numberOrNull: number | null;
    disabled: boolean;
    onNumberChange: (nextNumberOrNull: number | null) => void;
}

const TaskCustomFieldNumberEditor: React.FC<TaskCustomFieldNumberEditorProps> = ({
                                                                                     taskCustomField,
                                                                                     numberOrNull,
                                                                                     disabled,
                                                                                     onNumberChange
                                                                                 }) => {
    const numberEditRules = useTaskCustomFieldNumberEditRules({taskCustomField, numberOrNull, onNumberChange});

    return <InlineEditableValue inlineTextEditRules={numberEditRules} disabled={disabled}/>;
};

export default TaskCustomFieldNumberEditor;
