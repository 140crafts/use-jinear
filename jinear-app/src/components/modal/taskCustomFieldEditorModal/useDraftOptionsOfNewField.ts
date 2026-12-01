import {pickColorOfNewOptionAtPosition} from "@/util/taskCustomFieldOptionColors";
import {useRef, useState} from "react";
import type {EditableTaskCustomFieldOption} from "./taskCustomFieldOptionListEditor/TaskCustomFieldOptionListEditor";

export const useDraftOptionsOfNewField = () => {
    const [draftOptions, setDraftOptions] = useState<EditableTaskCustomFieldOption[]>([]);
    const nextDraftOptionListKeyRef = useRef(0);

    const addDraftOption = (label: string) => {
        const optionKey = `draft-option-${nextDraftOptionListKeyRef.current}`;
        nextDraftOptionListKeyRef.current += 1;
        setDraftOptions((currentDraftOptions) => [
            ...currentDraftOptions,
            {optionKey, label, color: pickColorOfNewOptionAtPosition(currentDraftOptions.length)}
        ]);
    };

    const changeDraftOption = (optionKey: string, changedValues: Partial<EditableTaskCustomFieldOption>) => {
        setDraftOptions((currentDraftOptions) => currentDraftOptions.map((draftOption) =>
            draftOption.optionKey == optionKey ? {...draftOption, ...changedValues} : draftOption));
    };

    const changeDraftOptionLabel = (optionKey: string, label: string) => changeDraftOption(optionKey, {label});

    const changeDraftOptionColor = (optionKey: string, color: string) => changeDraftOption(optionKey, {color});

    const removeDraftOption = (optionKey: string) => {
        setDraftOptions((currentDraftOptions) => currentDraftOptions.filter((draftOption) => draftOption.optionKey != optionKey));
    };

    const placeDraftOptionsInOrder = (orderedOptionKeys: string[]) => {
        setDraftOptions((currentDraftOptions) => orderedOptionKeys
            .map((optionKey) => currentDraftOptions.find((draftOption) => draftOption.optionKey == optionKey))
            .filter((draftOption): draftOption is EditableTaskCustomFieldOption => draftOption != null));
    };

    return {
        draftOptions,
        addDraftOption,
        changeDraftOptionLabel,
        changeDraftOptionColor,
        removeDraftOption,
        placeDraftOptionsInOrder
    };
};
