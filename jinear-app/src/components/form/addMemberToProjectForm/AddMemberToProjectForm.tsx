import Button, { ButtonVariants } from "@/components/button";
import type { AddProjectMemberRequest, ProjectMemberRoleType } from "@/model/be/jinear-core";
import { useAddProjectMemberMutation, useRetrieveProjectMembersQuery } from "@/store/api/projectMemberApi";
import { useRetrieveWorkspaceMembersQuery } from "@/store/api/workspaceMemberApi";
import Logger from "@/util/logger";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, { useEffect, useMemo } from "react";
import { type SubmitHandler, useForm } from "react-hook-form";
import styles from "./AddMemberToProjectForm.module.css";

interface AddMemberToProjectFormProps {
  workspaceId: string;
  workspaceName: string;
  projectId: string;
  onAddSuccess: () => void;
  requestClose: () => void;
}

const logger = Logger("AddMemberToProjectForm");

const AVAILABLE_PROJECT_ROLES: ProjectMemberRoleType[] = ["ADMIN", "MEMBER"]; //, "GUEST"

const AddMemberToProjectForm: React.FC<AddMemberToProjectFormProps> = ({
  workspaceId,
  workspaceName,
  projectId,
  onAddSuccess,
  requestClose,
}) => {
  const { t } = useTranslation();
  const { register, handleSubmit, setFocus, setValue, watch } = useForm<AddProjectMemberRequest>();
  const currentSelectedRole: ProjectMemberRoleType = watch("role");
  const { data: projectMembersResponse } = useRetrieveProjectMembersQuery({ projectId });
  const { data: workplaceMembersResponse } = useRetrieveWorkspaceMembersQuery({ workspaceId });
  const [addProjectMember, { isLoading: isAddLoading, isSuccess: isAddSuccess }] = useAddProjectMemberMutation();

  const availableMembers = useMemo(() => {
    const projectMembers = projectMembersResponse?.data.content;
    const workspaceMembers = workplaceMembersResponse?.data.content;
    return (
      workspaceMembers?.filter(
        (workspaceMember) => projectMembers?.findIndex((projectMember) => projectMember.accountId == workspaceMember.accountId) == -1
      ) || []
    );
  }, [projectMembersResponse, workplaceMembersResponse]);

  useEffect(() => {
    setValue("role", "MEMBER");
  }, []);

  useEffect(() => {
    if (onAddSuccess && isAddSuccess) {
      onAddSuccess();
    }
  }, [onAddSuccess, isAddSuccess]);

  const submit: SubmitHandler<AddProjectMemberRequest> = (data) => {
    logger.log({ data });
    addProjectMember(data);
  };

  return (
    <div className={styles.container}>
      <form autoComplete="off" id={"project-add-member-form"} className={styles.form} onSubmit={handleSubmit(submit)} action="#">
        <input type="hidden" value={projectId} {...register("projectId")} />

        <label className={styles.label} htmlFor={"new-member-account-id"}>
          {t("addMemberToProjectFormAccountSelectLabel")}
          {availableMembers?.length == 0 ? (
            <div>{t("addMemberToProjectFormAccountSelectNoWorkspaceMembers")}</div>
          ) : (
            <select id="new-member-account-id" {...register("accountId")}>
              {availableMembers.map((member) => (
                <option key={`available-member-${member.accountId}`} value={member.accountId}>
                  {member.account.username}
                </option>
              ))}
            </select>
          )}
        </label>

        <span className={styles.workspaceMembersInfoContainer}>
          {t("addMemberToProjectFormAccountSelectInfo")}
          <Button href={`/${workspaceName}/members`} onClick={requestClose} className={styles.workspaceMembersButton}>
            {t("addMemberToProjectFormAccountSelectInfoWorkspaceMembers")}
          </Button>
        </span>

        <div>
          <label className={styles.label} htmlFor={"new-member-project-role"}>
            {t("addMemberToProjectFormAccountProjectRole")}
            <select id="new-member-project-role" {...register("role")}>
              {AVAILABLE_PROJECT_ROLES.map((role) => (
                <option key={`new-project-member-role-${role}`} value={role}>
                  {t(`addMemberToProjectFormRole_${role}`)}
                </option>
              ))}
            </select>
          </label>
          <div className="spacer-h-1" />
          <div className={cn(styles.inputSubtext, styles.inputRoleText)}>
            {t(`addMemberToProjectFormRoleText_${currentSelectedRole}`)}
          </div>
        </div>

        <div className="spacer-h-1" />

        <Button
          disabled={isAddLoading}
          loading={isAddLoading}
          type="submit"
          className={styles.submitButton}
          variant={ButtonVariants.contrast}
        >
          <div>{t("addMemberToProjectFormSubmit")}</div>
        </Button>
      </form>
    </div>
  );
};

export default AddMemberToProjectForm;
