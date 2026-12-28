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
    const requiredFieldsFirst = [
        ...fieldsOfProject.filter((taskCustomField) => taskCustomField.required),
        ...fieldsOfProject.filter((taskCustomField) => !taskCustomField.required)
    ];

    if (fieldsOfProject.length == 0) {
        return null;
    }

    return (
        <div className={styles.pillRow}>
            {requiredFieldsFirst.map((taskCustomField) => (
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
