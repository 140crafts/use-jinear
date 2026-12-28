import AddMemberToProjectForm from "@/components/form/addMemberToProjectForm/AddMemberToProjectForm";
import useWindowSize from "@/hooks/useWindowSize";
import {
  closeAddMemberToProjectModal,
  selectAddMemberToProjectModalProject,
  selectAddMemberToProjectModalVisible,
  selectAddMemberToProjectModalWorkspace,
} from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import Modal from "../modal/Modal";

interface AddMemberToProjectModalProps {}

const AddMemberToProjectModal: React.FC<AddMemberToProjectModalProps> = ({}) => {
  const { t } = useTranslation();
  const { isMobile } = useWindowSize();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectAddMemberToProjectModalVisible);
  const workspace = useTypedSelector(selectAddMemberToProjectModalWorkspace);
  const project = useTypedSelector(selectAddMemberToProjectModalProject);

  const close = () => {
    dispatch(closeAddMemberToProjectModal());
  };

  return (
    <Modal
      visible={visible}
      width={isMobile ? "fullscreen" : "medium-fixed"}
      title={t("addMemberToProjectModalTitle")}
      hasTitleCloseButton={true}
      requestClose={close}
    >
      {workspace && project && (
        <AddMemberToProjectForm
          workspaceId={workspace.workspaceId}
          workspaceName={workspace.username}
          projectId={project.projectId}
          onAddSuccess={close}
          requestClose={close}
        />
      )}
    </Modal>
  );
};

export default AddMemberToProjectModal;
