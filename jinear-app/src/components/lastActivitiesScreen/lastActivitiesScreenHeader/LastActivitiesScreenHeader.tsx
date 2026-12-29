import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import ProjectPickerButton from "@/components/projectPickerMenu/ProjectPickerButton";
import type { ProjectDto, WorkspaceDto } from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { IoClose } from "react-icons/io5";
import styles from "./LastActivitiesScreenHeader.module.css";

interface LastActivitiesScreenHeaderProps {
  workspace: WorkspaceDto;
  filterBy?: ProjectDto;
  setFilterBy?: React.Dispatch<React.SetStateAction<ProjectDto | undefined>>;
}

const LastActivitiesScreenHeader: React.FC<LastActivitiesScreenHeaderProps> = ({ workspace, filterBy, setFilterBy }) => {
  const { t } = useTranslation();

  const clearFilter = () => {
    setFilterBy?.(undefined);
  };

  return (
    <div className={styles.container}>
      <h2>{filterBy ? t("lastActivitiesScreenFilteredTitle") : t("lastActivitiesScreenAllProjectsTitle")}</h2>
      <div className={styles.actionBar}>
        <div
          className={styles.subtext}
          dangerouslySetInnerHTML={{
            __html: filterBy
              ? t("lastActivitiesScreenFilteredText").replace("${projectName}", filterBy.name)
              : t("lastActivitiesScreenAllProjectsText"),
          }}
        />
        {filterBy ? (
          <Button
            onClick={clearFilter}
            variant={ButtonVariants.filled}
            heightVariant={ButtonHeight.short}
            className={styles.filterButtonWithActiveFilter}
          >
            <IoClose />
            <div className="spacer-w-1" />
            {t("lastActivitiesScreenClearFilterButton")}
          </Button>
        ) : (
          <ProjectPickerButton
            workspaceId={workspace.workspaceId}
            align="right"
            heightVariant={ButtonHeight.short}
            onPick={(pickedProject) => setFilterBy?.(pickedProject)}
          >
            {t("lastActivitiesScreenFilterButton")}
          </ProjectPickerButton>
        )}
      </div>
    </div>
  );
};

export default LastActivitiesScreenHeader;
