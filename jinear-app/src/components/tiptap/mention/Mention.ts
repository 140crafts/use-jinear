import {type Editor, mergeAttributes, Node} from "@tiptap/core";

export const MENTION = "mention";
const ACCOUNT_ID_ATTRIBUTE = "data-account-id";

export type UsernamesByAccountId = Record<string, string | null | undefined>;

interface MentionStorage {
    currentUsernamesByAccountId: UsernamesByAccountId;
    usernameRenderers: Set<() => void>;
}

declare module "@tiptap/core" {
    interface Storage {
        mention: MentionStorage;
    }
}

const mentionText = (username?: string | null) => `@${username ?? ""}`;

const usernameInMentionText = (element: HTMLElement) => element.textContent?.trim().replace(/^@/, "") || null;

export const showCurrentUsernamesInMentions = (editor: Editor, currentUsernamesByAccountId: UsernamesByAccountId) => {
    const storage = editor.storage.mention;
    storage.currentUsernamesByAccountId = currentUsernamesByAccountId;
    storage.usernameRenderers.forEach((renderUsername) => renderUsername());
};

export const Mention = Node.create<object, MentionStorage>({
    name: MENTION,

    group: "inline",

    inline: true,

    atom: true,

    addStorage() {
        return {
            currentUsernamesByAccountId: {},
            usernameRenderers: new Set()
        };
    },

    addAttributes() {
        return {
            accountId: {
                default: null,
                parseHTML: (element) => element.getAttribute(ACCOUNT_ID_ATTRIBUTE),
                renderHTML: ({accountId}) => ({[ACCOUNT_ID_ATTRIBUTE]: accountId})
            },
            usernameWhenMentioned: {
                default: null,
                parseHTML: usernameInMentionText,
                renderHTML: () => ({})
            }
        };
    },

    parseHTML() {
        return [{tag: `span[data-type="${MENTION}"][${ACCOUNT_ID_ATTRIBUTE}]`}];
    },

    renderHTML({node, HTMLAttributes}) {
        return ["span", mergeAttributes(HTMLAttributes, {"data-type": MENTION}), mentionText(node.attrs.usernameWhenMentioned)];
    },

    renderText({node}) {
        return mentionText(node.attrs.usernameWhenMentioned);
    },

    addNodeView() {
        return ({node}) => {
            const storage = this.storage;
            const dom = document.createElement("span");
            let mentionNode = node;

            const renderUsername = () => {
                const {accountId, usernameWhenMentioned} = mentionNode.attrs;
                const currentUsername = storage.currentUsernamesByAccountId[accountId];
                dom.setAttribute("data-type", MENTION);
                dom.setAttribute(ACCOUNT_ID_ATTRIBUTE, accountId);
                dom.textContent = mentionText(currentUsername ?? usernameWhenMentioned);
            };

            renderUsername();
            storage.usernameRenderers.add(renderUsername);

            return {
                dom,
                update: (updatedNode) => {
                    if (updatedNode.type !== mentionNode.type) {
                        return false;
                    }
                    mentionNode = updatedNode;
                    renderUsername();
                    return true;
                },
                destroy: () => {
                    storage.usernameRenderers.delete(renderUsername);
                }
            };
        };
    }
});
