import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import {popNewTaskModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import {useLocation} from "react-router-dom";
import React from "react";
import {IoAdd, IoList} from "react-icons/io5";
import styles from "./TasksMenu.module.css";

interface TasksMenuProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const TasksMenu: React.FC<TasksMenuProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {pathname} = useLocation();
    const tasksPath = `/${workspace.username}/tasks/${project.username}/tasks`;

    const popNewTask = () => {
        dispatch(popNewTaskModal({visible: true, workspace, project}));
    };

    return (
        <div className={styles.container}>
            <Button
                className={styles.labelButton}
                variant={tasksPath == pathname ? ButtonVariants.filled : ButtonVariants.hoverFilled2}
                href={`/${workspace.username}/tasks/${project.username}/tasks`}
            >
                <IoList/>
                <div>{t("sideMenuProjectActionButtonLabelTasks")}</div>
            </Button>
            <div className={styles.actionButtonsContainer}>
                {project.projectState == "ACTIVE" && (
                    <Button
                        variant={ButtonVariants.hoverFilled2}
                        heightVariant={ButtonHeight.short}
                        data-tooltip-right={t("sideMenuNewTask")}
                        onClick={popNewTask}
                    >
                        <IoAdd/>
                    </Button>
                )}
            </div>
        </div>
    );
};

export default TasksMenu;
