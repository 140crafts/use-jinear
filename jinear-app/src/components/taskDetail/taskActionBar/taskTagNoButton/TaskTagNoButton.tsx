import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {copyTextToClipboard} from "@/util/clipboard";
import {HOST} from "@/util/constants";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import toast from "react-hot-toast";
import {useTask} from "../../context/TaskDetailContext";

interface TaskTagNoButtonProps {
    className?: string;
}

const TaskTagNoButton: React.FC<TaskTagNoButtonProps> = ({className}) => {
    const task = useTask();
    const {t} = useTranslation();

    const copyToClipboard = () => {
        const projectTag = task.project?.tag;
        const projectTagNo = task.projectTagNo;
        const tag = `${projectTag}-${projectTagNo}`;
        const taskLink = `${task.workspace?.username}/task/${tag}`;
        copyTextToClipboard(`${HOST}/${taskLink}`);
        toast(t("newTaskCreatedToastCopiedToClipboard"));
    };

    return (
        <Button
            onClick={copyToClipboard}
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            className={className}
            data-tooltip-right={t("taskDetailCopyLinkTooltip")}
        >
            <b>{task.project?.tag}-{task.projectTagNo}</b>
        </Button>
    );
};

export default TaskTagNoButton;
