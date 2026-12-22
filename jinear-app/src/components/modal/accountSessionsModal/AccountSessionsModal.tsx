import BrowserSessionList from "@/components/profile-screen/browserSessionList/BrowserSessionList";
import ConnectedAssistantList from "@/components/profile-screen/connectedAssistantList/ConnectedAssistantList";
import useWindowSize from "@/hooks/useWindowSize";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveMcpServerInfoQuery} from "@/store/api/mcpApi";
import {closeAccountSessionsModal, selectAccountSessionsModalVisible} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./AccountSessionsModal.module.css";

const AccountSessionsModal: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectAccountSessionsModalVisible);
    const {isMobile} = useWindowSize();
    const {currentData: mcpServerInfoResponse} = useRetrieveMcpServerInfoQuery(undefined, {skip: !visible});

    const close = () => {
        dispatch(closeAccountSessionsModal());
    };

    return (
        <Modal
            visible={visible}
            width={isMobile ? "fullscreen" : "medium-fixed"}
            title={t("accountSessionsTitle")}
            hasTitleCloseButton={true}
            requestClose={close}
        >
            <div className={styles.content}>
                <BrowserSessionList/>
                {mcpServerInfoResponse?.data?.enabled && <ConnectedAssistantList/>}
            </div>
        </Modal>
    );
};

export default AccountSessionsModal;
