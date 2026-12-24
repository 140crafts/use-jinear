import type {Editor} from "@tiptap/core";
import {useEffect, useState} from "react";
import type {MentionCandidate} from "./MentionCandidate";
import {type MentionPickerContent, updateMentionSuggestion} from "./MentionSuggestion";

export const useMentionPickerContent = (editor: Editor | null, mentionCandidates?: MentionCandidate[]) => {
    const [pickerContent, setPickerContent] = useState<MentionPickerContent | null>(null);

    useEffect(() => {
        if (editor) {
            updateMentionSuggestion(editor, {
                mentionCandidates: mentionCandidates ?? [],
                onPickerContentChange: setPickerContent
            });
        }
    }, [editor, mentionCandidates]);

    return pickerContent;
};
