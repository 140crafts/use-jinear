import type {TeamDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./AllTasksScreenHeader.module.css";

interface AllTasksScreenHeaderProps {
    isAssignmentsView: boolean;
    selectedTeams?: TeamDto[];
}

const AllTasksScreenHeader: React.FC<AllTasksScreenHeaderProps> = ({isAssignmentsView, selectedTeams}) => {
    const {t} = useTranslation();

    const describeTeamScope = (teams: TeamDto[]) => {
        if (teams.length == 0) {
            return t("allTasksScreenSubtitleScopeAllTeams");
        }
        if (teams.length == 1) {
            return t("allTasksScreenSubtitleScopeSingleTeam").split("${teamName}").join(teams[0].name);
        }
        return t("allTasksScreenSubtitleScopeMultipleTeams").split("${count}").join(`${teams.length}`);
    };

    const [subtitleTextBeforeTeamScope, subtitleTextAfterTeamScope] =
        t(isAssignmentsView ? "assignmentsScreenSubtitle" : "allTasksScreenSubtitle").split("${teamScope}");

    return (
        <div className={styles.container}>
            <h2>{t(isAssignmentsView ? "assignmentsScreenTitle" : "allTasksScreenTitle")}</h2>
            {selectedTeams && (
                <div>
                    {subtitleTextBeforeTeamScope}
                    <b>{describeTeamScope(selectedTeams)}</b>
                    {subtitleTextAfterTeamScope}
                </div>
            )}
        </div>
    );
};

export default AllTasksScreenHeader;
