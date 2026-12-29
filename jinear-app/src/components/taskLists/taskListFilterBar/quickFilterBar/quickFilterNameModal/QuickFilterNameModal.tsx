import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import Modal from "@/components/modal/modal/Modal";
import useTranslation from "@/locales/useTranslation";
import React, {type FormEvent, useState} from "react";
import styles from "./QuickFilterNameModal.module.css";

interface QuickFilterNameModalProps {
    title: string;
    info?: string;
    initialName?: string;
    isSaving: boolean;
    onSubmit: (trimmedName: string) => void;
    requestClose: () => void;
    children?: React.ReactNode;
}

const MAX_NAME_LENGTH = 255;

const QuickFilterNameModal: React.FC<QuickFilterNameModalProps> = ({
                                                                       title,
                                                                       info,
                                                                       initialName = "",
                                                                       isSaving,
                                                                       onSubmit,
                                                                       requestClose,
                                                                       children
                                                                   }) => {
    const {t} = useTranslation();
    const [name, setName] = useState(initialName);
    const trimmedName = name.trim();
    const canBeSubmitted = trimmedName.length != 0 && !isSaving;

    const submit = (event: FormEvent) => {
        event.preventDefault();
        if (canBeSubmitted) {
            onSubmit(trimmedName);
        }
    };

    return (
        <Modal visible={true} title={title} hasTitleCloseButton={true} requestClose={requestClose}>
            <form className={styles.form} onSubmit={submit}>
                <label className={styles.inputWithLabel}>
                    {t("quickFilterName")}
                    <input
                        type="text"
                        autoFocus={true}
                        maxLength={MAX_NAME_LENGTH}
                        value={name}
                        onChange={(event) => setName(event.target.value)}
                    />
                </label>
                {children}
                {info && <span className={styles.info}>{info}</span>}
                <div className={styles.actionBar}>
                    <Button type="button" heightVariant={ButtonHeight.short} onClick={requestClose}>
                        {t("genericPickerModalCancelButton")}
                    </Button>
                    <Button
                        type="submit"
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.contrast}
                        className={styles.saveButton}
                        disabled={!canBeSubmitted}
                        loading={isSaving}
                    >
                        {t("quickFilterSaveButton")}
                    </Button>
                </div>
            </form>
        </Modal>
    );
};

export default QuickFilterNameModal;
