import React, { useMemo } from "react";
import styles from "./ProjectTaskFiles.module.css";
import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import { LuChevronDown, LuChevronRight } from "react-icons/lu";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import MenuGroupTitle from "@/components/sideMenu/menuGroupTitle/MenuGroupTitle";
import useTranslation from "@/locals/useTranslation";
import { useRetrieveMembershipsQuery } from "@/api/projectMemberApi";
import { useToggle } from "@/hooks/useToggle";
import { useQueryState } from "@/hooks/useQueryState";

interface ProjectTaskFilesProps {
  workspaceId: string;
  onProjectClick: (projectId: string) => void;
}

const ProjectTaskFiles: React.FC<ProjectTaskFilesProps> = ({ workspaceId, onProjectClick }) => {
  const { t } = useTranslation();
  const taskFilesProjectId = useQueryState<string>("taskFilesProjectId");
  const [archivedVisible, toggleArchivedVisible] = useToggle(false);
  const {
    data: membershipsResponse,
    isLoading
  } = useRetrieveMembershipsQuery({ workspaceId });

  const activeProjectMembershipList = useMemo(
    () => membershipsResponse?.data?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ACTIVE"),
    [membershipsResponse]
  );

  const archivedProjectMembershipList = useMemo(
    () => membershipsResponse?.data?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ARCHIVED"),
    [membershipsResponse]
  );

  return (
    <div className={styles.projectListContainer}>
      <MenuGroupTitle label={t("sideMenuTaskFilesTitle")} />

      {!isLoading && (
        <>
          {activeProjectMembershipList?.map((projectMemberDto) => (
            <Button
              key={projectMemberDto.projectId}
              className={styles.button}
              onClick={() => onProjectClick(projectMemberDto.projectId)}
              variant={projectMemberDto.projectId==taskFilesProjectId ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
            >
              <ProjectIcon project={projectMemberDto.project} className={"icon"} />
              <span className={"single-line"}>
                {projectMemberDto.project.name}
              </span>
            </Button>
          ))}

          {archivedProjectMembershipList && archivedProjectMembershipList.length != 0 && (

            <div className={styles.archivedListContainer}>
              <Button heightVariant={ButtonHeight.short} className={styles.menuActionButton}
                      onClick={toggleArchivedVisible}>
                {archivedVisible ? <LuChevronDown /> : <LuChevronRight />}
                {t("sideMenuArchivedProjectsTitle").replace(
                  "${n}",
                  archivedProjectMembershipList.length > 99 ? "99+" : archivedProjectMembershipList.length + ""
                )}
              </Button>

              {archivedVisible && (
                <div className={styles.archivedList}>
                  {archivedProjectMembershipList.map((projectMemberDto) => (
                    <Button
                      key={projectMemberDto.projectId}
                      className={styles.button}
                      onClick={() => onProjectClick(projectMemberDto.projectId)}
                      variant={projectMemberDto.projectId==taskFilesProjectId ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                    >
                      <ProjectIcon project={projectMemberDto.project} className={"icon"} />
                      <span className={"single-line"}>
                        {projectMemberDto.project.name}
                      </span>
                    </Button>
                  ))}
                </div>
              )}

            </div>
          )}
        </>
      )}
    </div>
  );
};

export default ProjectTaskFiles;