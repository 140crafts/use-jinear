import {
  closeChangeTaskWorkflowStatusModal,
  selectChangeTaskWorkflowStatusModalTask,
  selectChangeTaskWorkflowStatusModalVisible,
} from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import Modal from "../../modal/Modal";
import styles from "./WorkflowChangeStatusModal.module.css";
import ProjectWorkflowStatusList from "./projectWorkflowStatusList/ProjectWorkflowStatusList";

interface WorkflowChangeStatusModalProps {}

const WorkflowChangeStatusModal: React.FC<WorkflowChangeStatusModalProps> = ({}) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectChangeTaskWorkflowStatusModalVisible);
  const task = useTypedSelector(selectChangeTaskWorkflowStatusModalTask);
  const projectId = task?.projectId;

  const close = () => {
    dispatch(closeChangeTaskWorkflowStatusModal());
  };

  return (
    <Modal
      visible={visible}
      title={t("changeTaskWorkflowStatusModalTitle")}
      bodyClass={styles.container}
      hasTitleCloseButton={true}
      requestClose={close}
      width={"small"}
    >
      {projectId && task && <ProjectWorkflowStatusList projectId={projectId} />}
    </Modal>
  );
};

export default WorkflowChangeStatusModal;
