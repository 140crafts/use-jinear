import React from "react";
import styles from "./WorkspaceActionButtons.module.css";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {LuClipboardPen, LuListChecks, LuSparkles, LuSquarePen} from "react-icons/lu";
import useTranslation from "@/locals/useTranslation";
import {popNewTaskModal} from "@/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import type {WorkspaceDto} from "@/be/jinear-core";
import {useWorkspaceLastSelectedProjectOrFirstProject} from "@/hooks/useWorkspaceLastSelectedProjectOrFirstProject";
import MenuGroupTitle from "@/components/sideMenu/menuGroupTitle/MenuGroupTitle";
import Logger from "@/util/logger";
import {useLocation, useSearchParams} from "react-router-dom";
import {useActiveProjectsOfAccountInWorkspace} from "@/hooks/useActiveProjectsOfAccountInWorkspace";
import {
    allTasksPath,
    allTasksPathWithUndoneFilter,
    assignmentsPath,
    isOnlyAssigneeTheAccount
} from "@/util/allTasksHelper";
import {selectCurrentAccountId} from "@/slice/accountSlice";
import {queryStateArrayParser} from "@/hooks/useQueryState";

interface WorkspaceActionButtonsProps {
    workspace: WorkspaceDto;
}

const logger = Logger("WorkspaceActionButtons");
const WorkspaceActionButtons: React.FC<WorkspaceActionButtonsProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const project = useWorkspaceLastSelectedProjectOrFirstProject(workspace.workspaceId);
    const {pathname} = useLocation();
    const [searchParams] = useSearchParams();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const assignedToMePath = `/${workspace?.username}/tasks/assigned-to-me`;
    const assignmentsPathOfAccount = currentAccountId ? assignmentsPath(workspace.username, currentAccountId) : assignedToMePath;
    const lastActivitiesPath = `/${workspace?.username}/tasks/last-activities`;
    const allTasksPathOfWorkspace = allTasksPath(workspace.username);
    const isAllTasksPageOpen = pathname?.indexOf(allTasksPathOfWorkspace) != -1;
    const isAssignmentsViewOpen = isAllTasksPageOpen &&
        isOnlyAssigneeTheAccount(queryStateArrayParser<string[]>(searchParams.get("assigneeIds") ?? undefined), currentAccountId);
    const activeProjectsOfAccount = useActiveProjectsOfAccountInWorkspace(workspace.workspaceId);
    const accountHasMoreThanOneProject = activeProjectsOfAccount != null && activeProjectsOfAccount.length > 1;

    const _popNewTaskModal = () => {
        if (workspace && project) {
            dispatch(popNewTaskModal({visible: true, workspace, project}));
        }
    };

    return (
        <div className={styles.container}>
            <MenuGroupTitle label={t("sideMenuYourWorkspaceTitle")}/>
            <div className={styles.buttonsContainer}>

                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.brandColor}
                    className={styles.newTaskButton}
                    onClick={_popNewTaskModal}
                    shortcut="newTask"
                    disabled={!workspace || !project}
                >
                    <LuSquarePen/>
                    <b>{t("sideMenuNewTask")}</b>
                </Button>

                <Button
                    className={styles.button}
                    href={lastActivitiesPath}
                    shortcut="lastActivities"
                    variant={pathname?.indexOf(lastActivitiesPath) != -1 ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                >
                    <LuSparkles className={styles.icon}/>
                    {t("mainFeaturesMenuLabelLastActivities")}
                </Button>

                <Button
                    className={styles.button}
                    href={assignmentsPathOfAccount}
                    shortcut="assignedToMe"
                    variant={isAssignmentsViewOpen ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                >
                    <LuClipboardPen className={styles.icon}/>
                    {t("mainFeaturesMenuLabelAssignedToMe")}
                </Button>

                {accountHasMoreThanOneProject && (
                    <Button
                        className={styles.button}
                        href={allTasksPathWithUndoneFilter(workspace.username)}
                        variant={isAllTasksPageOpen && !isAssignmentsViewOpen ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                    >
                        <LuListChecks className={styles.icon}/>
                        {t("mainFeaturesMenuLabelAllTasks")}
                    </Button>
                )}

            </div>
        </div>
    );
};

export default WorkspaceActionButtons;