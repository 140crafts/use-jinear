import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";
import type {TeamDto} from "@/model/be/jinear-core";
import {popTeamPickerModalV2} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuUsers} from "react-icons/lu";
import styles from "./TeamFilterButton.module.css";

interface TeamFilterButtonProps {
    workspaceId: string;
    activeTeamsOfAccount: TeamDto[];
}

const TeamFilterButton: React.FC<TeamFilterButtonProps> = ({workspaceId, activeTeamsOfAccount}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const selectedTeamIds = useQueryState<string[]>("teamIdList", queryStateArrayParser);
    const selectedTeams = activeTeamsOfAccount.filter((team) => selectedTeamIds && selectedTeamIds.indexOf(team.teamId) != -1);
    const isEmpty = selectedTeams.length == 0;

    const onPick = (pickedList: TeamDto[]) => {
        setQueryStateMultiple(
            new Map([
                ["teamIdList", queryStateAnyToStringConverter(pickedList.map((team) => team.teamId))],
                ["topicIds", undefined]
            ])
        );
    };

    const popPicker = () => {
        dispatch(popTeamPickerModalV2({
            visible: true,
            workspaceId,
            multiple: true,
            modalData: activeTeamsOfAccount,
            initialSelectionOnMultiple: selectedTeams,
            onPick
        }));
    };

    return (
        <Button
            heightVariant={ButtonHeight.short}
            variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
            onClick={popPicker}
        >
            <div className={styles.singleItem}>
                <LuUsers/>
                {isEmpty ? t("taskFilterTeamFilterButtonEmpty") :
                    selectedTeams.length == 1 ? <b>{selectedTeams[0].name}</b> :
                        <b>{t("taskFilterTeamFilterButtonSelected").replace("${count}", `${selectedTeams.length}`)}</b>}
            </div>
        </Button>
    );
};

export default TeamFilterButton;
