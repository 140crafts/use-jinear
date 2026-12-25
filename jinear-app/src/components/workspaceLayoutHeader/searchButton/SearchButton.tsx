import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {popGlobalSearchModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import React from "react";
import {LuSearch} from "react-icons/lu";
import styles from "./SearchButton.module.scss";

interface SearchButtonProps {
    workspace: WorkspaceDto;
}

const SHORTCUT_LABEL = /Mac/.test(navigator.userAgent) ? "⌘K" : "Ctrl K";

const SearchButton: React.FC<SearchButtonProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const popSearch = () => {
        dispatch(popGlobalSearchModal({
            visible: true,
            workspaceId: workspace.workspaceId,
            workspaceUsername: workspace.username
        }));
    };

    return (
        <Button
            className={styles.container}
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            shortcut="search"
            onClick={popSearch}
        >
            <LuSearch className={styles.icon}/>
            <span className={styles.label}>{t("mainFeaturesMenuLabelSearch")}</span>
            <span aria-hidden={true}>{SHORTCUT_LABEL}</span>
        </Button>
    );
};

export default SearchButton;
