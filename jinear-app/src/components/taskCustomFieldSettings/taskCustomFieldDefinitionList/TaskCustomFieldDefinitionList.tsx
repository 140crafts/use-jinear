import {useDragToReorder} from "@/hooks/useDragToReorder";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import styles from "./TaskCustomFieldDefinitionList.module.css";
import TaskCustomFieldDefinitionRow from "./taskCustomFieldDefinitionRow/TaskCustomFieldDefinitionRow";

export interface TaskCustomFieldEditingActions {
    submitOrderedTaskCustomFieldIds: (orderedTaskCustomFieldIds: string[]) => void;
    openEditorOfField: (taskCustomField: TaskCustomFieldDto) => void;
    removeFieldAndItsValues: (taskCustomField: TaskCustomFieldDto) => void;
}

interface TaskCustomFieldDefinitionListProps {
    taskCustomFields: TaskCustomFieldDto[];
    editingActionsOrUndefinedForReadOnlyList?: TaskCustomFieldEditingActions;
}

const TaskCustomFieldDefinitionList: React.FC<TaskCustomFieldDefinitionListProps> = ({
                                                                                         taskCustomFields,
                                                                                         editingActionsOrUndefinedForReadOnlyList
                                                                                     }) => {
    const fieldCount = taskCustomFields.length;
    const orderChangeable = editingActionsOrUndefinedForReadOnlyList != null && fieldCount > 1;

    const moveField = (fromIndex: number, toIndex: number) => {
        if (fromIndex == toIndex || toIndex < 0 || toIndex >= fieldCount) {
            return;
        }
        const orderedTaskCustomFields = [...taskCustomFields];
        const [movedTaskCustomField] = orderedTaskCustomFields.splice(fromIndex, 1);
        orderedTaskCustomFields.splice(toIndex, 0, movedTaskCustomField);
        editingActionsOrUndefinedForReadOnlyList?.submitOrderedTaskCustomFieldIds(
            orderedTaskCustomFields.map((taskCustomField) => taskCustomField.taskCustomFieldId)
        );
    };

    const {draggedIndex, dragOverIndex, dragHandlersOfItemAt} = useDragToReorder(moveField);

    return (
        <div className={styles.container}>
            {taskCustomFields.map((taskCustomField, index) => (
                <TaskCustomFieldDefinitionRow
                    key={taskCustomField.taskCustomFieldId}
                    taskCustomField={taskCustomField}
                    editable={editingActionsOrUndefinedForReadOnlyList != null}
                    orderChangeable={orderChangeable}
                    className={cn({
                        [styles.dragging]: draggedIndex === index,
                        [styles.dragOver]: dragOverIndex === index
                    })}
                    dragHandlers={dragHandlersOfItemAt(index)}
                    canMoveUp={index > 0}
                    canMoveDown={index < fieldCount - 1}
                    onMoveUp={() => moveField(index, index - 1)}
                    onMoveDown={() => moveField(index, index + 1)}
                    onEdit={() => editingActionsOrUndefinedForReadOnlyList?.openEditorOfField(taskCustomField)}
                    onRemove={() => editingActionsOrUndefinedForReadOnlyList?.removeFieldAndItsValues(taskCustomField)}
                />
            ))}
        </div>
    );
};

export default TaskCustomFieldDefinitionList;
