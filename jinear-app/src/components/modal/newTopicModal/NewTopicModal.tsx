import TopicForm from "@/components/form/topicForm/TopicForm";
import {
    closeNewTopicModal,
    selectNewTopicModalInitialName,
    selectNewTopicModalOnTopicInitialized,
    selectNewTopicModalProject,
    selectNewTopicModalVisible,
    selectNewTopicModalWorkspace,
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./NewTopicModal.module.css";

interface NewTopicModalProps {
}

const NewTopicModal: React.FC<NewTopicModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectNewTopicModalVisible);
    const workspace = useTypedSelector(selectNewTopicModalWorkspace);
    const project = useTypedSelector(selectNewTopicModalProject);
    const initialName = useTypedSelector(selectNewTopicModalInitialName);
    const onTopicInitialized = useTypedSelector(selectNewTopicModalOnTopicInitialized);

    const close = () => {
        dispatch(closeNewTopicModal());
    };

    return (
        <Modal
            visible={visible}
            title={t("newTopicModalTitle")}
            bodyClass={styles.container}
            hasTitleCloseButton={true}
            requestClose={close}
        >
            {workspace && project && (
                <TopicForm
                    workspace={workspace}
                    project={project}
                    taskName={initialName}
                    onTopicInitialized={onTopicInitialized}
                    onSuccess={close}
                />
            )}
        </Modal>
    );
};

export default NewTopicModal;
