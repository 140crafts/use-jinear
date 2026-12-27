import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import Line from "@/components/line/Line";
import type { TaskDto, TaskSearchResultDto } from "@/model/be/jinear-core";
import { useInitializeTaskRelationMutation } from "@/store/api/taskRelationApi";
import {
  changeLoadingModalVisibility,
  closeSearchTaskModal,
  popNewTaskWithSubtaskRelationModal,
  popSearchTaskModal
} from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, { useEffect } from "react";
import { useShowSubTaskListEvenIfNoSubtasks, useTask } from "../context/TaskDetailContext";
import { useRelatedTasksWithAllDetails } from "../relatedTaskRow/useRelatedTasksWithAllDetails";
import styles from "./TaskSubtaskList.module.scss";
import TaskRelationRow from "./taskRelationRow/TaskRelationRow";
import TaskSectionHeader from "../taskSectionHeader/TaskSectionHeader";

interface TaskSubtaskListProps {
}

const TaskSubtaskList: React.FC<TaskSubtaskListProps> = ({}) => {
  const dispatch = useAppDispatch();
  const { t } = useTranslation();
  const showSubTaskListEvenIfNoSubtasks = useShowSubTaskListEvenIfNoSubtasks();

  const [initializeTaskRelation, { isSuccess: isInitializeRelationSuccess, isError: isInitializeRelationError }] =
    useInitializeTaskRelationMutation();

  const task = useTask();
  const relations = task.relatedIn ?? [];
  const tasksWithAllDetails = useRelatedTasksWithAllDetails(task.workspaceId, relations.map((relation) => relation.task));
  const hasSubTasks = task.relatedIn?.filter((relation) => relation.relationType == "SUBTASK")?.length != 0;

  useEffect(() => {
    dispatch(changeLoadingModalVisibility({ visible: false }));
    if (isInitializeRelationSuccess) {
      dispatch(closeSearchTaskModal());
    }
  }, [isInitializeRelationSuccess, isInitializeRelationError]);

  const onExistingTaskSelect = (selectedTask: TaskDto) => {
    dispatch(changeLoadingModalVisibility({ visible: true }));
    initializeTaskRelation({
      taskId: selectedTask.taskId,
      relatedTaskId: task.taskId,
      relation: "SUBTASK"
    });
  };

  const openSearchTaskModal = () => {
    dispatch(
      popSearchTaskModal({
        workspaceId: task.workspaceId,
        projectIds: [task.projectId],
        onSelect: onExistingTaskSelect,
        visible: true
      })
    );
  };

  const popNewTaskModalWithRelation = () => {
    const workspace = task.workspace;
    const project = task.project;
    if (workspace && project) {
      dispatch(
        popNewTaskWithSubtaskRelationModal({
          visible: true,
          subTaskOf: task.taskId,
          workspace,
          project,
          subTaskOfLabel: `[${task.project?.tag}-${task.projectTagNo}] ${task.title}`
        })
      );
    }
  };

  return showSubTaskListEvenIfNoSubtasks || hasSubTasks ? (
    <>
      <div className={styles.container}>
        <TaskSectionHeader title={t("taskSubtaskList")}>
            <Button
              onClick={popNewTaskModalWithRelation}
              variant={ButtonVariants.outline}
              heightVariant={ButtonHeight.short}
              data-tooltip-right={t("taskSubtaskListAddNewTaskButtonTooltip")}
            >
              {t("taskSubtaskListAddNewTaskButton")}
            </Button>
            <Button
              onClick={openSearchTaskModal}
              variant={ButtonVariants.outline}
              heightVariant={ButtonHeight.short}
              data-tooltip-right={t("taskSubtaskListAddExistingTaskButtonTooltip")}
            >
              {t("taskSubtaskListAddExistingTaskButton")}
            </Button>
        </TaskSectionHeader>
        <div className={styles.content}>
          {relations.map((relation, index) => (
            <TaskRelationRow
              key={relation.taskRelationId}
              relation={relation}
              taskWithAllDetails={tasksWithAllDetails.get(relation.task?.taskId ?? "")}
              withBottomBorderLine={index != relations.length - 1}
            />
          ))}

          {!hasSubTasks && <div>{t("taskSubtaskListEmpty")}</div>}
        </div>
      </div>
    </>
  ) : null;
};

export default TaskSubtaskList;
