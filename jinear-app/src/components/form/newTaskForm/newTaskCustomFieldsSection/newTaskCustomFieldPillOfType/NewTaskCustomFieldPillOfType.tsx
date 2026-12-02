import TaskCustomFieldCheckboxPill from "@/components/taskCustomFieldValueEditor/taskCustomFieldCheckboxEditor/TaskCustomFieldCheckboxPill";
import TaskCustomFieldDatePill from "@/components/taskCustomFieldValueEditor/taskCustomFieldDateEditor/TaskCustomFieldDatePill";
import TaskCustomFieldMemberPill from "@/components/taskCustomFieldValueEditor/taskCustomFieldMemberEditor/TaskCustomFieldMemberPill";
import TaskCustomFieldNumberPill from "@/components/taskCustomFieldValueEditor/taskCustomFieldNumberEditor/TaskCustomFieldNumberPill";
import TaskCustomFieldSelectPill from "@/components/taskCustomFieldValueEditor/taskCustomFieldSelectEditor/TaskCustomFieldSelectPill";
import TaskCustomFieldTextPill from "@/components/taskCustomFieldValueEditor/taskCustomFieldTextEditor/TaskCustomFieldTextPill";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import type {EditedTaskCustomFieldValue} from "../editedTaskCustomFieldValue";

interface NewTaskCustomFieldPillOfTypeProps {
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    editedValue: EditedTaskCustomFieldValue | undefined;
    onEditedValueChange: (nextEditedValue: EditedTaskCustomFieldValue) => void;
}

const NewTaskCustomFieldPillOfType: React.FC<NewTaskCustomFieldPillOfTypeProps> = ({
                                                                                       teamIdOfTask,
                                                                                       taskCustomField,
                                                                                       editedValue,
                                                                                       onEditedValueChange
                                                                                   }) => {
    switch (taskCustomField.fieldType) {
        case "TEXT":
            return (
                <TaskCustomFieldTextPill
                    taskCustomField={taskCustomField}
                    textOrNull={editedValue?.textOrNull ?? null}
                    onTextChange={(textOrNull) => onEditedValueChange({textOrNull})}
                />
            );
        case "NUMBER":
            return (
                <TaskCustomFieldNumberPill
                    taskCustomField={taskCustomField}
                    numberOrNull={editedValue?.numberOrNull ?? null}
                    onNumberChange={(numberOrNull) => onEditedValueChange({numberOrNull})}
                />
            );
        case "CHECKBOX":
            return (
                <TaskCustomFieldCheckboxPill
                    taskCustomField={taskCustomField}
                    checked={editedValue?.checked == true}
                    onCheckedChange={(checked) => onEditedValueChange({checked})}
                />
            );
        case "SELECT":
            return (
                <TaskCustomFieldSelectPill
                    teamIdOfTask={teamIdOfTask}
                    taskCustomField={taskCustomField}
                    pickedOptions={editedValue?.pickedOptions ?? []}
                    onPickedOptionsChange={(pickedOptions) => onEditedValueChange({pickedOptions})}
                />
            );
        case "MEMBER":
            return (
                <TaskCustomFieldMemberPill
                    teamIdOfTask={teamIdOfTask}
                    taskCustomField={taskCustomField}
                    pickedMembers={editedValue?.pickedMembers ?? []}
                    onPickedMembersChange={(pickedMembers) => onEditedValueChange({pickedMembers})}
                />
            );
        case "DATE":
            return (
                <TaskCustomFieldDatePill
                    taskCustomField={taskCustomField}
                    localDateOrNull={editedValue?.localDateOrNull ?? null}
                    onLocalDateChange={(localDateOrNull) => onEditedValueChange({localDateOrNull})}
                />
            );
        default:
            return null;
    }
};

export default NewTaskCustomFieldPillOfType;
