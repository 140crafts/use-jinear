import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import Line from "@/components/line/Line";
import type {ProjectDto, WorkspaceDto} from "@/be/jinear-core";
import useTranslation from "@/locals/useTranslation";
import FilterRows from "@/components/taskLists/taskListFilterBar/filterRows/FilterRows";
import type {TaskBoardViewType} from "@/components/taskLists/taskBoardList/useTaskBoardDisplayState";
import cn from "classnames";
import React from "react";
import {IoList, IoStatsChart} from "react-icons/io5";
import {LuSquarePlus} from "react-icons/lu";
import styles from "./TaskBoardListToolbar.module.css";

interface TaskBoardListToolbarProps {
    project: ProjectDto;
    workspace: WorkspaceDto;
    viewType: TaskBoardViewType;
    onViewTypeChange: (nextViewType: TaskBoardViewType) => void;
    onNewBoardClick?: () => void;
}

const TaskBoardListToolbar: React.FC<TaskBoardListToolbarProps> = ({
                                                                       project,
                                                                       workspace,
                                                                       viewType,
                                                                       onViewTypeChange,
                                                                       onNewBoardClick
                                                                   }) => {
    const {t} = useTranslation();

    const variantOf = (buttonViewType: TaskBoardViewType) =>
        buttonViewType == viewType ? ButtonVariants.filled2 : ButtonVariants.filled;

    return (
        <div className={styles.container}>
            <FilterRows
                workspace={workspace}
                project={project}
                buttonsOnRight={
                    <div className={styles.buttons}>
                        {onNewBoardClick &&
                            <Button
                                variant={ButtonVariants.filled}
                                heightVariant={ButtonHeight.short}
                                className={styles.newBoardButton}
                                onClick={onNewBoardClick}
                            >
                                <LuSquarePlus className={"icon"}/>
                                {t("taskBoardsListEmptyButton")}
                            </Button>}
                        <div className={styles.viewTypeSwitch}>
                            <Button
                                variant={variantOf("list")}
                                heightVariant={ButtonHeight.short}
                                className={styles.viewTypeButton}
                                aria-pressed={viewType == "list"}
                                onClick={() => onViewTypeChange("list")}
                            >
                                <IoList className={"icon"}/>
                                {t("taskListTitleAndViewTypeListLabel")}
                            </Button>
                            <Button
                                variant={variantOf("column")}
                                heightVariant={ButtonHeight.short}
                                className={styles.viewTypeButton}
                                aria-pressed={viewType == "column"}
                                onClick={() => onViewTypeChange("column")}
                            >
                                <IoStatsChart className={cn("icon", styles.statusColumnsIcon)}/>
                                {t("taskListTitleAndViewTypeStatusColumnsLabel")}
                            </Button>
                        </div>
                    </div>
                }
            />
            <Line/>
        </div>
    );
};

export default TaskBoardListToolbar;
