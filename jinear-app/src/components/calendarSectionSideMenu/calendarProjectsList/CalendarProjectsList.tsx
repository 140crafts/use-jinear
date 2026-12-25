import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import MenuGroupTitle from "@/components/sideMenu/menuGroupTitle/MenuGroupTitle";
import { useToggle } from "@/hooks/useToggle";
import type { WorkspaceDto } from "@/model/be/jinear-core";
import { useRetrieveMembershipsQuery } from "@/store/api/projectMemberApi";
import { popCalendarShareEventsModal } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React, { useMemo } from "react";
import { IoShareOutline } from "react-icons/io5";
import { LuChevronDown, LuChevronRight } from "react-icons/lu";
import CalendarSourceButton from "../calendarSourceButton/CalendarSourceButton";
import styles from "./CalendarProjectsList.module.css";

interface CalendarProjectsListProps {
  workspace: WorkspaceDto;
}

const CalendarProjectsList: React.FC<CalendarProjectsListProps> = ({ workspace }) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const [archivedVisible, toggleArchivedVisible] = useToggle(false);

  const {
    data: membershipsResponse,
    isSuccess,
    isLoading,
  } = useRetrieveMembershipsQuery({ workspaceId: workspace.workspaceId });

  const activeProjectMembershipList = useMemo(
    () => membershipsResponse?.data?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ACTIVE"),
    [membershipsResponse]
  );

  const archivedProjectMembershipList = useMemo(
    () => membershipsResponse?.data?.filter((projectMemberDto) => projectMemberDto?.project?.projectState == "ARCHIVED"),
    [membershipsResponse]
  );

  const popShareWorkspaceEventsModal = () => {
    dispatch(popCalendarShareEventsModal({ workspaceId: workspace.workspaceId, visible: true }));
  };

  return (
    <div className={styles.container}>
      <div className="spacer-h-1" />
      <div className={styles.titleContainer}>
        <MenuGroupTitle label={t("sideMenuProjectCalendarsTitle")} hasAddButton={false} />
        <Button onClick={popShareWorkspaceEventsModal} variant={ButtonVariants.hoverFilled2} heightVariant={ButtonHeight.short}>
          <IoShareOutline />
        </Button>
      </div>

      {isLoading && <CircularLoading />}
      <div className="spacer-h-1" />
      <div className={styles.calendarProjectListContainer}>
        {!isLoading && (
          <>
            {activeProjectMembershipList?.map((projectMemberDto) => (
              <CalendarSourceButton
                key={`project-cal-button-${projectMemberDto.projectId}`}
                label={projectMemberDto.project.name}
                icon={<ProjectIcon project={projectMemberDto.project} />}
                projectId={projectMemberDto.projectId}
                type={"PROJECT"}
              />
            ))}
            {archivedProjectMembershipList && archivedProjectMembershipList.length != 0 && (
              <div className={styles.archivedListContainer}>
                <Button heightVariant={ButtonHeight.short} className={styles.menuActionButton} onClick={toggleArchivedVisible}>
                  {archivedVisible ? <LuChevronDown /> : <LuChevronRight />}
                  {t("sideMenuArchivedProjectsTitle").replace(
                    "${n}",
                    archivedProjectMembershipList.length > 99 ? "99+" : archivedProjectMembershipList.length + ""
                  )}
                </Button>
                {archivedVisible && (
                  <div className={styles.archivedList}>
                    {archivedProjectMembershipList.map((projectMemberDto) => (
                      <CalendarSourceButton
                        key={`project-cal-button-${projectMemberDto.projectId}`}
                        label={projectMemberDto.project.name}
                        icon={<ProjectIcon project={projectMemberDto.project} />}
                        projectId={projectMemberDto.projectId}
                        type={"PROJECT"}
                      />
                    ))}
                  </div>
                )}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

export default CalendarProjectsList;
