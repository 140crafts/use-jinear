import type {TaskCustomFieldDto, TaskInitializeCustomFieldValueRequest} from "@/model/be/jinear-core";
import {useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery} from "@/store/api/taskCustomFieldApi";
import {useState} from "react";
import {type EditedTaskCustomFieldValue, valueRequestOrNullWhenEmpty} from "./editedTaskCustomFieldValue";

interface EditedValuesOfProject {
    projectId: string;
    editedValuesByTaskCustomFieldId: Record<string, EditedTaskCustomFieldValue>;
}

const emptyEditedValuesOfProject = (projectId: string): EditedValuesOfProject => ({
    projectId,
    editedValuesByTaskCustomFieldId: {}
});

export const useNewTaskCustomFieldValues = (projectId: string) => {
    const {currentData: workspaceAndProjectFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery({projectId});
    const fieldsOfProject = workspaceAndProjectFieldsCombinedResponse?.data ?? [];
    const [editedValuesOfLastEditedProject, setEditedValuesOfLastEditedProject] = useState<EditedValuesOfProject>(() => emptyEditedValuesOfProject(projectId));

    const editedValuesOfCurrentProject = (editedValuesOfProject: EditedValuesOfProject) =>
        editedValuesOfProject.projectId == projectId ? editedValuesOfProject : emptyEditedValuesOfProject(projectId);
    const {editedValuesByTaskCustomFieldId} = editedValuesOfCurrentProject(editedValuesOfLastEditedProject);

    const valueRequestOrNullOfField = (taskCustomField: TaskCustomFieldDto) =>
        valueRequestOrNullWhenEmpty(taskCustomField.fieldType, editedValuesByTaskCustomFieldId[taskCustomField.taskCustomFieldId]);
    const requiredFieldsWithoutValue = fieldsOfProject.filter(
        (taskCustomField) => taskCustomField.required && valueRequestOrNullOfField(taskCustomField) == null
    );

    const changeEditedValueOfField = (taskCustomFieldId: string, editedValue: EditedTaskCustomFieldValue) => {
        setEditedValuesOfLastEditedProject((previousEditedValuesOfProject) => {
            const previousEditedValuesOfCurrentProject = editedValuesOfCurrentProject(previousEditedValuesOfProject);
            return {
                ...previousEditedValuesOfCurrentProject,
                editedValuesByTaskCustomFieldId: {
                    ...previousEditedValuesOfCurrentProject.editedValuesByTaskCustomFieldId,
                    [taskCustomFieldId]: editedValue
                }
            };
        });
    };

    const valueRequestsOfFilledFields = (): TaskInitializeCustomFieldValueRequest[] =>
        fieldsOfProject.flatMap((taskCustomField) => {
            const valueRequestOrNull = valueRequestOrNullOfField(taskCustomField);
            return valueRequestOrNull ? [{...valueRequestOrNull, taskCustomFieldId: taskCustomField.taskCustomFieldId}] : [];
        });

    return {
        fieldsOfProject,
        editedValuesByTaskCustomFieldId,
        changeEditedValueOfField,
        requiredFieldsWithoutValue,
        valueRequestsOfFilledFields
    };
};

export type NewTaskCustomFieldValues = ReturnType<typeof useNewTaskCustomFieldValues>;
