import NewProjectForm from "@/components/form/newProjectForm/NewProjectForm";
import useWindowSize from "@/hooks/useWindowSize";
import {closeNewProjectModal, selectNewProjectModalVisible, selectNewProjectModalWorkspace} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./NewProjectModal.module.css";

interface NewProjectModalProps {
}

const NewProjectModal: React.FC<NewProjectModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {isMobile} = useWindowSize();
    const visible = useTypedSelector(selectNewProjectModalVisible);
    const workspace = useTypedSelector(selectNewProjectModalWorkspace);

    const close = () => {
        dispatch(closeNewProjectModal());
    };
    return (
        <Modal
            visible={visible}
            title={t("newProjectModalTitle")}
            bodyClass={styles.container}
            width={isMobile ? "fullscreen" : "large"}
            hasTitleCloseButton={true}
            requestClose={close}
        >
            {workspace && <NewProjectForm close={close} workspace={workspace}/>}
        </Modal>
    );
};

export default NewProjectModal;
