import {type ChainedCommands, CommandManager, type Editor} from "@tiptap/core";
import type {Node as ProseMirrorNode, ResolvedPos} from "@tiptap/pm/model";
import {type EditorState, Selection, TextSelection, type Transaction} from "@tiptap/pm/state";
import {canSplit} from "@tiptap/pm/transform";

const HARD_BREAK = "hardBreak";
const CODE_MARK = "code";
const LIST_ITEM_TYPES = ["listItem", "taskItem"];
const LINE_BREAK = "\n";

const isLineBreakNode = (node: ProseMirrorNode | null | undefined): boolean => node?.type.name === HARD_BREAK;

const isInsideCodeTextblock = ($pos: ResolvedPos): boolean => $pos.parent.type.spec.code === true;

const isLineBreakBefore = ($pos: ResolvedPos): boolean => {
    const nodeBefore = $pos.nodeBefore;
    if (isLineBreakNode(nodeBefore)) {
        return true;
    }
    return isInsideCodeTextblock($pos) && !!nodeBefore?.text?.endsWith(LINE_BREAK);
};

const isLineBreakAfter = ($pos: ResolvedPos): boolean => {
    const nodeAfter = $pos.nodeAfter;
    if (isLineBreakNode(nodeAfter)) {
        return true;
    }
    return isInsideCodeTextblock($pos) && !!nodeAfter?.text?.startsWith(LINE_BREAK);
};

const isAtTextblockStart = ($pos: ResolvedPos): boolean => $pos.parentOffset === 0;

const isAtTextblockEnd = ($pos: ResolvedPos): boolean => $pos.parentOffset === $pos.parent.content.size;

const isAtLineStart = ($pos: ResolvedPos): boolean => isAtTextblockStart($pos) || isLineBreakBefore($pos);

const isAtLineEnd = ($pos: ResolvedPos): boolean => isAtTextblockEnd($pos) || isLineBreakAfter($pos);

const moveSelectionStartPastLineEnd = (doc: ProseMirrorNode, from: number, to: number): number => {
    const $from = doc.resolve(from);
    if (isLineBreakAfter($from)) {
        return from + 1;
    }
    if (!isAtTextblockEnd($from)) {
        return from;
    }
    const nextTextPosition = Selection.findFrom(doc.resolve($from.after()), 1, true);
    return nextTextPosition && nextTextPosition.from <= to ? nextTextPosition.from : from;
};

const moveSelectionEndBeforeLineStart = (doc: ProseMirrorNode, from: number, to: number): number => {
    const $to = doc.resolve(to);
    if (isLineBreakBefore($to)) {
        return to - 1;
    }
    if (!isAtTextblockStart($to)) {
        return to;
    }
    const previousTextPosition = Selection.findFrom(doc.resolve($to.before()), -1, true);
    return previousTextPosition && previousTextPosition.to >= from ? previousTextPosition.to : to;
};

const splitDepthAt = (doc: ProseMirrorNode, position: number): number => {
    const $position = doc.resolve(position);
    const textblockParent = $position.depth > 1 ? $position.node(-1) : null;
    if (textblockParent && LIST_ITEM_TYPES.includes(textblockParent.type.name) && canSplit(doc, position, 2)) {
        return 2;
    }
    return canSplit(doc, position, 1) ? 1 : 0;
};

const splitTextblockAtSelectionEdge = (tr: Transaction, position: number, selectionEdge: "start" | "end") => {
    const $position = tr.doc.resolve(position);
    if (!$position.parent.isTextblock || isAtTextblockStart($position) || isAtTextblockEnd($position)) {
        return;
    }
    const splitDepth = splitDepthAt(tr.doc, position);
    if (splitDepth === 0) {
        return;
    }
    let splitPosition = position;
    if (selectionEdge === "end" && isLineBreakAfter($position)) {
        tr.delete(position, position + 1);
    } else if (selectionEdge === "start" && isLineBreakBefore($position)) {
        tr.delete(position - 1, position);
        splitPosition = position - 1;
    }
    const $splitPosition = tr.doc.resolve(splitPosition);
    if (isAtTextblockStart($splitPosition) || isAtTextblockEnd($splitPosition)) {
        return;
    }
    tr.split(splitPosition, splitDepth);
};

const selectedRangeWithoutLineEdges = (selection: Selection, doc: ProseMirrorNode) => {
    const from = moveSelectionStartPastLineEnd(doc, selection.from, selection.to);
    const to = moveSelectionEndBeforeLineStart(doc, from, selection.to);
    return {from, to};
};

const splitTextblocksAroundSelection = (tr: Transaction) => {
    if (!(tr.selection instanceof TextSelection) || tr.selection.empty) {
        return;
    }
    const {from, to} = selectedRangeWithoutLineEdges(tr.selection, tr.doc);
    if (from >= to) {
        return;
    }
    const stepCountBeforeSplit = tr.steps.length;
    splitTextblockAtSelectionEdge(tr, to, "end");
    splitTextblockAtSelectionEdge(tr, from, "start");
    const splitMapping = tr.mapping.slice(stepCountBeforeSplit);
    tr.setSelection(TextSelection.create(tr.doc, splitMapping.map(from, 1), splitMapping.map(to, -1)));
};

export const applyBlockFormatToSelectionOnly = (
    editor: Editor,
    applyBlockFormat: (chain: ChainedCommands) => ChainedCommands
): boolean => {
    const splitTransaction = editor.state.tr;
    splitTextblocksAroundSelection(splitTransaction);
    const splitState = editor.state.apply(splitTransaction);
    const formatTransaction = splitState.tr;
    const formatChainOnSplitState = new CommandManager({editor, state: splitState}).createChain(formatTransaction);
    const formatApplied = applyBlockFormat(formatChainOnSplitState).run();
    if (formatApplied) {
        const splitAndFormatTransaction = editor.state.tr;
        [...splitTransaction.steps, ...formatTransaction.steps].forEach((step) => splitAndFormatTransaction.step(step));
        splitAndFormatTransaction.setSelection(Selection.fromJSON(splitAndFormatTransaction.doc, formatTransaction.selection.toJSON()));
        editor.view.dispatch(splitAndFormatTransaction);
    }
    editor.commands.focus();
    return formatApplied;
};

const isSelectionPartOfOneLine = (state: EditorState): boolean => {
    if (!(state.selection instanceof TextSelection) || state.selection.empty) {
        return false;
    }
    const {from, to} = selectedRangeWithoutLineEdges(state.selection, state.doc);
    if (from >= to) {
        return false;
    }
    const $from = state.doc.resolve(from);
    const $to = state.doc.resolve(to);
    if (!$from.sameParent($to) || state.doc.textBetween(from, to, LINE_BREAK, LINE_BREAK).includes(LINE_BREAK)) {
        return false;
    }
    return !(isAtLineStart($from) && isAtLineEnd($to));
};

export const toggleCodeOnSelectionOnly = (editor: Editor): boolean => {
    const codeMarkType = editor.schema.marks[CODE_MARK];
    const {$from} = editor.state.selection;
    if (codeMarkType && isSelectionPartOfOneLine(editor.state) && $from.parent.type.allowsMarkType(codeMarkType)) {
        return editor.chain().focus().toggleCode().run();
    }
    return applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleCodeBlock());
};
