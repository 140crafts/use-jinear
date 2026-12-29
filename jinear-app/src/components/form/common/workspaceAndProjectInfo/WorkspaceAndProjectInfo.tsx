import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import type { ProjectDto, WorkspaceDto } from "@/model/be/jinear-core";
import { shortenStringIfMoreThanMaxLength } from "@/util/textUtil";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import ProjectPickerButton from "@/components/projectPickerMenu/ProjectPickerButton";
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
          <ProjectPickerButton
            workspaceId={workspace.workspaceId}
            currentProjectId={project.projectId}
            disabled={readOnly}
            className={styles.button}
            heightVariant={heightVariant}
            onPick={(pickedProject) => onProjectChange?.(pickedProject)}
          >
            <ProjectIcon project={project} size={PROJECT_ICON_SIZE} />
            <b className="single-line">{shortenStringIfMoreThanMaxLength({ text: project?.name || "", maxLength: 24 })}</b>
          </ProjectPickerButton>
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
