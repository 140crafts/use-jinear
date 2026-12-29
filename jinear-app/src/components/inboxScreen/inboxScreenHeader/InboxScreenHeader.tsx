import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProjectPickerButton from "@/components/projectPickerMenu/ProjectPickerButton";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoClose} from "react-icons/io5";
import styles from "./InboxScreenHeader.module.css";

interface InboxScreenHeaderProps {
    workspace?: WorkspaceDto | null;
    filterBy?: ProjectDto;
    setFilterBy?: React.Dispatch<React.SetStateAction<ProjectDto | undefined>>;
}

const InboxScreenHeader: React.FC<InboxScreenHeaderProps> = ({workspace, filterBy, setFilterBy}) => {
    const {t} = useTranslation();

    const clearFilter = () => {
        setFilterBy?.(undefined);
    };

    return (
        <div className={styles.container}>
            <h2>{t("inboxScreenHeader")}</h2>
            <div className={styles.actionBar}>
                <div
                    className={styles.subTitle}
                    dangerouslySetInnerHTML={{
                        __html: filterBy
                            ? t("inboxHeaderFilteredProjectSubtitle").replace("${projectName}", filterBy.name)
                            : t("inboxHeaderAllProjectsSubtitle"),
                    }}
                />
                {filterBy ? (
                    <Button
                        onClick={clearFilter}
                        variant={ButtonVariants.filled}
                        heightVariant={ButtonHeight.short}
                        className={styles.filterButtonWithActiveFilter}
                    >
                        <IoClose/>
                        <div className="spacer-w-1"/>
                        {t("inboxScreenClearFilterButton")}
                    </Button>
                ) : (
                    <ProjectPickerButton
                        workspaceId={workspace?.workspaceId ?? ""}
                        align="right"
                        disabled={!workspace}
                        heightVariant={ButtonHeight.short}
                        onPick={(pickedProject) => setFilterBy?.(pickedProject)}
                    >
                        {t("inboxScreenFilterButton")}
                    </ProjectPickerButton>
                )}
            </div>
        </div>
    );
};

export default InboxScreenHeader;
