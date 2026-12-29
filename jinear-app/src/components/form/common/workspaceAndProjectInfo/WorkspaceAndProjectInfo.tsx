import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import type { ProjectDto, WorkspaceDto } from "@/model/be/jinear-core";
import { popProjectPickerModal } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import { shortenStringIfMoreThanMaxLength } from "@/util/textUtil";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import cn from "classnames";
import React from "react";
import { IoHomeOutline } from "react-icons/io5";
import { LuChevronRight } from "react-icons/lu";
import styles from "./WorkspaceAndProjectInfo.module.css";

const PROJECT_ICON_SIZE = 12;

interface WorkspaceAndProjectInfoProps {
  workspace: WorkspaceDto;
  project?: ProjectDto;
  workspaceTitle?: string;
  onProjectChange?: (project: ProjectDto) => void;
  readOnly?: boolean;
  buttonContainerClassName?: string;
  heightVariant?: string;
  omitProjectButton?: boolean;
  additionalLabel?: string;
}

const WorkspaceAndProjectInfo: React.FC<WorkspaceAndProjectInfoProps> = ({
                                                                     workspace,
                                                                     project,
                                                                     workspaceTitle,
                                                                     onProjectChange,
                                                                     readOnly = false,
                                                                     buttonContainerClassName,
                                                                     heightVariant = ButtonHeight.default,
                                                                     omitProjectButton = false,
                                                                     additionalLabel
                                                                   }) => {
  const dispatch = useAppDispatch();

  const onProjectPick = (project: ProjectDto) => {
    onProjectChange?.(project);
  };

  const popChangeProjectModal = () => {
    dispatch(
      popProjectPickerModal({
        visible: true,
        workspaceId: workspace.workspaceId,
        filterActiveProjects: true,
        onPick: onProjectPick
      })
    );
  };

  return (
    <div className={styles.container}>
      {workspaceTitle && (
        <>
          {workspaceTitle}
          <div className="spacer-h-1" />
        </>
      )}
      <div className={cn(styles.buttonContainer, buttonContainerClassName)}>
        <Button
          //fixed
          disabled={true}
          className={styles.button}
          variant={ButtonVariants.filled}
          heightVariant={heightVariant}
          data-tooltip={workspace.title}
        >
          <IoHomeOutline className={styles.icon} />
          <b className="single-line">{shortenStringIfMoreThanMaxLength({
            text: workspace.title || "",
            maxLength: 12
          })}</b>
        </Button>
        {!omitProjectButton && project && <>
          <LuChevronRight className={styles.icon} />
          <Button
            disabled={readOnly}
            className={styles.button}
            variant={ButtonVariants.filled}
            heightVariant={heightVariant}
            onClick={popChangeProjectModal}
          >
            <ProjectIcon project={project} size={PROJECT_ICON_SIZE} />
            <b className="single-line">{shortenStringIfMoreThanMaxLength({ text: project?.name || "", maxLength: 24 })}</b>
          </Button>
        </>}
        {additionalLabel && (
          <>
            <LuChevronRight className={styles.icon} />
            <b className="single-line">{additionalLabel}</b>
          </>
        )}
      </div>
    </div>
  );
};

export default WorkspaceAndProjectInfo;
