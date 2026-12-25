import Button, { ButtonVariants } from "@/components/button";
import SegmentedControl from "@/components/segmentedControl/SegmentedControl";
import WorkspaceUpgradeButton from "@/components/workspaceUpgradeButton/WorkspaceUpgradeButton";
import type { ProjectInitializeRequest, ProjectTaskVisibilityType, WorkspaceDto } from "@/model/be/jinear-core";
import { useInitializeProjectMutation } from "@/store/api/projectApi";
import { changeLoadingModalVisibility } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import { HOST } from "@/util/constants";
import Logger from "@/util/logger";
import { normalizeUsernameReplaceSpaces } from "@/util/normalizeHelper";
import { hasWorkspaceProjectVisibilityTypeSelectAccess } from "@/util/permissionHelper";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, { useEffect, useState } from "react";
import { type SubmitHandler, useForm } from "react-hook-form";
import styles from "./NewProjectForm.module.css";

interface NewProjectFormProps {
  workspace: WorkspaceDto;
  close: () => void;
}

const logger = Logger("NewWorkspaceForm");
const MAX_TAG_LENGTH = 10;

const NewProjectForm: React.FC<NewProjectFormProps> = ({ workspace, close }) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const [initializeProject, { data: initializeResponse, isLoading }] = useInitializeProjectMutation();
  const { register, handleSubmit, setFocus, setValue, watch } = useForm<ProjectInitializeRequest>();
  const [candidateUsername, setCandidateUsername] = useState<string>("example-project");
  const currName = watch("name");
  const currTag = watch("tag");
  const [taskVisibilityType, setTaskVisibilityType] = useState<ProjectTaskVisibilityType>("VISIBLE_TO_ALL_PROJECT_MEMBERS");
  const hasAccess = hasWorkspaceProjectVisibilityTypeSelectAccess(workspace);

  useEffect(() => {
    const normalizedUsername = normalizeUsernameReplaceSpaces(currName);
    const normalizedTag = normalizedUsername?.substring(0, MAX_TAG_LENGTH)?.toLocaleUpperCase();
    setCandidateUsername(normalizedUsername);
    setValue("tag", normalizedTag);
    setValue("username", normalizedUsername);
  }, [currName]);

  useEffect(() => {
    const normalizedTag = normalizeUsernameReplaceSpaces(currTag)?.substring(0, MAX_TAG_LENGTH)?.toLocaleUpperCase();
    setValue("tag", normalizedTag);
  }, [currTag]);

  useEffect(() => {
    initializeResponse && dispatch(changeLoadingModalVisibility({ visible: false }));
    initializeResponse && close?.();
  }, [initializeResponse]);

  const changeTaskVisibilityType = (value: string, index: number) => {
    if (value && (value == "VISIBLE_TO_ALL_PROJECT_MEMBERS" || value == "OWNER_ASSIGNEE_AND_ADMINS")) {
      setTaskVisibilityType?.(value);
    }
  };

  const submit: SubmitHandler<ProjectInitializeRequest> = (data) => {
    const req = { ...data };
    req.taskVisibility = taskVisibilityType;
    logger.log({ req });
    initializeProject(req);
  };

  return (
    <form autoComplete="off" id={"new-project-form"} className={styles.form} onSubmit={handleSubmit(submit)} action="#">
      {workspace && <input type="hidden" value={workspace.workspaceId} {...register("workspaceId")} />}
      <input id={"new-project-username"} type={"hidden"} {...register("username")} />

      <label className={cn(styles.label, "flex-1")} htmlFor={"new-project-name"}>
        {`${t("newProjectFormName")} *`}
        <input id={"new-project-name"} type={"text"} {...register("name", { required: t("formRequiredField") })} />
        <div className={styles.link}>{`${HOST}/${workspace?.username}/${candidateUsername?.toLocaleLowerCase()}`}</div>
      </label>

      <label className={cn(styles.label, "flex-1")} htmlFor={"new-project-tag"}>
        {`${t("newProjectFormTag")} * ${currTag?.length}/${MAX_TAG_LENGTH}`}
        <input
          id={"new-project-tag"}
          type={"text"}
          minLength={1}
          maxLength={10}
          {...register("tag", { required: t("formRequiredField") })}
        />
      </label>

      <label className={cn(styles.label, "flex-1")} htmlFor={"new-project-task-visibility-type-segment-control"}>
        {t("newProjectTaskVisibility")}
        <div className={styles.visibilityTypeContainer}>
          <SegmentedControl
            id="new-project-task-visibility-type-segment-control"
            name="new-project-task-visibility-type-segment-control"
            defaultIndex={["VISIBLE_TO_ALL_PROJECT_MEMBERS", "OWNER_ASSIGNEE_AND_ADMINS"].indexOf(taskVisibilityType)}
            segments={[
              { label: t("projectTaskVisibility_VISIBLE_TO_ALL_PROJECT_MEMBERS"), value: "VISIBLE_TO_ALL_PROJECT_MEMBERS" },
              { label: t("projectTaskVisibility_OWNER_ASSIGNEE_AND_ADMINS"), value: "OWNER_ASSIGNEE_AND_ADMINS" },
            ]}
            segmentLabelClassName={styles.viewTypeSegmentLabel}
            callback={changeTaskVisibilityType}
          />
          <label>{t(`projectTaskVisibilityDetail_${taskVisibilityType}`)}</label>
          {!hasAccess && workspace && taskVisibilityType != "VISIBLE_TO_ALL_PROJECT_MEMBERS" && (
            <div className={styles.upgradeYourPlanContainer}>
              {t("genericYouNeedToUpgradePlanText")}
              <WorkspaceUpgradeButton workspace={workspace} variant={"FULL"} className={styles.upgradeButton} />
            </div>
          )}
        </div>
      </label>

      <div className={styles.footerContainer}>
        <Button disabled={isLoading} onClick={close} className={styles.footerButton}>
          {t("newWorkspaceFormCancel")}
        </Button>
        <Button
          type="submit"
          disabled={isLoading || (taskVisibilityType != "VISIBLE_TO_ALL_PROJECT_MEMBERS" && !hasAccess)}
          loading={isLoading}
          className={styles.footerButton}
          variant={ButtonVariants.contrast}
        >
          {t("newWorkspaceFormCreate")}
        </Button>
      </div>
    </form>
  );
};

export default NewProjectForm;
