import TaskCustomFieldTypeIcon from "@/components/taskCustomFieldTypeIcon/TaskCustomFieldTypeIcon";
import type {TaskCustomFieldType} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {TASK_CUSTOM_FIELD_TYPES} from "@/util/taskCustomFieldTypeRules";
import cn from "classnames";
import React from "react";
import styles from "./TaskCustomFieldTypePicker.module.scss";

interface TaskCustomFieldTypePickerProps {
    pickedFieldType: TaskCustomFieldType;
    fieldTypeIsLocked: boolean;
    pickFieldType: (fieldType: TaskCustomFieldType) => void;
}

const TaskCustomFieldTypePicker: React.FC<TaskCustomFieldTypePickerProps> = ({
                                                                                 pickedFieldType,
                                                                                 fieldTypeIsLocked,
                                                                                 pickFieldType
                                                                             }) => {
    const {t} = useTranslation();
    const selectableFieldTypes = fieldTypeIsLocked ? [pickedFieldType] : TASK_CUSTOM_FIELD_TYPES;

    return (
        <div className={styles.container}>
            <div className={styles.label}>
                <b>{t("taskCustomFieldEditorTypeLabel")}</b>
                <span className={styles.hint}>
                    {fieldTypeIsLocked ? t("taskCustomFieldEditorTypeLockedHint") : t("taskCustomFieldEditorTypeHint")}
                </span>
            </div>
            <div className={styles.typeGrid} role="radiogroup">
                {selectableFieldTypes.map((fieldType) => (
                    <button
                        key={fieldType}
                        type="button"
                        role="radio"
                        aria-checked={fieldType == pickedFieldType}
                        disabled={fieldTypeIsLocked}
                        className={cn(styles.typeTile, fieldType == pickedFieldType && styles.pickedTypeTile)}
                        onClick={() => pickFieldType(fieldType)}
                    >
                        <span className={styles.typeIcon}><TaskCustomFieldTypeIcon fieldType={fieldType} size={14}/></span>
                        <span className={styles.typeText}>
                            <span>{t(`taskCustomFieldType_${fieldType}`)}</span>
                            <span className={styles.hint}>{t(`taskCustomFieldTypeDetail_${fieldType}`)}</span>
                        </span>
                    </button>
                ))}
            </div>
        </div>
    );
};

export default TaskCustomFieldTypePicker;
