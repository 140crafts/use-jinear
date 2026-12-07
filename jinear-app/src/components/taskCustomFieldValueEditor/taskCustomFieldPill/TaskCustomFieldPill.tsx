import SelectDeselectButton from "@/components/selectDeselectButton/SelectDeselectButton";
import TaskCustomFieldTypeIcon from "@/components/taskCustomFieldTypeIcon/TaskCustomFieldTypeIcon";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./TaskCustomFieldPill.module.css";

interface TaskCustomFieldPillProps {
    taskCustomField: TaskCustomFieldDto;
    shownValueOrNullWhenEmpty: React.ReactNode | null;
    disabled?: boolean;
    onClick: () => void;
    onClear: () => void;
}

const TaskCustomFieldPill: React.FC<TaskCustomFieldPillProps> = ({
                                                                     taskCustomField,
                                                                     shownValueOrNullWhenEmpty,
                                                                     disabled = false,
                                                                     onClick,
                                                                     onClear
                                                                 }) => {
    return (
        <SelectDeselectButton
            hasSelection={shownValueOrNullWhenEmpty != null}
            onPickClick={onClick}
            onUnpickClick={onClear}
            withoutUnpickButton={taskCustomField.required}
            disabled={disabled}
            emptySelectionComponent={
                <span className={styles.pillContent}>
                    <TaskCustomFieldTypeIcon fieldType={taskCustomField.fieldType} size={12}/>
                    <span className={styles.singleLineText}>{taskCustomField.name}</span>
                    {taskCustomField.required && <span className={styles.requiredMarker}>*</span>}
                </span>
            }
            selectedComponent={
                <span className={styles.pillContent}>
                    <TaskCustomFieldTypeIcon fieldType={taskCustomField.fieldType} size={12}/>
                    <span className={styles.fieldNameBeforeValue}>{taskCustomField.name}:</span>
                    <span className={styles.singleLineText}>{shownValueOrNullWhenEmpty}</span>
                </span>
            }
        />
    );
};

export default TaskCustomFieldPill;
