import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import SectionTitle from "@/components/sectionTitle/SectionTitle";
import type {TeamDto} from "@/model/be/jinear-core";
import {useUpdateTeamNameMutation} from "@/store/api/teamApi";
import {closeBasicTextInputModal, popBasicTextInputModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./TeamNameSettings.module.scss";

interface TeamNameSettingsProps {
    team: TeamDto;
    accountHasEditRole: boolean;
}

const TeamNameSettings: React.FC<TeamNameSettingsProps> = ({team, accountHasEditRole}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [updateTeamName, {isLoading}] = useUpdateTeamNameMutation();

    const onRenameSubmit = (name: string) => {
        dispatch(closeBasicTextInputModal());
        updateTeamName({teamId: team.teamId, body: {name}});
    };

    const popRenameModal = () => {
        dispatch(
            popBasicTextInputModal({
                visible: true,
                title: t("teamSettingsScreenTeamNameModalTitle"),
                infoText: t("teamSettingsScreenTeamNameModalInfoText"),
                initialText: team.name,
                onSubmit: onRenameSubmit
            })
        );
    };

    return (
        <div className={styles.container}>
            <SectionTitle
                title={t("teamSettingsScreenTeamNameSectionTitle")}
                description={t("teamSettingsScreenTeamNameSectionDescription")}
            />
            <div className={styles.content}>
                <b className={styles.name}>{team.name}</b>
                {accountHasEditRole && (
                    <Button
                        variant={ButtonVariants.filled}
                        heightVariant={ButtonHeight.short}
                        disabled={isLoading}
                        loading={isLoading}
                        onClick={popRenameModal}
                    >
                        {t("teamSettingsScreenTeamNameSectionActionButton")}
                    </Button>
                )}
            </div>
        </div>
    );
};

export default TeamNameSettings;
