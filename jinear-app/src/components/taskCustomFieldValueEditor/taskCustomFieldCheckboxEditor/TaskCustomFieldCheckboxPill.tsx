import SelectDeselectButton from "@/components/selectDeselectButton/SelectDeselectButton";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import {LuSquare, LuSquareCheck} from "react-icons/lu";
import styles from "./TaskCustomFieldCheckboxPill.module.css";

interface TaskCustomFieldCheckboxPillProps {
    taskCustomField: TaskCustomFieldDto;
    checked: boolean;
    disabled?: boolean;
    onCheckedChange: (nextChecked: boolean) => void;
}

const TaskCustomFieldCheckboxPill: React.FC<TaskCustomFieldCheckboxPillProps> = ({taskCustomField, checked, disabled, onCheckedChange}) => {
    const nameWithRequiredMarker = (
        <>
            <span className={styles.singleLineText}>{taskCustomField.name}</span>
            {taskCustomField.required && <span className={styles.requiredMarker}>*</span>}
        </>
    );

    return (
        <SelectDeselectButton
            hasSelection={checked}
            withoutUnpickButton={true}
            disabled={disabled}
            onPickClick={() => onCheckedChange(!checked)}
            onUnpickClick={() => onCheckedChange(false)}
            emptySelectionComponent={
                <span className={styles.pillContent} title={taskCustomField.name}>
                    <LuSquare size={12}/>
                    {nameWithRequiredMarker}
                </span>
            }
            selectedComponent={
                <span className={styles.pillContent} title={taskCustomField.name}>
                    <LuSquareCheck size={12} className={styles.checkedIcon}/>
                    {nameWithRequiredMarker}
                </span>
            }
        />
    );
};

export default TaskCustomFieldCheckboxPill;
