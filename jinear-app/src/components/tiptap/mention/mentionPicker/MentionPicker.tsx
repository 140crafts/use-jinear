import cn from "classnames";
import type {Editor} from "@tiptap/core";
import React, {useEffect, useLayoutEffect, useRef, useState} from "react";
import {createPortal} from "react-dom";
import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import {type MentionPickerContent, updateMentionSuggestion} from "../MentionSuggestion";
import {placePickerNextToMentionText} from "./placePickerNextToMentionText";
import styles from "./MentionPicker.module.css";

interface MentionPickerProps {
    editor: Editor;
    pickerContent: MentionPickerContent;
}

const MentionPicker: React.FC<MentionPickerProps> = ({editor, pickerContent}) => {
    const {t} = useTranslation();
    const {candidates, selectCandidate, getMentionTextRect} = pickerContent;
    const [highlightedAccountId, setHighlightedAccountId] = useState<string>();
    const pickerRef = useRef<HTMLDivElement>(null);
    const highlightedRowRef = useRef<HTMLDivElement>(null);
    const highlightedIndex = Math.max(0, candidates.findIndex(({accountId}) => accountId == highlightedAccountId));

    useLayoutEffect(() => {
        const moveHighlight = (step: number) => {
            const nextIndex = (highlightedIndex + step + candidates.length) % candidates.length;
            setHighlightedAccountId(candidates[nextIndex].accountId);
        };

        const onPickerKeyDown = ({key, isComposing}: KeyboardEvent) => {
            if (isComposing) {
                return false;
            }
            switch (key) {
                case "ArrowDown":
                    moveHighlight(1);
                    return true;
                case "ArrowUp":
                    moveHighlight(-1);
                    return true;
                case "Enter":
                case "Tab":
                    selectCandidate(candidates[highlightedIndex]);
                    return true;
                default:
                    return false;
            }
        };

        updateMentionSuggestion(editor, {onPickerKeyDown});
        return () => updateMentionSuggestion(editor, {onPickerKeyDown: () => false});
    }, [editor, candidates, highlightedIndex, selectCandidate]);

    useLayoutEffect(() => {
        const place = () => {
            const mentionTextRect = getMentionTextRect();
            if (pickerRef.current && mentionTextRect) {
                placePickerNextToMentionText(pickerRef.current, mentionTextRect);
            }
        };
        place();
        window.addEventListener("scroll", place, true);
        window.addEventListener("resize", place);
        window.visualViewport?.addEventListener("resize", place);
        return () => {
            window.removeEventListener("scroll", place, true);
            window.removeEventListener("resize", place);
            window.visualViewport?.removeEventListener("resize", place);
        };
    }, [getMentionTextRect, candidates]);

    useEffect(() => {
        highlightedRowRef.current?.scrollIntoView({block: "nearest"});
    }, [highlightedIndex]);

    return createPortal(
        <div ref={pickerRef} role="listbox" className={styles.container}>
            {candidates.map((candidate, index) => {
                const {accountId, username, profilePicture, hasAccess} = candidate;
                const highlighted = index == highlightedIndex;
                return (
                    <div
                        key={accountId}
                        ref={highlighted ? highlightedRowRef : undefined}
                        role="option"
                        aria-selected={highlighted}
                        className={cn(styles.candidate, highlighted && styles.highlighted)}
                        onMouseDown={(event) => event.preventDefault()}
                        onMouseMove={() => setHighlightedAccountId(accountId)}
                        onClick={() => selectCandidate(candidate)}
                    >
                        <ProfilePhoto
                            boringAvatarKey={accountId}
                            url={profilePicture?.url}
                            wrapperClassName={styles.profilePhoto}
                        />
                        <span className={cn(styles.username, "single-line")}>{username}</span>
                        {!hasAccess && <span className={styles.noAccess}>{t("mentionPickerNoAccess")}</span>}
                    </div>
                );
            })}
        </div>,
        document.body
    );
};

export default MentionPicker;
