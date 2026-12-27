import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useUpdateTaskOptimistically} from "@/hooks/useUpdateTaskOptimistically";
import useTranslation from "@/locales/useTranslation";
import type {TaskDto, TaskRelationDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useDeleteTaskRelationMutation} from "@/store/api/taskRelationApi";
import {closeDialogModal, popDialogModal} from "@/store/slice/modalSlice";
import React from "react";
import {IoRemoveCircleOutline} from "react-icons/io5";
import {useTask} from "../../context/TaskDetailContext";
import RelatedTaskRow from "../../relatedTaskRow/RelatedTaskRow";

interface TaskRelationRowProps {
    relation: TaskRelationDto;
    taskWithAllDetails?: TaskDto;
    withBottomBorderLine: boolean;
}

const TaskRelationRow: React.FC<TaskRelationRowProps> = ({relation, taskWithAllDetails, withBottomBorderLine}) => {
    const dispatch = useAppDispatch();
    const {t} = useTranslation();
    const task = useTask();
    const updateTaskOptimistically = useUpdateTaskOptimistically(task);
    const [deleteTaskRelation] = useDeleteTaskRelationMutation();

    const removeRelation = () => {
        dispatch(closeDialogModal());
        const relationId = relation.taskRelationId;
        updateTaskOptimistically(
            {relatedIn: task.relatedIn?.filter((otherRelation) => otherRelation.taskRelationId != relationId)},
            () => deleteTaskRelation({relationId})
        );
    };

    const popAreYouSureModal = () => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("taskRelationUnlink_dialogModalTitle"),
                content: t("taskRelationUnlink_dialogModalContent"),
                confirmButtonLabel: t("taskRelationUnlink_dialogModalConfirmLabel"),
                onConfirm: removeRelation,
            })
        );
    };

    return (
        <RelatedTaskRow
            relatedTask={relation.task}
            taskWithAllDetails={taskWithAllDetails}
            withBottomBorderLine={withBottomBorderLine}
            additionalActionsAfterMenuButton={
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.filled}
                    data-tooltip-right={t("taskRelationUnlink_dialogModalTitle")}
                    aria-label={t("taskRelationUnlink_dialogModalTitle")}
                    onClick={popAreYouSureModal}
                >
                    <IoRemoveCircleOutline size={14}/>
                </Button>
            }
        />
    );
};

export default TaskRelationRow;
