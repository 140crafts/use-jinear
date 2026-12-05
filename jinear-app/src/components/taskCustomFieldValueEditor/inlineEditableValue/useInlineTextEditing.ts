import {type KeyboardEvent, useRef, useState} from "react";

export interface InlineTextEditRules {
    displayTextOrNullWhenEmpty: string | null;
    initialEditText: string;
    inputMode: "text" | "decimal";
    maxLength?: number;
    typedEditTextIsAccepted?: (typedEditText: string) => boolean;
    validateEditTextAndReturnErrorOrNull: (editText: string) => string | null;
    commitTrimmedEditText: (trimmedEditText: string) => void;
}

export const useInlineTextEditing = ({
                                         initialEditText,
                                         typedEditTextIsAccepted,
                                         validateEditTextAndReturnErrorOrNull,
                                         commitTrimmedEditText
                                     }: InlineTextEditRules) => {
    const [editTextOrNullWhenNotEditing, setEditTextOrNullWhenNotEditing] = useState<string | null>(null);
    const [validationErrorOrNull, setValidationErrorOrNull] = useState<string | null>(null);
    const cancelOnNextBlurRef = useRef(false);

    const startEditing = () => setEditTextOrNullWhenNotEditing(initialEditText);

    const stopEditing = () => {
        setEditTextOrNullWhenNotEditing(null);
        setValidationErrorOrNull(null);
    };

    const changeEditTextIfAccepted = (typedEditText: string) => {
        if (typedEditTextIsAccepted && !typedEditTextIsAccepted(typedEditText)) {
            return;
        }
        setEditTextOrNullWhenNotEditing(typedEditText);
        setValidationErrorOrNull(null);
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
            commitTrimmedEditText(editText.trim());
        }
    };

    const validateOnEnterOrCancelOnEscape = (e: KeyboardEvent<HTMLInputElement>) => {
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

    return {
        editTextOrNullWhenNotEditing,
        validationErrorOrNull,
        startEditing,
        changeEditTextIfAccepted,
        commitOrCancelOnBlur,
        validateOnEnterOrCancelOnEscape
    };
};
