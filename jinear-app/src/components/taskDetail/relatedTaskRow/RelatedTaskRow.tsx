import TaskRow from "@/components/taskRow/TaskRow";
import useTranslation from "@/locales/useTranslation";
import type {RelatedTaskDto, TaskDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./RelatedTaskRow.module.css";

interface RelatedTaskRowProps {
    relatedTask?: RelatedTaskDto | null;
    taskWithAllDetails?: TaskDto;
    withBottomBorderLine: boolean;
    additionalActionsAfterMenuButton?: React.ReactNode;
}

const RelatedTaskRow: React.FC<RelatedTaskRowProps> = ({
                                                           relatedTask,
                                                           taskWithAllDetails,
                                                           withBottomBorderLine,
                                                           additionalActionsAfterMenuButton
                                                       }) => {
    const {t} = useTranslation();

    if (!relatedTask) {
        return <div className={styles.noAccessLabel}>{t("taskRelatedTaskNoAccess")}</div>;
    }

    // Read only until all details are here: a related task has no collaborators, and the collaborator picker of the row menu would remove them.
    return (
        <TaskRow
            task={taskWithAllDetails ?? relatedTask}
            readOnly={taskWithAllDetails == null}
            customFieldValuesAreShown={true}
            withBottomBorderLine={withBottomBorderLine}
            additionalActionsAfterMenuButton={additionalActionsAfterMenuButton}
        />
    );
};

export default RelatedTaskRow;
