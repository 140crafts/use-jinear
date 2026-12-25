import Button, { ButtonHeight, ButtonVariants } from "@/components/button";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import type { ProjectDto, ProjectStateType } from "@/model/be/jinear-core";
import { useUpdateProjectStateMutation } from "@/store/api/projectApi";
import { closeDialogModal, popDialogModal } from "@/store/slice/modalSlice";
import { useAppDispatch } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./ProjectStateSettings.module.scss";

interface ProjectStateSettingsProps {
  project: ProjectDto;
}

const PROJECT_STATES: ProjectStateType[] = ["ARCHIVED", "ACTIVE"];

const ProjectStateSettings: React.FC<ProjectStateSettingsProps> = ({ project }) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const currentState = project.projectState;

  const [updateProjectState, {}] = useUpdateProjectStateMutation();

  const toggleState = () => {
    const nextState = PROJECT_STATES[(PROJECT_STATES.indexOf(currentState) + 1) % PROJECT_STATES.length];
    updateProjectState({ projectId: project.projectId, projectState: nextState });
    dispatch(closeDialogModal());
  };

  const popAreYouSureModal = () => {
    dispatch(
      popDialogModal({
        visible: true,
        title: t(`projectSettingsScreenProjectStateSectionTitle_${currentState}`),
        content: t(`projectSettingsScreenProjectStateSectionDescription_${currentState}`),
        confirmButtonLabel: t(`projectSettingsScreenProjectStateSectionActionButton_${currentState}`),
        onConfirm: toggleState,
      })
    );
  };

  return (
    <div className={styles.container}>
      <SectionTitle
        title={t(`projectSettingsScreenProjectStateSectionTitle_${currentState}`)}
        description={t(`projectSettingsScreenProjectStateSectionDescription_${currentState}`)}
      />
      <div className={styles.actionButtonContainer}>
        <Button variant={ButtonVariants.filled} heightVariant={ButtonHeight.short} onClick={popAreYouSureModal}>
          {t(`projectSettingsScreenProjectStateSectionActionButton_${currentState}`)}
        </Button>
      </div>
    </div>
  );
};

export default ProjectStateSettings;
