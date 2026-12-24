import AccountDeleteButton from "@/components/profile-screen/accountDeleteButton/AccountDeleteButton";
import AppearanceSettingsButton from "@/components/profile-screen/appearanceSettingsButton/AppearanceSettingsButton";
import BrowserSessionList from "@/components/profile-screen/browserSessionList/BrowserSessionList";
import CommunicationPreferences from "@/components/profile-screen/communicationPreferences/CommunicationPreferences";
import ConnectedAssistantList from "@/components/profile-screen/connectedAssistantList/ConnectedAssistantList";
import McpConnectionsSection from "@/components/profile-screen/mcpConnectionsSection/McpConnectionsSection";
import PersonalInfoTab from "@/components/profile-screen/personalInfoTab/PersonalInfoTab";
import TourButton from "@/components/profile-screen/tourButton/TourButton";
import TabbedPanel from "@/components/tabbedPanel/TabbedPanel";
import TabView from "@/components/tabbedPanel/tabView/TabView";
import useWindowSize from "@/hooks/useWindowSize";
import { useRetrieveMcpServerInfoQuery } from "@/store/api/mcpApi";
import { closeAccountProfileModal, selectAccountProfileModalVisible } from "@/store/slice/modalSlice";
import { useAppDispatch, useTypedSelector } from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./AccountProfileModal.module.css";

interface AccountProfileModalProps {}

const AccountProfileModal: React.FC<AccountProfileModalProps> = ({}) => {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const visible = useTypedSelector(selectAccountProfileModalVisible);
  const { isMobile } = useWindowSize();
  const { currentData: mcpServerInfoResponse } = useRetrieveMcpServerInfoQuery(undefined, { skip: !visible });
  const canConnectAssistants = mcpServerInfoResponse?.data?.enabled && !!mcpServerInfoResponse.data.serverUrl;

  const close = () => {
    dispatch(closeAccountProfileModal());
  };

  return (
    <Modal
      visible={visible}
      width={isMobile ? "fullscreen" : "xxlarge"}
      title={t("accountProfileModalTitle")}
      hasTitleCloseButton={true}
      requestClose={close}
    >
      <TabbedPanel keepsActiveTabInUrl={false}>
        <TabView name="account" label={t("accountProfileModalAccountTab")} containerClassName={styles.tab}>
          <PersonalInfoTab />
          <TourButton />
          <AccountDeleteButton />
        </TabView>
        <TabView name="preferences" label={t("accountProfileModalPreferencesTab")} containerClassName={styles.tab}>
          <CommunicationPreferences title={t("communicationPreferencesTitle")} />
          <AppearanceSettingsButton />
        </TabView>
        <TabView name="sessions" label={t("accountSessionsTitle")} containerClassName={styles.tab}>
          <BrowserSessionList />
          {canConnectAssistants && <ConnectedAssistantList />}
        </TabView>
        {canConnectAssistants && (
          <TabView name="assistants" label={t("mcpConnectionsTitle")} containerClassName={styles.tab}>
            <McpConnectionsSection />
          </TabView>
        )}
      </TabbedPanel>
    </Modal>
  );
};

export default AccountProfileModal;
