import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useDuplicateTask} from "@/hooks/useDuplicateTask";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useTask} from "../../context/TaskDetailContext";

interface DuplicateTaskButtonProps {
    className: string;
}

const DuplicateTaskButton: React.FC<DuplicateTaskButtonProps> = ({className}) => {
    const {t} = useTranslation();
    const task = useTask();
    const {duplicateTaskAndShowToast, isDuplicateTaskLoading} = useDuplicateTask();

    return (
        <Button
            className={className}
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            disabled={isDuplicateTaskLoading}
            loading={isDuplicateTaskLoading}
            onClick={() => duplicateTaskAndShowToast(task.taskId)}
        >
            {t("taskDetailDuplicateButtonLabel")}
        </Button>
    );
};

export default DuplicateTaskButton;
