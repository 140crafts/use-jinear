import {requiredTaskCustomFieldsFirst} from "@/util/requiredTaskCustomFieldsFirst";
import React from "react";
import styles from "./NewTaskCustomFieldsSection.module.css";
import NewTaskCustomFieldPillOfType from "./newTaskCustomFieldPillOfType/NewTaskCustomFieldPillOfType";
import type {NewTaskCustomFieldValues} from "./useNewTaskCustomFieldValues";

interface NewTaskCustomFieldsSectionProps {
    projectIdOfTask: string;
    newTaskCustomFieldValues: NewTaskCustomFieldValues;
}

const NewTaskCustomFieldsSection: React.FC<NewTaskCustomFieldsSectionProps> = ({projectIdOfTask, newTaskCustomFieldValues}) => {
    const {fieldsOfProject, editedValuesByTaskCustomFieldId, changeEditedValueOfField} = newTaskCustomFieldValues;

    if (fieldsOfProject.length == 0) {
        return null;
    }

    return (
        <div className={styles.pillRow}>
            {requiredTaskCustomFieldsFirst(fieldsOfProject).map((taskCustomField) => (
                <NewTaskCustomFieldPillOfType
                    key={taskCustomField.taskCustomFieldId}
                    projectIdOfTask={projectIdOfTask}
                    taskCustomField={taskCustomField}
                    editedValue={editedValuesByTaskCustomFieldId[taskCustomField.taskCustomFieldId]}
                    onEditedValueChange={(nextEditedValue) => changeEditedValueOfField(taskCustomField.taskCustomFieldId, nextEditedValue)}
                />
            ))}
        </div>
    );
};

export default NewTaskCustomFieldsSection;
