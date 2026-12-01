import React, {type KeyboardEvent, useRef, useState} from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import styles from "./InlineEditableValue.module.css";

interface InlineEditableValueProps {
    displayTextOrNullWhenEmpty: string | null;
    initialEditText: string;
    inputMode: "text" | "decimal";
    maxLength?: number;
    disabled: boolean;
    typedEditTextIsAccepted?: (typedEditText: string) => boolean;
    validateEditTextAndReturnErrorOrNull: (editText: string) => string | null;
    commitEditTextAndReturnSuccess: (editText: string) => Promise<boolean>;
}

const InlineEditableValue: React.FC<InlineEditableValueProps> = ({
                                                                     displayTextOrNullWhenEmpty,
                                                                     initialEditText,
                                                                     inputMode,
                                                                     maxLength,
                                                                     disabled,
                                                                     typedEditTextIsAccepted,
                                                                     validateEditTextAndReturnErrorOrNull,
                                                                     commitEditTextAndReturnSuccess
                                                                 }) => {
    const [editTextOrNullWhenNotEditing, setEditTextOrNullWhenNotEditing] = useState<string | null>(null);
    const [validationErrorOrNull, setValidationErrorOrNull] = useState<string | null>(null);
    const [committedTextOrNullUntilTaskReloads, setCommittedTextOrNullUntilTaskReloads] = useState<string | null>(null);
    const cancelOnNextBlurRef = useRef(false);

    const stopEditing = () => {
        setEditTextOrNullWhenNotEditing(null);
        setValidationErrorOrNull(null);
    };

    const commitEditText = (editText: string) => {
        const committedText = editText.trim();
        setCommittedTextOrNullUntilTaskReloads(committedText);
        commitEditTextAndReturnSuccess(committedText).then((success) => {
            if (!success) {
                setCommittedTextOrNullUntilTaskReloads(null);
            }
        });
    };

    const commitOrCancelOnBlur = () => {
        const editText = editTextOrNullWhenNotEditing;
        const cancelRequested = cancelOnNextBlurRef.current;
        cancelOnNextBlurRef.current = false;
        stopEditing();
        if (editText == null || cancelRequested || editText.trim() == initialEditText.trim()) {
            return;
        }
        if (validateEditTextAndReturnErrorOrNull(editText) == null) {
            commitEditText(editText);
        }
    };

    const onInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        if (e.key == "Enter") {
            e.preventDefault();
            const validationError = validateEditTextAndReturnErrorOrNull(e.currentTarget.value);
            if (validationError) {
                setValidationErrorOrNull(validationError);
                return;
            }
            e.currentTarget.blur();
        }
        if (e.key == "Escape") {
            e.preventDefault();
            e.stopPropagation();
            cancelOnNextBlurRef.current = true;
            e.currentTarget.blur();
        }
    };

    if (editTextOrNullWhenNotEditing == null) {
        const shownTextOrNullWhenEmpty = committedTextOrNullUntilTaskReloads == null
            ? displayTextOrNullWhenEmpty
            : committedTextOrNullUntilTaskReloads || null;
        return (
            <TaskCustomFieldValueButton
                className={styles.multilineText}
                shownValueIsEmpty={shownTextOrNullWhenEmpty == null}
                disabled={disabled || committedTextOrNullUntilTaskReloads != null}
                onClick={() => setEditTextOrNullWhenNotEditing(initialEditText)}
            >
                {shownTextOrNullWhenEmpty}
            </TaskCustomFieldValueButton>
        );
    }

    return (
        <div className={styles.editorContainer}>
            <input
                type="text"
                inputMode={inputMode}
                className={styles.input}
                maxLength={maxLength}
                autoFocus={true}
                value={editTextOrNullWhenNotEditing}
                onChange={(e) => {
                    if (typedEditTextIsAccepted && !typedEditTextIsAccepted(e.target.value)) {
                        return;
                    }
                    setEditTextOrNullWhenNotEditing(e.target.value);
                    setValidationErrorOrNull(null);
                }}
                onKeyDown={onInputKeyDown}
                onBlur={commitOrCancelOnBlur}
            />
            {validationErrorOrNull && <span className={styles.validationError}>{validationErrorOrNull}</span>}
        </div>
    );
};

export default InlineEditableValue;
