import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuPanel, {anchorOfTrigger, type DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import {useDuplicateTask} from "@/hooks/useDuplicateTask";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {popTaskActionMenu} from "@/store/slice/modalSlice";
import React, {useCallback, useState} from "react";
import {LuBell, LuBellOff, LuCopy, LuListChecks, LuSettings2, LuUsers} from "react-icons/lu";
import {useTask} from "../../context/TaskDetailContext";
import {useAddChecklistToTask} from "./useAddChecklistToTask";
import {useTaskSubscription} from "./useTaskSubscription";

interface TaskMoreActionsButtonProps {
    className?: string;
}

const TaskMoreActionsButton: React.FC<TaskMoreActionsButtonProps> = ({className}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const task = useTask();
    const [anchor, setAnchor] = useState<DropdownMenuAnchor | null>(null);
    const {addChecklist, isAddChecklistLoading} = useAddChecklistToTask(task);
    const {duplicateTaskAndShowToast, isDuplicateTaskLoading} = useDuplicateTask();
    const {isSubscribed, isSubscriptionUnknown, isToggleSubscriptionLoading, toggleSubscription} = useTaskSubscription(task);

    const accountCanManageFields = useWorkspaceOwnerOrAdminOrProjectAdmin({workspaceId: task.workspaceId, projectId: task.projectId});
    const projectCustomFieldSettingsPath = `/${task.workspace?.username}/tasks/${task.project?.username}/settings?tab=custom-fields`;
    const hasCollaborators = (task.taskCollaborators?.length ?? 0) != 0;
    const isAnyActionLoading = isAddChecklistLoading || isDuplicateTaskLoading || isToggleSubscriptionLoading;

    const open = (event: React.MouseEvent<HTMLElement>) => {
        setAnchor(anchorOfTrigger(event.currentTarget));
    };

    const close = useCallback(() => setAnchor(null), []);

    const openCollaboratorsMenu = () => {
        if (anchor) {
            dispatch(popTaskActionMenu({visible: true, menuType: "collaborators", tasks: [task], anchor}));
        }
    };

    return (
        <>
            <Button
                className={className}
                variant={ButtonVariants.outline}
                heightVariant={ButtonHeight.short}
                disabled={isAnyActionLoading}
                loading={isAnyActionLoading}
                onClick={open}
                aria-haspopup="menu"
                aria-expanded={anchor != null}
            >
                {t("taskDetailMoreActionsButtonLabel")}
            </Button>
            {anchor && (
                <DropdownMenuPanel label={t("taskDetailMoreActionsButtonLabel")} anchor={anchor} onClose={close}>
                    {!hasCollaborators && (
                        <DropdownMenuItem
                            icon={<LuUsers/>}
                            label={t("taskDetailAddCollaborators")}
                            onSelect={openCollaboratorsMenu}
                        />
                    )}
                    <DropdownMenuItem
                        icon={<LuListChecks/>}
                        label={t("taskDetailAddChecklistButtonLabel")}
                        onSelect={addChecklist}
                    />
                    <DropdownMenuItem
                        icon={isSubscribed ? <LuBellOff/> : <LuBell/>}
                        label={isSubscribed ? t("taskSubscriptionActionButtonUnsubscribe") : t("taskSubscriptionActionButtonSubscribe")}
                        title={isSubscribed ? undefined : t("taskSubscriptionActionButtonSubscribeTooltip")}
                        disabled={isSubscriptionUnknown}
                        onSelect={toggleSubscription}
                    />
                    <DropdownMenuItem
                        icon={<LuCopy/>}
                        label={t("taskDetailDuplicateButtonLabel")}
                        onSelect={() => duplicateTaskAndShowToast(task.taskId)}
                    />
                    {accountCanManageFields && (
                        <DropdownMenuItem
                            icon={<LuSettings2/>}
                            label={t("taskDetailManageCustomFieldsLabel")}
                            href={projectCustomFieldSettingsPath}
                        />
                    )}
                </DropdownMenuPanel>
            )}
        </>
    );
};

export default TaskMoreActionsButton;
