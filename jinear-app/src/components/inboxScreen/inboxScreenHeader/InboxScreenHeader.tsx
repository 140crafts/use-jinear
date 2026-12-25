import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import {popProjectPickerModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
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
    const dispatch = useAppDispatch();

    const popFilterProjectModal = () => {
        dispatch(popProjectPickerModal({workspaceId: workspace?.workspaceId, visible: true, onPick: setFilterBy}));
    };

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
                <Button
                    onClick={filterBy ? clearFilter : popFilterProjectModal}
                    variant={ButtonVariants.filled}
                    heightVariant={ButtonHeight.short}
                    className={filterBy ? styles.filterButtonWithActiveFilter : undefined}
                >
                    {filterBy ? (
                        <>
                            <IoClose/>
                            <div className="spacer-w-1"/>
                            {t("inboxScreenClearFilterButton")}
                        </>
                    ) : (
                        t("inboxScreenFilterButton")
                    )}
                </Button>
            </div>
        </div>
    );
};

export default InboxScreenHeader;
