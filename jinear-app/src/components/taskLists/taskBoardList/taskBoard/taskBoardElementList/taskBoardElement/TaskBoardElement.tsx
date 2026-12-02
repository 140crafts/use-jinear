import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import TaskRow from "@/components/taskRow/TaskRow";
import type { TaskBoardEntryDto } from "@/be/jinear-core";
import { useDeleteTaskBoardEntryMutation } from "@/api/taskBoardEntryApi";
import { changeLoadingModalVisibility, closeDialogModal, popDialogModal } from "@/slice/modalSlice";
import { useAppDispatch } from "@/store";
import useTranslation from "@/locals/useTranslation";
import React, { useEffect } from "react";
import { IoRemoveCircleOutline } from "react-icons/io5";
import styles from "./TaskBoardElement.module.scss";

interface TaskBoardElementProps {
  item: TaskBoardEntryDto;
}

const TaskBoardElement: React.FC<TaskBoardElementProps> = ({ item }) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();

  const [deleteTaskBoardEntry, { isLoading: isDeleteEntryLoading }] = useDeleteTaskBoardEntryMutation();

  useEffect(() => {
    dispatch(changeLoadingModalVisibility({ visible: isDeleteEntryLoading }));
  }, [isDeleteEntryLoading]);

  const removeElementFromBoard = () => {
    dispatch(closeDialogModal());
    deleteTaskBoardEntry({ taskBoardEntryId: item.taskBoardEntryId, taskBoardId: item.taskBoardId });
  };

  const popRemoveFromBoardConfirmation = () => {
    dispatch(
      popDialogModal({
        visible: true,
        title: t("taskBoardEntryDeleteAreYouSureTitle"),
        content: t("taskBoardEntryDeleteAreYouSureText"),
        confirmButtonLabel: t("taskBoardEntryDeleteAreYouSureConfirmLabel"),
        onConfirm: removeElementFromBoard,
      })
    );
  };

  return (
    <div className={styles.itemContainer}>
      <TaskRow
        className={styles.taskRow}
        task={item.task}
        withBottomBorderLine={false}
        customFieldValuesAreShown={true}
        additionalActionsBeforeMenuButton={
          <Button
            heightVariant={ButtonHeight.short}
            variant={ButtonVariants.filled}
            data-tooltip-right={t("taskBoardItemRemoveElementTooltip")}
            onClick={popRemoveFromBoardConfirmation}
          >
            <IoRemoveCircleOutline size={14} />
          </Button>
        }
      />
    </div>
  );
};

export default TaskBoardElement;
