import SelectDeselectButton from "@/components/selectDeselectButton/SelectDeselectButton";
import TaskCustomFieldIcon from "@/components/taskCustomFieldIcon/TaskCustomFieldIcon";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./TaskCustomFieldPill.module.css";

interface TaskCustomFieldPillProps {
    taskCustomField: TaskCustomFieldDto;
    valueTextOrNullWhenEmpty: string | null;
    shownValue?: React.ReactNode;
    disabled?: boolean;
    onClick: () => void;
    onClear: () => void;
}

const TaskCustomFieldPill: React.FC<TaskCustomFieldPillProps> = ({
                                                                     taskCustomField,
                                                                     valueTextOrNullWhenEmpty,
                                                                     shownValue = valueTextOrNullWhenEmpty,
                                                                     disabled = false,
                                                                     onClick,
                                                                     onClear
                                                                 }) => {
    return (
        <SelectDeselectButton
            hasSelection={valueTextOrNullWhenEmpty != null}
            onPickClick={onClick}
            onUnpickClick={onClear}
            withoutUnpickButton={taskCustomField.required}
            disabled={disabled}
            emptySelectionComponent={
                <span className={styles.pillContent} title={taskCustomField.name}>
                    <TaskCustomFieldIcon taskCustomField={taskCustomField} size={12}/>
                    <span className={styles.singleLineText}>{taskCustomField.name}</span>
                    {taskCustomField.required && <span className={styles.requiredMarker}>*</span>}
                </span>
            }
            selectedComponent={
                <span className={styles.pillContent} title={`${taskCustomField.name}: ${valueTextOrNullWhenEmpty}`}>
                    <TaskCustomFieldIcon taskCustomField={taskCustomField} size={12}/>
                    <span className={styles.fieldNameBeforeValue}>{taskCustomField.name}:</span>
                    <span className={styles.singleLineText}>{shownValue}</span>
                </span>
            }
        />
    );
};

export default TaskCustomFieldPill;
