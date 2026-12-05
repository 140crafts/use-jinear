import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuSquare, LuSquareCheck} from "react-icons/lu";
import styles from "./TaskCustomFieldCheckboxEditor.module.css";

interface TaskCustomFieldCheckboxEditorProps {
    checked: boolean;
    disabled: boolean;
    onCheckedChange: (nextChecked: boolean) => void;
}

const TaskCustomFieldCheckboxEditor: React.FC<TaskCustomFieldCheckboxEditorProps> = ({checked, disabled, onCheckedChange}) => {
    const {t} = useTranslation();

    return (
        <button
            type="button"
            role="checkbox"
            aria-checked={checked}
            className={styles.toggle}
            disabled={disabled}
            onClick={() => onCheckedChange(!checked)}
        >
            {checked ? <LuSquareCheck size={16}/> : <LuSquare size={16}/>}
            <span>{checked ? t("taskCustomFieldValueChecked") : t("taskCustomFieldValueUnchecked")}</span>
        </button>
    );
};

export default TaskCustomFieldCheckboxEditor;
