import {type Editor, Extension} from "@tiptap/core";
import {PluginKey} from "@tiptap/pm/state";
import {Suggestion, type SuggestionProps} from "@tiptap/suggestion";
import type {MentionCandidate} from "./MentionCandidate";
import {MENTION} from "./Mention";

const MAX_CANDIDATES_IN_PICKER = 20;

export interface MentionPickerContent {
    candidates: MentionCandidate[];
    selectCandidate: (candidate: MentionCandidate) => void;
    getMentionTextRect: () => DOMRect | null;
}

interface MentionSuggestionStorage {
    mentionCandidates: MentionCandidate[];
    onPickerContentChange: (pickerContent: MentionPickerContent | null) => void;
    onPickerKeyDown: (event: KeyboardEvent) => boolean;
}

declare module "@tiptap/core" {
    interface Storage {
        mentionSuggestion: MentionSuggestionStorage;
    }
}

export const updateMentionSuggestion = (editor: Editor, changes: Partial<MentionSuggestionStorage>) => {
    Object.assign(editor.storage.mentionSuggestion, changes);
};

const candidatesMatchingUsername = (candidates: MentionCandidate[], typedUsername: string) => {
    const typed = typedUsername.toLowerCase();
    const matching = candidates.filter(({username}) => username.toLowerCase().includes(typed));
    const startingWithTyped = matching.filter(({username}) => username.toLowerCase().startsWith(typed));
    const containingTyped = matching.filter((candidate) => !startingWithTyped.includes(candidate));
    return [...startingWithTyped, ...containingTyped].slice(0, MAX_CANDIDATES_IN_PICKER);
};

const toPickerContent = ({items, command, clientRect}: SuggestionProps<MentionCandidate, MentionCandidate>): MentionPickerContent => ({
    candidates: items,
    selectCandidate: command,
    getMentionTextRect: () => clientRect?.() ?? null
});

export const MentionSuggestion = Extension.create<object, MentionSuggestionStorage>({
    name: "mentionSuggestion",

    addStorage() {
        return {
            mentionCandidates: [],
            onPickerContentChange: () => undefined,
            onPickerKeyDown: () => false
        };
    },

    onBlur() {
        this.editor.storage.mentionSuggestion.onPickerContentChange(null);
    },

    addProseMirrorPlugins() {
        const editorOfSuggestion = this.editor;
        const storage = () => editorOfSuggestion.storage.mentionSuggestion;
        return [
            Suggestion<MentionCandidate, MentionCandidate>({
                editor: editorOfSuggestion,
                pluginKey: new PluginKey("mentionSuggestion"),
                allow: ({state, range}) => {
                    const mentionType = state.schema.nodes[MENTION];
                    return Boolean(state.doc.resolve(range.from).parent.type.contentMatch.matchType(mentionType));
                },
                shouldShow: ({query}) => candidatesMatchingUsername(storage().mentionCandidates, query).length > 0,
                items: ({query}) => candidatesMatchingUsername(storage().mentionCandidates, query),
                command: ({editor, range, props: {accountId, username}}) => {
                    const nextCharacter = editor.state.doc.resolve(range.to).nodeAfter?.text?.[0];
                    const rangeToReplace = {from: range.from, to: nextCharacter == " " ? range.to + 1 : range.to};
                    editor.chain().focus().insertContentAt(rangeToReplace, [
                        {type: MENTION, attrs: {accountId, usernameWhenMentioned: username}},
                        {type: "text", text: " "}
                    ]).run();
                },
                render: () => ({
                    onStart: (suggestion) => storage().onPickerContentChange(toPickerContent(suggestion)),
                    onUpdate: (suggestion) => storage().onPickerContentChange(toPickerContent(suggestion)),
                    onExit: () => storage().onPickerContentChange(null),
                    onKeyDown: ({event}) => storage().onPickerKeyDown(event)
                })
            })
        ];
    }
});
