import Button, {ButtonHeight} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {useToggle} from "@/hooks/useToggle";
import type {CurrentAccountProjectMembershipDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useRetrieveMembershipsQuery} from "@/store/api/projectMemberApi";
import {popNewProjectModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import {normalizeForSearch} from "@/util/normalizeHelper";
import React, {type KeyboardEvent, useState} from "react";
import {LuChevronDown, LuChevronRight} from "react-icons/lu";
import {useNavigate} from "react-router-dom";
import MenuGroupTitle from "../menuGroupTitle/MenuGroupTitle";
import styles from "./BasicProjectList.module.css";
import BasicProjectButton from "./basicProjectButton/BasicProjectButton";
import ReorderableProjectList from "./reorderableProjectList/ReorderableProjectList";

const MAX_PROJECT_COUNT_WITHOUT_SEARCH = 7;

interface BasicProjectListProps {
    workspace: WorkspaceDto;
}

const projectMatchesSearch = ({project}: CurrentAccountProjectMembershipDto, normalizedSearchText: string) =>
    normalizeForSearch(project.name).includes(normalizedSearchText) || normalizeForSearch(project.tag).startsWith(normalizedSearchText);

const BasicProjectList: React.FC<BasicProjectListProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const navigate = useNavigate();
    const [archivedVisible, toggleArchivedVisible] = useToggle(false);
    const [searchText, setSearchText] = useState("");

    const {currentData: membershipsResponse, isLoading} = useRetrieveMembershipsQuery({workspaceId: workspace.workspaceId});

    const memberships = membershipsResponse?.data ?? [];
    const searchIsVisible = memberships.length > MAX_PROJECT_COUNT_WITHOUT_SEARCH;
    const normalizedSearchText = searchIsVisible ? normalizeForSearch(searchText) : "";
    const isSearching = normalizedSearchText != "";
    const shownMemberships = isSearching
        ? memberships.filter((membership) => projectMatchesSearch(membership, normalizedSearchText))
        : memberships;
    const activeMemberships = shownMemberships.filter(({project}) => project.projectState == "ACTIVE");
    const archivedMemberships = shownMemberships.filter(({project}) => project.projectState == "ARCHIVED");
    const starredMemberships = activeMemberships.filter(({isStarred}) => isStarred);
    const unstarredMemberships = activeMemberships.filter(({isStarred}) => !isStarred);

    const openNewProjectModal = () => {
        dispatch(popNewProjectModal({visible: true, workspace}));
    };

    const onSearchInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        const [firstMatch] = shownMemberships;
        if (e.key == "Enter" && isSearching && firstMatch) {
            setSearchText("");
            navigate(`/${workspace.username}/tasks/${firstMatch.project.username}`);
        }
    };

    return (
        <div className={styles.container}>
            {searchIsVisible && (
                <input
                    type="text"
                    className={styles.searchInput}
                    placeholder={t("sideMenuProjectSearchPlaceholder")}
                    aria-label={t("sideMenuProjectSearchPlaceholder")}
                    value={searchText}
                    onChange={(e) => setSearchText(e.target.value)}
                    onKeyDown={onSearchInputKeyDown}
                />
            )}

            {isSearching && (
                <div className={styles.projectListContainer}>
                    {shownMemberships.map((membership) => (
                        <BasicProjectButton key={membership.projectId} workspace={workspace} membership={membership}/>
                    ))}
                    {shownMemberships.length == 0 && <div className={styles.emptyLabel}>{t("sideMenuProjectSearchEmpty")}</div>}
                </div>
            )}

            {!isSearching && starredMemberships.length != 0 && (
                <div className={styles.projectListContainer}>
                    <MenuGroupTitle label={t("sideMenuStarredProjectsTitle")}/>
                    <ReorderableProjectList workspace={workspace} memberships={starredMemberships} everyMembershipInOrder={memberships}/>
                </div>
            )}

            {!isSearching && (
                <div className={styles.projectListContainer}>
                    <MenuGroupTitle
                        label={t("sideMenuYourProjectsTitle")}
                        hasAddButton={true}
                        onAddButtonClick={openNewProjectModal}
                    />
                    {isLoading && <CircularLoading/>}
                    <ReorderableProjectList workspace={workspace} memberships={unstarredMemberships} everyMembershipInOrder={memberships}/>
                    {archivedMemberships.length != 0 && (
                        <div className={styles.archivedListContainer}>
                            <Button heightVariant={ButtonHeight.short} className={styles.menuActionButton} onClick={toggleArchivedVisible}>
                                {archivedVisible ? <LuChevronDown/> : <LuChevronRight/>}
                                {t("sideMenuArchivedProjectsTitle").replace(
                                    "${n}",
                                    archivedMemberships.length > 99 ? "99+" : archivedMemberships.length + ""
                                )}
                            </Button>
                            {archivedVisible && (
                                <div className={styles.archivedList}>
                                    {archivedMemberships.map((membership) => (
                                        <BasicProjectButton key={membership.projectId} workspace={workspace} membership={membership}/>
                                    ))}
                                </div>
                            )}
                        </div>
                    )}
                </div>
            )}
        </div>
    );
};

export default BasicProjectList;
