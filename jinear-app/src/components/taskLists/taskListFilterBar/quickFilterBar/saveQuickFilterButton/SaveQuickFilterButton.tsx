import Button, {ButtonHeight} from "@/components/button";
import CheckboxOptionRow from "@/components/checkboxOptionRow/CheckboxOptionRow";
import useTranslation from "@/locales/useTranslation";
import {useInitializeQuickFilterMutation} from "@/store/api/taskQuickFilterApi";
import React, {useState} from "react";
import QuickFilterNameModal from "../quickFilterNameModal/QuickFilterNameModal";
import {useCriteriaOfSelectedFilters} from "../useCriteriaOfSelectedFilters";
import {useQuickFilterSelection} from "../useQuickFilterSelection";
import {useQuickFiltersOfProject} from "../useQuickFiltersOfProject";
import styles from "./SaveQuickFilterButton.module.css";

const SaveQuickFilterButton: React.FC = () => {
    const {t} = useTranslation();
    const [modalVisible, setModalVisible] = useState(false);
    const [followsTheUser, setFollowsTheUser] = useState(false);
    const {projectId, quickFilters, canEditQuickFilters} = useQuickFiltersOfProject();
    const {isTheWholeSelection} = useQuickFilterSelection();
    const {includesCurrentAccount, accountCriteriaThatIncludeCurrentAccount, retrieveCriteriaOfSelectedFilters} = useCriteriaOfSelectedFilters();
    const [initializeQuickFilter, {isLoading}] = useInitializeQuickFilterMutation();
    const isAlreadySaved = quickFilters.some((quickFilter) => isTheWholeSelection(quickFilter.criteria));

    if (projectId == null || !canEditQuickFilters || isAlreadySaved) {
        return null;
    }

    const openModal = () => {
        setFollowsTheUser(false);
        setModalVisible(true);
    };

    const save = async (name: string) => {
        const criteria = retrieveCriteriaOfSelectedFilters(followsTheUser ? accountCriteriaThatIncludeCurrentAccount : undefined);
        const {error} = await initializeQuickFilter({projectId, taskQuickFilterInitializeRequest: {name, criteria}});
        if (!error) {
            setModalVisible(false);
        }
    };

    return (
        <>
            <Button heightVariant={ButtonHeight.short} className={styles.button} onClick={openModal}>
                {t("quickFilterSave")}
            </Button>
            {modalVisible && (
                <QuickFilterNameModal
                    title={t("quickFilterSaveTitle")}
                    info={t("quickFilterSaveInfo")}
                    isSaving={isLoading}
                    onSubmit={save}
                    requestClose={() => setModalVisible(false)}
                >
                    {includesCurrentAccount && (
                        <CheckboxOptionRow
                            id="quick-filter-follows-the-user"
                            label={t("quickFilterFollowsAccountThatUsesIt")}
                            detail={t("quickFilterFollowsAccountThatUsesItDetail")}
                            checked={followsTheUser}
                            onChange={setFollowsTheUser}
                        />
                    )}
                </QuickFilterNameModal>
            )}
        </>
    );
};

export default SaveQuickFilterButton;
