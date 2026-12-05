import type {TaskCustomFieldDto, TaskInitializeCustomFieldValueRequest} from "@/model/be/jinear-core";
import {useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery} from "@/store/api/taskCustomFieldApi";
import {useState} from "react";
import {type EditedTaskCustomFieldValue, valueRequestOrNullWhenEmpty} from "./editedTaskCustomFieldValue";

interface EditedValuesOfTeam {
    teamId: string;
    editedValuesByTaskCustomFieldId: Record<string, EditedTaskCustomFieldValue>;
}

const emptyEditedValuesOfTeam = (teamId: string): EditedValuesOfTeam => ({
    teamId,
    editedValuesByTaskCustomFieldId: {}
});

export const useNewTaskCustomFieldValues = (teamId: string) => {
    const {currentData: workspaceAndTeamFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery({teamId});
    const fieldsOfTeam = workspaceAndTeamFieldsCombinedResponse?.data ?? [];
    const [editedValuesOfLastEditedTeam, setEditedValuesOfLastEditedTeam] = useState<EditedValuesOfTeam>(() => emptyEditedValuesOfTeam(teamId));

    const editedValuesOfCurrentTeam = (editedValuesOfTeam: EditedValuesOfTeam) =>
        editedValuesOfTeam.teamId == teamId ? editedValuesOfTeam : emptyEditedValuesOfTeam(teamId);
    const {editedValuesByTaskCustomFieldId} = editedValuesOfCurrentTeam(editedValuesOfLastEditedTeam);

    const valueRequestOrNullOfField = (taskCustomField: TaskCustomFieldDto) =>
        valueRequestOrNullWhenEmpty(taskCustomField.fieldType, editedValuesByTaskCustomFieldId[taskCustomField.taskCustomFieldId]);
    const requiredFieldsWithoutValue = fieldsOfTeam.filter(
        (taskCustomField) => taskCustomField.required && valueRequestOrNullOfField(taskCustomField) == null
    );

    const changeEditedValueOfField = (taskCustomFieldId: string, editedValue: EditedTaskCustomFieldValue) => {
        setEditedValuesOfLastEditedTeam((previousEditedValuesOfTeam) => {
            const previousEditedValuesOfCurrentTeam = editedValuesOfCurrentTeam(previousEditedValuesOfTeam);
            return {
                ...previousEditedValuesOfCurrentTeam,
                editedValuesByTaskCustomFieldId: {
                    ...previousEditedValuesOfCurrentTeam.editedValuesByTaskCustomFieldId,
                    [taskCustomFieldId]: editedValue
                }
            };
        });
    };

    const valueRequestsOfFilledFields = (): TaskInitializeCustomFieldValueRequest[] =>
        fieldsOfTeam.flatMap((taskCustomField) => {
            const valueRequestOrNull = valueRequestOrNullOfField(taskCustomField);
            return valueRequestOrNull ? [{...valueRequestOrNull, taskCustomFieldId: taskCustomField.taskCustomFieldId}] : [];
        });

    return {
        fieldsOfTeam,
        editedValuesByTaskCustomFieldId,
        changeEditedValueOfField,
        requiredFieldsWithoutValue,
        valueRequestsOfFilledFields
    };
};

export type NewTaskCustomFieldValues = ReturnType<typeof useNewTaskCustomFieldValues>;
