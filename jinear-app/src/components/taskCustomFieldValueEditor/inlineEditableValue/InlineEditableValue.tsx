import React from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import styles from "./InlineEditableValue.module.css";
import {type InlineTextEditRules, useInlineTextEditing} from "./useInlineTextEditing";

interface InlineEditableValueProps {
    inlineTextEditRules: InlineTextEditRules;
    disabled: boolean;
}

const InlineEditableValue: React.FC<InlineEditableValueProps> = ({inlineTextEditRules, disabled}) => {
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
            <TaskCustomFieldValueButton
                className={styles.multilineText}
                shownValueIsEmpty={inlineTextEditRules.displayTextOrNullWhenEmpty == null}
                disabled={disabled}
                onClick={startEditing}
            >
                {inlineTextEditRules.displayTextOrNullWhenEmpty}
            </TaskCustomFieldValueButton>
        );
    }

    return (
        <div className={styles.editorContainer}>
            <input
                type="text"
                inputMode={inlineTextEditRules.inputMode}
                className={styles.input}
                maxLength={inlineTextEditRules.maxLength}
                autoFocus={true}
                value={editTextOrNullWhenNotEditing}
                onChange={(e) => changeEditTextIfAccepted(e.target.value)}
                onKeyDown={validateOnEnterOrCancelOnEscape}
                onBlur={commitOrCancelOnBlur}
            />
            {validationErrorOrNull && <span className={styles.validationError}>{validationErrorOrNull}</span>}
        </div>
    );
};

export default InlineEditableValue;
