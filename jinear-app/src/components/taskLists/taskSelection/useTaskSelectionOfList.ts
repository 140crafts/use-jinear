import {isEditable, topmostScope} from "@/keyboard/dom";
import type {TaskDto} from "@/model/be/jinear-core";
import {useCallback, useEffect, useMemo, useState} from "react";
import type {TaskSelection} from "./TaskSelectionContext";

export const useTaskSelectionOfList = (tasksOfPage: TaskDto[], page: number): TaskSelection => {
    const [selectedTaskIds, setSelectedTaskIds] = useState<string[]>([]);
    const [rangeStartTaskId, setRangeStartTaskId] = useState<string>();
    const selectedTasks = useMemo(
        () => tasksOfPage.filter(({taskId}) => selectedTaskIds.includes(taskId)),
        [tasksOfPage, selectedTaskIds]
    );
    const hasSelectedTasks = selectedTasks.length != 0;

    const clearSelection = useCallback(() => {
        setSelectedTaskIds([]);
        setRangeStartTaskId(undefined);
    }, []);

    useEffect(() => {
        clearSelection();
    }, [page, clearSelection]);

    useEffect(() => {
        if (!hasSelectedTasks) {
            return;
        }
        const clearSelectionOnEscape = (event: KeyboardEvent) => {
            const escapeBelongsToAnother = topmostScope() != null || isEditable(document.activeElement);
            if (event.key == "Escape" && !escapeBelongsToAnother) {
                clearSelection();
            }
        };
        // In the capture phase, because an open menu closes on the same Escape and is gone in the bubble phase.
        window.addEventListener("keydown", clearSelectionOnEscape, true);
        return () => window.removeEventListener("keydown", clearSelectionOnEscape, true);
    }, [hasSelectedTasks, clearSelection]);

    const toggleSelected = ({taskId}: TaskDto) => {
        setRangeStartTaskId(taskId);
        setSelectedTaskIds(
            selectedTaskIds.includes(taskId)
                ? selectedTaskIds.filter((selectedTaskId) => selectedTaskId != taskId)
                : [...selectedTaskIds, taskId]
        );
    };

    const selectRangeTo = ({taskId}: TaskDto) => {
        const taskIds = tasksOfPage.map((task) => task.taskId);
        const indexOfTask = taskIds.indexOf(taskId);
        const indexOfRangeStart = rangeStartTaskId ? taskIds.indexOf(rangeStartTaskId) : -1;
        const otherEndOfRange = indexOfRangeStart == -1 ? indexOfTask : indexOfRangeStart;
        const taskIdsOfRange = taskIds.slice(Math.min(indexOfTask, otherEndOfRange), Math.max(indexOfTask, otherEndOfRange) + 1);
        setRangeStartTaskId(taskId);
        setSelectedTaskIds([...new Set([...selectedTaskIds, ...taskIdsOfRange])]);
    };

    return {selectedTasks, toggleSelected, selectRangeTo, clearSelection};
};
