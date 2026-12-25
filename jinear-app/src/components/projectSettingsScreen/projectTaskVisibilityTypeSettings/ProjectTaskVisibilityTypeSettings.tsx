import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import SegmentedControl from "@/components/segmentedControl/SegmentedControl";
import WorkspaceUpgradeButton from "@/components/workspaceUpgradeButton/WorkspaceUpgradeButton";
import type { ProjectDto, ProjectTaskVisibilityType, WorkspaceDto } from "@/model/be/jinear-core";
import { useUpdateProjectTaskVisibilityTypeMutation } from "@/store/api/projectApi";
import { hasWorkspaceProjectVisibilityTypeSelectAccess } from "@/util/permissionHelper";
import useTranslation from "@/locales/useTranslation";
import React, { useEffect, useState } from "react";
import styles from "./ProjectTaskVisibilityTypeSettings.module.scss";

interface ProjectTaskVisibilityTypeSettingsProps {
  project: ProjectDto;
  workspace: WorkspaceDto;
  accountHasEditRole: boolean;
}

const ProjectTaskVisibilityTypeSettings: React.FC<ProjectTaskVisibilityTypeSettingsProps> = ({
                                                                                         project,
                                                                                         workspace,
                                                                                         accountHasEditRole
                                                                                       }) => {
  const { t } = useTranslation();
  const [nextViewType, setNextViewType] = useState<ProjectTaskVisibilityType>(project.taskVisibility);
  const [updateProjectTaskVisibilityType, { isLoading }] = useUpdateProjectTaskVisibilityTypeMutation();
  const hasAccess = hasWorkspaceProjectVisibilityTypeSelectAccess(workspace);

  useEffect(() => {
    setNextViewType(project.taskVisibility);
  }, [project]);

  const changeViewType = (value: string, index: number) => {
    if (value && (value == "VISIBLE_TO_ALL_PROJECT_MEMBERS" || value == "OWNER_ASSIGNEE_AND_ADMINS")) {
      setNextViewType?.(value);
    }
  };

  const saveChanges = () => {
    updateProjectTaskVisibilityType({ projectId: project.projectId, taskVisibilityType: nextViewType });
  };

  return (
    <div className={styles.container}>
      <SectionTitle
        title={t("projectSettingsScreenTaskVisibilitySectionTitle")}
        description={t("projectSettingsScreenTaskVisibilitySectionDescription")}
      />
      {!hasAccess && (
        <div className={styles.upgradeYourPlanContainer}>
          {t("genericYouNeedToUpgradePlanText")}
          <WorkspaceUpgradeButton workspace={workspace} variant={"FULL"} className={styles.upgradeButton} />
        </div>
      )}
      <div className={styles.content}>
        <div className={styles.segmentedControlContainer}>
          <SegmentedControl
            id="existing-project-task-visibility-type-segment-control"
            name="existing-project-task-visibility-type-segment-control"
            defaultIndex={["VISIBLE_TO_ALL_PROJECT_MEMBERS", "OWNER_ASSIGNEE_AND_ADMINS"].indexOf(project.taskVisibility)}
            segments={[
              {
                label: t("projectTaskVisibility_VISIBLE_TO_ALL_PROJECT_MEMBERS"),
                value: "VISIBLE_TO_ALL_PROJECT_MEMBERS",
                inputProps: { disabled: !accountHasEditRole }
              },
              {
                label: t("projectTaskVisibility_OWNER_ASSIGNEE_AND_ADMINS"),
                value: "OWNER_ASSIGNEE_AND_ADMINS",
                inputProps: { disabled: !accountHasEditRole }
              }
            ]}
            segmentLabelClassName={styles.viewTypeSegmentLabel}
            callback={changeViewType}
          />
        </div>

        <div className={styles.detail}>
          <label>{t(`projectTaskVisibilityDetail_${nextViewType}`)}</label>
          <div className="spacer-h-2" />
          {nextViewType != project.taskVisibility && (
            <Button
              loading={isLoading}
              disabled={isLoading || !hasAccess || !accountHasEditRole}
              heightVariant={ButtonHeight.short}
              variant={ButtonVariants.contrast}
              onClick={saveChanges}
            >
              {t("projectSettingsScreenTaskVisibilitySectionSave")}
            </Button>
          )}
        </div>
      </div>
    </div>
  );
};

export default ProjectTaskVisibilityTypeSettings;
