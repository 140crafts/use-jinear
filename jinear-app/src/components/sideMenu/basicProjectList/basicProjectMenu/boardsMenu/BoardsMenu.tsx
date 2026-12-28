import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type { ProjectDto, WorkspaceDto } from "@/model/be/jinear-core";
import { useRetrieveAllTaskBoardsQuery } from "@/store/api/taskBoardListingApi";
import { shortenStringIfMoreThanMaxLength } from "@/util/textUtil";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./BoardsMenu.module.css";
import BoardItemButton from "./boardItemButton/BoardItemButton";
import BoardsMenuTitle from "./boardsMenuTitle/BoardsMenuTitle";
import { useFeatureFlag } from "@/hooks/useFeatureFlag";

interface BoardsMenuProps {
  workspace: WorkspaceDto;
  project: ProjectDto;
}

const VISIBLE_SIZE = 4;

const BoardsMenu: React.FC<BoardsMenuProps> = ({ workspace, project }) => {
  const { t } = useTranslation();
  const extendedSideMenuProjectActionButtonsVisible = useFeatureFlag("EXTENDED_SIDE_MENU_PROJECT_ACTION_BUTTONS_VISIBLE");
  const { currentData: taskBoardListingResponse, isFetching } = useRetrieveAllTaskBoardsQuery({ ...project });
  const hasMore =
    taskBoardListingResponse?.data.totalElements != null && taskBoardListingResponse?.data.totalElements > VISIBLE_SIZE;
  const notVisibleSize = hasMore ? taskBoardListingResponse?.data.totalElements - VISIBLE_SIZE : 0;

  return (
    <div className={styles.container}>
      <BoardsMenuTitle workspace={workspace} project={project} />
      {extendedSideMenuProjectActionButtonsVisible && <div className={styles.list}>
        {isFetching && taskBoardListingResponse == null && <CircularLoading />}
        {taskBoardListingResponse?.data?.content?.slice(0, VISIBLE_SIZE).map((taskBoardDto) => (
          <BoardItemButton
            key={`side-menu-board-list-board-${taskBoardDto.taskBoardId}`}
            workspace={workspace}
            project={project}
            taskBoardDto={taskBoardDto}
          />
        ))}
        {hasMore && (
          <Button
            variant={ButtonVariants.hoverFilled}
            className={styles.hasMoreButton}
            heightVariant={ButtonHeight.short}
            href={`/${workspace.username}/tasks/${project.username}/task-boards`}
          >
            {shortenStringIfMoreThanMaxLength({
              text: t("sideMenuProjectTaskListsShowMore").replace("${number}", `${notVisibleSize}`),
              maxLength: 34
            })}
          </Button>
        )}
      </div>}
    </div>
  );
};

export default BoardsMenu;
