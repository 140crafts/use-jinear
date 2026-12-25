import Button, { ButtonVariants } from "@/components/button";
import Line from "@/components/line/Line";
import { useWorkspaceOwnerOrAdminOrProjectAdmin } from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import type { ProjectMemberDto } from "@/model/be/jinear-core";
import { useKickMemberFromProjectMutation } from "@/store/api/projectMemberApi";
import { selectCurrentAccountId } from "@/store/slice/accountSlice";
import { closeDialogModal, popDialogModal } from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";
import Logger from "@/util/logger";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { GiHighKick } from "react-icons/gi";
import styles from "./ProjectMemberRow.module.scss";

interface ProjectMemberRowProps {
  projectMember: ProjectMemberDto;
}

const logger = Logger("ProjectMemberRow");

const ProjectMemberRow: React.FC<ProjectMemberRowProps> = ({ projectMember }) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();

  const canKickMember = useWorkspaceOwnerOrAdminOrProjectAdmin({ workspaceId: projectMember.workspaceId, projectId: projectMember.projectId });
  const currentAccountId = useTypedSelector(selectCurrentAccountId);
  const viewingHimself = projectMember.accountId == currentAccountId;

  const [kickMemberFromProject, {}] = useKickMemberFromProjectMutation();

  const kickProjectMember = () => {
    logger.log({ kickProjectMember: projectMember });
    kickMemberFromProject({ projectMemberId: projectMember.projectMemberId });
    dispatch(closeDialogModal());
  };

  const popAreYouSureModalForDeleteMember = () => {
    dispatch(
      popDialogModal({
        visible: true,
        title: t("deleteProjectMemberAreYouSureTitle"),
        content: t("deleteProjectMemberAreYouSureText"),
        confirmButtonLabel: t("deleteProjectMemberAreYouSureConfirmLabel"),
        onConfirm: kickProjectMember,
      })
    );
  };

  return (
    <>
      <div className={styles.container}>
        <div className={styles.titleContainer}>
          <div className={styles.role}>{t(`projectMemberRole_${projectMember.role}`)}</div>
          <div className={styles.title}>{projectMember.account.email}</div>
        </div>

        {canKickMember && !viewingHimself && (
          <div className={styles.rightInfoContainer}>
            <Button
              variant={ButtonVariants.filled}
              className={styles.button}
              onClick={popAreYouSureModalForDeleteMember}
              data-tooltip-right={t("activeWorkspaceMemberKick")}
            >
              <div className={styles.iconContainer}>
                <GiHighKick size={14} />
              </div>
            </Button>
          </div>
        )}
      </div>
      <Line className={styles.line} />
    </>
  );
};

export default ProjectMemberRow;
