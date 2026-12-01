import type React from "react";
import {useState} from "react";

export type DragToReorderHandlers = Pick<
    React.HTMLAttributes<HTMLDivElement>,
    "onDragStart" | "onDragOver" | "onDragLeave" | "onDragEnd" | "onDrop"
>;

export const useDragToReorder = (moveItem: (fromIndex: number, toIndex: number) => void) => {
    const [draggedIndex, setDraggedIndex] = useState<number | null>(null);
    const [dragOverIndex, setDragOverIndex] = useState<number | null>(null);

    const endDrag = () => {
        setDraggedIndex(null);
        setDragOverIndex(null);
    };

    const dragHandlersOfItemAt = (index: number): DragToReorderHandlers => ({
        onDragStart: (e) => {
            setDraggedIndex(index);
            e.dataTransfer.effectAllowed = "move";
            e.dataTransfer.setData("text/plain", `${index}`);
        },
        onDragOver: (e) => {
            if (draggedIndex === null) {
                return;
            }
            e.preventDefault();
            e.dataTransfer.dropEffect = "move";
            setDragOverIndex(index);
        },
        onDragLeave: () => {
            setDragOverIndex(null);
        },
        onDragEnd: endDrag,
        onDrop: (e) => {
            e.preventDefault();
            if (draggedIndex !== null) {
                moveItem(draggedIndex, index);
            }
            endDrag();
        }
    });

    return {draggedIndex, dragOverIndex, dragHandlersOfItemAt};
};
