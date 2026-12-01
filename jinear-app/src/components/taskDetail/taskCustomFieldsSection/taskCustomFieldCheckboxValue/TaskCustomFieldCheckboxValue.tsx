import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React, {useState} from "react";
import {LuSquare, LuSquareCheck} from "react-icons/lu";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";
import styles from "./TaskCustomFieldCheckboxValue.module.css";

interface TaskCustomFieldCheckboxValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

interface CheckboxToggleProps {
    savedChecked: boolean;
    disabled: boolean;
    saveCheckedAndReturnSuccess: (checked: boolean) => Promise<boolean>;
}

const CheckboxToggle: React.FC<CheckboxToggleProps> = ({savedChecked, disabled, saveCheckedAndReturnSuccess}) => {
    const {t} = useTranslation();
    const [checkedOrNullUntilTaskReloads, setCheckedOrNullUntilTaskReloads] = useState<boolean | null>(null);
    const shownChecked = checkedOrNullUntilTaskReloads ?? savedChecked;

    const toggle = () => {
        const nextChecked = !shownChecked;
        setCheckedOrNullUntilTaskReloads(nextChecked);
        saveCheckedAndReturnSuccess(nextChecked).then((success) => {
            if (!success) {
                setCheckedOrNullUntilTaskReloads(null);
            }
        });
    };

    return (
        <button
            type="button"
            role="checkbox"
            aria-checked={shownChecked}
            className={styles.toggle}
            disabled={disabled || checkedOrNullUntilTaskReloads != null}
            onClick={toggle}
        >
            {shownChecked ? <LuSquareCheck size={16}/> : <LuSquare size={16}/>}
            <span>{shownChecked ? t("taskCustomFieldValueChecked") : t("taskCustomFieldValueUnchecked")}</span>
        </button>
    );
};

const TaskCustomFieldCheckboxValue: React.FC<TaskCustomFieldCheckboxValueProps> = ({taskId, taskCustomField, values}) => {
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedChecked = values[0]?.booleanValue == true;

    return (
        <CheckboxToggle
            key={`${savedChecked}`}
            savedChecked={savedChecked}
            disabled={isSaving}
            saveCheckedAndReturnSuccess={(checked) => saveOrClearAndReturnSuccess(checked ? {booleanValue: true} : null)}
        />
    );
};

export default TaskCustomFieldCheckboxValue;
