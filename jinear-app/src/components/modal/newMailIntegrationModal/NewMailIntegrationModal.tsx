import {
  closeNewMailIntegrationModal,
  selectNewMailIntegrationModalVisible,
  selectNewMailIntegrationModalWorkspaceId,
} from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";

import Button, { ButtonVariants } from "@/components/button";
import useWindowSize from "@/hooks/useWindowSize";
import { useLazyRetrieveAttachMailRedirectInfoQuery } from "@/store/api/googleOAuthApi";
import { useGoogleOAuthRedirect } from "@/hooks/useGoogleOAuthRedirect";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import { IoLogoGoogle } from "react-icons/io5";
import Modal from "../modal/Modal";
import styles from "./NewMailIntegrationModal.module.css";

interface NewMailIntegrationModalProps {}

const NewMailIntegrationModal: React.FC<NewMailIntegrationModalProps> = ({}) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectNewMailIntegrationModalVisible);
  const workspaceId = useTypedSelector(selectNewMailIntegrationModalWorkspaceId);
  const { isMobile } = useWindowSize();
  const [retrieveAttachMailRedirectInfo] = useLazyRetrieveAttachMailRedirectInfoQuery();
  const { redirectToGoogle, isRedirecting } = useGoogleOAuthRedirect(
    () => retrieveAttachMailRedirectInfo({ workspaceId: workspaceId || "" }).unwrap()
  );
  const close = () => {
    dispatch(closeNewMailIntegrationModal());
  };

  return (
    <Modal
      visible={visible}
      width={isMobile ? "fullscreen" : "medium-fixed"}
      title={t("newMailIntegrationModalTitle")}
      hasTitleCloseButton={true}
      requestClose={close}
    >
      <span className={styles.infoText}>{t("newMailIntegrationModalLabel")}</span>
      <div className="spacer-h-2" />
      <span className={styles.subInfoText}>{t("newMailIntegrationModalLabelSubtext")}</span>
      <div className="spacer-h-4" />
      <Button
        loading={isRedirecting}
        disabled={isRedirecting}
        className={styles.addButton}
        variant={ButtonVariants.contrast}
        onClick={redirectToGoogle}
      >
        <IoLogoGoogle />
        {t("newMailIntegrationModalAddGmailLabel")}
      </Button>
      <div className="spacer-h-1" />
    </Modal>
  );
};

export default NewMailIntegrationModal;
