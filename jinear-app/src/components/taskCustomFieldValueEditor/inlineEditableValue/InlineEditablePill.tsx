import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldPill from "../taskCustomFieldPill/TaskCustomFieldPill";
import styles from "./InlineEditablePill.module.css";
import {type InlineTextEditRules, useInlineTextEditing} from "./useInlineTextEditing";

interface InlineEditablePillProps {
    taskCustomField: TaskCustomFieldDto;
    inlineTextEditRules: InlineTextEditRules;
    disabled?: boolean;
    onClear: () => void;
}

const InlineEditablePill: React.FC<InlineEditablePillProps> = ({taskCustomField, inlineTextEditRules, disabled, onClear}) => {
    const {
        editTextOrNullWhenNotEditing,
        validationErrorOrNull,
        startEditing,
        changeEditTextIfAccepted,
        commitOrCancelOnBlur,
        validateOnEnterOrCancelOnEscape
    } = useInlineTextEditing(inlineTextEditRules);

    if (editTextOrNullWhenNotEditing == null) {
        return (
            <TaskCustomFieldPill
                taskCustomField={taskCustomField}
                valueTextOrNullWhenEmpty={inlineTextEditRules.displayTextOrNullWhenEmpty}
                disabled={disabled}
                onClick={startEditing}
                onClear={onClear}
            />
        );
    }

    return (
        <span className={styles.inputWithValidationError}>
            <input
                type="text"
                inputMode={inlineTextEditRules.inputMode}
                className={styles.pillInput}
                maxLength={inlineTextEditRules.maxLength}
                placeholder={taskCustomField.name}
                autoFocus={true}
                value={editTextOrNullWhenNotEditing}
                onChange={(e) => changeEditTextIfAccepted(e.target.value)}
                onKeyDown={validateOnEnterOrCancelOnEscape}
                onBlur={commitOrCancelOnBlur}
            />
            {validationErrorOrNull && <span className={styles.validationError}>{validationErrorOrNull}</span>}
        </span>
    );
};

export default InlineEditablePill;
