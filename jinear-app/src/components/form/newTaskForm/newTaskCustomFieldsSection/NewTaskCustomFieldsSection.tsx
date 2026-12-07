import React from "react";
import styles from "./NewTaskCustomFieldsSection.module.css";
import NewTaskCustomFieldPillOfType from "./newTaskCustomFieldPillOfType/NewTaskCustomFieldPillOfType";
import type {NewTaskCustomFieldValues} from "./useNewTaskCustomFieldValues";

interface NewTaskCustomFieldsSectionProps {
    teamIdOfTask: string;
    newTaskCustomFieldValues: NewTaskCustomFieldValues;
}

const NewTaskCustomFieldsSection: React.FC<NewTaskCustomFieldsSectionProps> = ({teamIdOfTask, newTaskCustomFieldValues}) => {
    const {fieldsOfTeam, editedValuesByTaskCustomFieldId, changeEditedValueOfField} = newTaskCustomFieldValues;
    const requiredFieldsFirst = [
        ...fieldsOfTeam.filter((taskCustomField) => taskCustomField.required),
        ...fieldsOfTeam.filter((taskCustomField) => !taskCustomField.required)
    ];

    if (fieldsOfTeam.length == 0) {
        return null;
    }

    return (
        <div className={styles.pillRow}>
            {requiredFieldsFirst.map((taskCustomField) => (
                <NewTaskCustomFieldPillOfType
                    key={taskCustomField.taskCustomFieldId}
                    teamIdOfTask={teamIdOfTask}
                    taskCustomField={taskCustomField}
                    editedValue={editedValuesByTaskCustomFieldId[taskCustomField.taskCustomFieldId]}
                    onEditedValueChange={(nextEditedValue) => changeEditedValueOfField(taskCustomField.taskCustomFieldId, nextEditedValue)}
                />
            ))}
        </div>
    );
};

export default NewTaskCustomFieldsSection;
