import Button, { ButtonVariants } from "@/components/button";
import type { ProjectDto, WorkspaceDto } from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { IoDocumentOutline } from "react-icons/io5";
import styles from "./FilesMenu.module.css";

interface FilesMenuProps {
  workspace: WorkspaceDto;
  project: ProjectDto;
}

const FilesMenu: React.FC<FilesMenuProps> = ({ workspace, project }) => {
  const { t } = useTranslation();
  return (
    <div className={styles.container}>
      <Button
        className={styles.labelButton}
        variant={ButtonVariants.hoverFilled2}
        href={`/${workspace.username}/tasks/${project.username}/files`}
      >
        <IoDocumentOutline />
        <div>{t("sideMenuProjectActionButtonLabelFiles")}</div>
      </Button>
    </div>
  );
};

export default FilesMenu;
