import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useDragToReorder} from "@/hooks/useDragToReorder";
import useTranslation from "@/locales/useTranslation";
import {MAX_OPTION_COUNT_OF_SELECT_FIELD} from "@/util/taskCustomFieldTypeRules";
import cn from "classnames";
import React, {type KeyboardEvent, useState} from "react";
import {LuPlus} from "react-icons/lu";
import styles from "./TaskCustomFieldOptionListEditor.module.css";
import TaskCustomFieldOptionEditorRow from "./taskCustomFieldOptionEditorRow/TaskCustomFieldOptionEditorRow";

export interface EditableTaskCustomFieldOption {
    optionKey: string;
    label: string;
    color: string;
}

interface TaskCustomFieldOptionListEditorProps {
    options: EditableTaskCustomFieldOption[];
    disabled: boolean;
    addOption: (label: string) => void;
    changeOptionLabel: (optionKey: string, label: string) => void;
    changeOptionColor: (optionKey: string, color: string) => void;
    removeOption: (optionKey: string) => void;
    submitOrderedOptionKeys: (orderedOptionKeys: string[]) => void;
}

const lowerCaseTrimmedLabel = (label: string) => label.trim().toLocaleLowerCase();

const TaskCustomFieldOptionListEditor: React.FC<TaskCustomFieldOptionListEditorProps> = ({
                                                                                             options,
                                                                                             disabled,
                                                                                             addOption,
                                                                                             changeOptionLabel,
                                                                                             changeOptionColor,
                                                                                             removeOption,
                                                                                             submitOrderedOptionKeys
                                                                                         }) => {
    const {t} = useTranslation();
    const [newOptionLabel, setNewOptionLabel] = useState("");
    const [takenLabelOrNull, setTakenLabelOrNull] = useState<string | null>(null);

    const optionCount = options.length;
    const optionLimitReached = optionCount >= MAX_OPTION_COUNT_OF_SELECT_FIELD;

    const labelIsTakenByAnotherOption = (label: string, optionKeyToIgnore?: string) =>
        options.some((option) =>
            option.optionKey != optionKeyToIgnore && lowerCaseTrimmedLabel(option.label) == lowerCaseTrimmedLabel(label));

    const moveOption = (fromIndex: number, toIndex: number) => {
        if (fromIndex == toIndex || toIndex < 0 || toIndex >= optionCount) {
            return;
        }
        const orderedOptions = [...options];
        const [movedOption] = orderedOptions.splice(fromIndex, 1);
        orderedOptions.splice(toIndex, 0, movedOption);
        submitOrderedOptionKeys(orderedOptions.map((option) => option.optionKey));
    };

    const {draggedIndex, dragOverIndex, dragHandlersOfItemAt} = useDragToReorder(moveOption);

    const commitNewOption = () => {
        const trimmedLabel = newOptionLabel.trim();
        if (!trimmedLabel || optionLimitReached) {
            return;
        }
        if (labelIsTakenByAnotherOption(trimmedLabel)) {
            setTakenLabelOrNull(trimmedLabel);
            return;
        }
        setTakenLabelOrNull(null);
        setNewOptionLabel("");
        addOption(trimmedLabel);
    };

    const commitOptionLabel = (optionKey: string, label: string) => {
        if (labelIsTakenByAnotherOption(label, optionKey)) {
            setTakenLabelOrNull(label);
            return;
        }
        setTakenLabelOrNull(null);
        changeOptionLabel(optionKey, label);
    };

    const onNewOptionInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        if (e.key == "Enter") {
            e.preventDefault();
            commitNewOption();
        }
    };

    return (
        <div className={styles.container}>
            {options.map((option, index) => (
                <TaskCustomFieldOptionEditorRow
                    key={option.optionKey}
                    option={option}
                    orderChangeable={optionCount > 1}
                    disabled={disabled}
                    className={cn({
                        [styles.dragging]: draggedIndex === index,
                        [styles.dragOver]: dragOverIndex === index
                    })}
                    dragHandlers={dragHandlersOfItemAt(index)}
                    canMoveUp={index > 0}
                    canMoveDown={index < optionCount - 1}
                    onMoveUp={() => moveOption(index, index - 1)}
                    onMoveDown={() => moveOption(index, index + 1)}
                    commitLabel={(label) => commitOptionLabel(option.optionKey, label)}
                    commitColor={(color) => changeOptionColor(option.optionKey, color)}
                    onRemove={() => removeOption(option.optionKey)}
                />
            ))}
            {!optionLimitReached && (
                <div className={styles.newOptionContainer}>
                    <input
                        type="text"
                        className={styles.newOptionInput}
                        placeholder={t("taskCustomFieldOptionNewOptionPlaceholder")}
                        maxLength={255}
                        disabled={disabled}
                        value={newOptionLabel}
                        onChange={(e) => setNewOptionLabel(e.target.value)}
                        onKeyDown={onNewOptionInputKeyDown}
                    />
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.filled}
                        disabled={disabled || newOptionLabel.trim().length == 0}
                        onClick={commitNewOption}
                    >
                        <LuPlus/>
                        {t("taskCustomFieldOptionAddButton")}
                    </Button>
                </div>
            )}
            {takenLabelOrNull && (
                <span className={styles.labelTakenError}>
                    {t("taskCustomFieldOptionLabelTaken").replace("${label}", takenLabelOrNull)}
                </span>
            )}
            {optionLimitReached && (
                <span className={styles.limitReachedHint}>
                    {t("taskCustomFieldOptionLimitReached").replace("${limit}", `${MAX_OPTION_COUNT_OF_SELECT_FIELD}`)}
                </span>
            )}
        </div>
    );
};

export default TaskCustomFieldOptionListEditor;
