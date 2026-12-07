import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import InlineEditableValue from "../inlineEditableValue/InlineEditableValue";
import {useTaskCustomFieldTextEditRules} from "./useTaskCustomFieldTextEditRules";

interface TaskCustomFieldTextEditorProps {
    taskCustomField: TaskCustomFieldDto;
    textOrNull: string | null;
    disabled: boolean;
    onTextChange: (nextTextOrNull: string | null) => void;
}

const TaskCustomFieldTextEditor: React.FC<TaskCustomFieldTextEditorProps> = ({taskCustomField, textOrNull, disabled, onTextChange}) => {
    const textEditRules = useTaskCustomFieldTextEditRules({taskCustomField, textOrNull, onTextChange});

    return <InlineEditableValue inlineTextEditRules={textEditRules} disabled={disabled}/>;
};

export default TaskCustomFieldTextEditor;
