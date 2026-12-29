import type {TaskDto, ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React, {useState} from "react";
import type {PendingTaskWorkflowStatusUpdateByTaskId} from "../ProjectWorkflowStatusBoard";
import ColumnTitle from "./columnTitle/ColumnTitle";
import StatusBoardTaskCard from "./statusBoardTaskCard/StatusBoardTaskCard";
import styles from "./WorkflowStatusColumn.module.css";

interface WorkflowStatusColumnProps {
  workflowStatusDto: ProjectWorkflowStatusDto;
  tasks?: TaskDto[];
  pendingTaskWorkflowStatusUpdateByTaskId?: PendingTaskWorkflowStatusUpdateByTaskId;
  onTaskDrop?: (taskId: string, newWorkflowStatusId: string, dropIndex?: number) => void;
  draggingTaskId?: string | null;
  onDragStart?: (taskId: string) => void;
  onDragEnd?: () => void;
}

const filterByWorkflowStatus = (
  taskDto: TaskDto,
  workflowStatusDto: ProjectWorkflowStatusDto,
  pendingTaskWorkflowStatusUpdateByTaskId?: PendingTaskWorkflowStatusUpdateByTaskId
) => {
  const pendingTaskWorkflowStatusUpdate = pendingTaskWorkflowStatusUpdateByTaskId?.[taskDto.taskId];
  const workflowStatusIdThatBoardShowsForTask = pendingTaskWorkflowStatusUpdate?.newWorkflowStatusId ?? taskDto.workflowStatusId;
  return workflowStatusIdThatBoardShowsForTask == workflowStatusDto.projectWorkflowStatusId;
};

const WorkflowStatusColumn: React.FC<WorkflowStatusColumnProps> = ({
                                                                     workflowStatusDto,
                                                                     tasks,
                                                                     pendingTaskWorkflowStatusUpdateByTaskId,
                                                                     onTaskDrop,
                                                                     draggingTaskId,
                                                                     onDragStart,
                                                                     onDragEnd
                                                                   }) => {
  const [isDragOver, setIsDragOver] = useState(false);
  const [dragOverIndex, setDragOverIndex] = useState<number | null>(null);

  const filteredTasks =
    tasks?.filter((taskDto) => filterByWorkflowStatus(taskDto, workflowStatusDto, pendingTaskWorkflowStatusUpdateByTaskId)) || [];

  const handleDragOver = (e: React.DragEvent<HTMLDivElement>) => {
    e.preventDefault();
    e.dataTransfer.dropEffect = "move";
    setIsDragOver(true);
  };

  const handleDragLeave = (e: React.DragEvent<HTMLDivElement>) => {
    // Only reset if leaving the container entirely
    if (!e.currentTarget.contains(e.relatedTarget as Node)) {
      setIsDragOver(false);
      setDragOverIndex(null);
    }
  };

  const handleCardDragOver = (e: React.DragEvent<HTMLDivElement>, index: number) => {
    e.preventDefault();
    e.stopPropagation();
    setDragOverIndex(index);
  };

  const handleCardDragLeave = () => {
  };

  const handleDrop = (e: React.DragEvent<HTMLDivElement>) => {
    e.preventDefault();
    const taskId = e.dataTransfer.getData("text/plain");
    setIsDragOver(false);
    setDragOverIndex(null);
    onTaskDrop?.(taskId, workflowStatusDto.projectWorkflowStatusId, dragOverIndex ?? undefined);
  };

  const handleContainerDrop = (e: React.DragEvent<HTMLDivElement>) => {
    e.preventDefault();
    const taskId = e.dataTransfer.getData("text/plain");
    setIsDragOver(false);
    setDragOverIndex(null);
    onTaskDrop?.(taskId, workflowStatusDto.projectWorkflowStatusId, filteredTasks.length);
  };

  return (
    <div className={styles.container}>
      <ColumnTitle workflowStatusDto={workflowStatusDto} />
      <div
        className={cn(
          styles.contentContainer,
          filteredTasks?.length === 0 ? styles.gradientBg : undefined,
          { [styles.dragOver]: isDragOver }
        )}
        onDragOver={handleDragOver}
        onDragLeave={handleDragLeave}
        onDrop={handleContainerDrop}
      >
        {filteredTasks.map((taskDto, index) => {
          const isDragging = draggingTaskId === taskDto.taskId;
          const isWorkflowStatusUpdatePending = pendingTaskWorkflowStatusUpdateByTaskId?.[taskDto.taskId] != null;
          const isBeforeDropTarget = dragOverIndex !== null && index >= dragOverIndex && !isDragging;
          return (
            <div
              key={`card-wrapper-${taskDto.taskId}`}
              className={cn(styles.cardWrapper, {
                [styles.shiftDown]: isBeforeDropTarget
              })}
              onDragOver={(e) => handleCardDragOver(e, index)}
              onDragLeave={handleCardDragLeave}
              onDrop={handleDrop}
            >
              <StatusBoardTaskCard
                task={taskDto}
                index={index}
                isDragging={isDragging}
                isWorkflowStatusUpdatePending={isWorkflowStatusUpdatePending}
                onDragStart={() => onDragStart?.(taskDto.taskId)}
                onDragEnd={onDragEnd}
              />
            </div>
          );
        })}
      </div>
    </div>
  );
};

export default WorkflowStatusColumn;
