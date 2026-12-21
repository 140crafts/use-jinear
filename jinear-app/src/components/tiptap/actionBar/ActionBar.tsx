import Button, { ButtonVariants } from "@/components/button";
import useTranslation from "@/locals/useTranslation";
import { Editor, useEditorState } from "@tiptap/react";
import React, {type ChangeEvent, type ReactNode, useEffect, useRef } from "react";
import {
  LuBold,
   LuCodeXml,
  LuHeading1,
  LuHeading2,
  LuHeading3,
  LuHeading4,
  LuHeading5,
  LuHeading6,
  LuImage,
  LuItalic,
  LuList,
  LuListChecks,
  LuListTodo,
  LuQuote,
  LuRedo2,
  LuRemoveFormatting,
  LuStrikethrough,
  LuUndo2
} from "react-icons/lu";
import { MdHorizontalRule, MdLayersClear } from "react-icons/md";
import { PiListNumbers } from "react-icons/pi";
import styles from "./ActionBar.module.scss";
import TableControls from "./tableControls/TableControls";
import { useUploadRichTextImageMutation } from "@/api/richTextImageApi";
import { useAppDispatch } from "@/store";
import { changeLoadingModalVisibility } from "@/slice/modalSlice";
import cn from "classnames";
import type { WorkspaceDto } from "@/be/jinear-core";
import TaskLinkButton from "./taskLinkButton/TaskLinkButton";
import {applyBlockFormatToSelectionOnly, toggleCodeOnSelectionOnly} from "./formatOnlySelection";

export type TipTapActionBarMode = "simple" | "full" | "none";

interface ActionBarProps {
  editor: Editor;
  mode?: TipTapActionBarMode;
  workspaceIdForImages?: string;
  workspaceForTaskLinks?: WorkspaceDto;
  endContent?: ReactNode;
  className?: string;
}

const ActionBar: React.FC<ActionBarProps> = ({ editor, mode = "full", workspaceIdForImages, workspaceForTaskLinks, endContent, className }) => {
  const dispatch = useAppDispatch();
  const { t } = useTranslation();
  const imagePickerButtonRef = useRef<HTMLInputElement>(null);
  const [uploadRichTextImage, { data: uploadRichTextImageResponse, isLoading }] = useUploadRichTextImageMutation();

  // The buttons below read `isActive`/`can` straight off the editor, which under Tiptap v3 only
  // refreshes when this component happens to re-render. Subscribe the task list button explicitly
  // so its toggled state tracks the caret, same reason TableControls does this.
  const taskListState = useEditorState({
    editor,
    selector: ({ editor }) => ({
      isActive: editor.isActive("taskList"),
      canToggle: editor.can().chain().focus().toggleTaskList().run()
    })
  });

  useEffect(() => {
    if (uploadRichTextImageResponse?.data && editor) {
      const url = uploadRichTextImageResponse.data.url;
      if (url && editor) {
        editor.chain().focus().setImage({ src: url }).run();
      }
    }
  }, [uploadRichTextImageResponse, editor]);

  useEffect(() => {
    if (dispatch) {
      dispatch(changeLoadingModalVisibility({ visible: isLoading }));
    }
  }, [dispatch, isLoading]);

  const keepEditorFocus = (event: React.MouseEvent<HTMLDivElement>) => {
    event.preventDefault();
  };

  const pickPhoto = () => {
    if (!editor) {
      return;
    }
    if (imagePickerButtonRef.current) {
      imagePickerButtonRef.current.value = "";
      imagePickerButtonRef.current.click();
    }
  };

  const onSelectFile = (event: ChangeEvent<HTMLInputElement>) => {
    const target = event.target as HTMLInputElement;
    if (target.files && target.files.length) {
      const file = event.target?.files?.[0];
      if (file && workspaceIdForImages) {
        const formData = new FormData();
        formData.append("file", file);
        uploadRichTextImage({ workspaceId: workspaceIdForImages, formData });
      }
      return;
    }
  };

  return (editor && mode != "none") ? (
    <div className={cn(styles.container, className)} onMouseDown={keepEditorFocus}>
      <Button
        onClick={() => editor.chain().focus().toggleBold().run()}
        disabled={!editor.can().chain().focus().toggleBold().run()}
        variant={editor.isActive("bold") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
      >
        <LuBold />
      </Button>
      <Button
        onClick={() => editor.chain().focus().toggleItalic().run()}
        disabled={!editor.can().chain().focus().toggleItalic().run()}
        variant={editor.isActive("italic") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
      >
        <LuItalic />
      </Button>
      <Button
        onClick={() => editor.chain().focus().toggleStrike().run()}
        disabled={!editor.can().chain().focus().toggleStrike().run()}
        variant={editor.isActive("strike") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
      >
        <LuStrikethrough />
      </Button>
      <Button
        onClick={() => editor.chain().focus().unsetAllMarks().run()}
        disabled={!editor.can().chain().focus().unsetAllMarks().run()}
        variant={ButtonVariants.hoverFilled}
      >
        <LuRemoveFormatting />
      </Button>
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.clearNodes())}
          disabled={!editor.can().chain().focus().unsetAllMarks().run()}
          variant={ButtonVariants.hoverFilled}
        >
          <MdLayersClear />
        </Button>
      )}
      {mode != "simple" && <span className={styles.divider} />}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleHeading({ level: 1 }))}
          variant={editor.isActive("heading", { level: 1 }) ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuHeading1 />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleHeading({ level: 2 }))}
          variant={editor.isActive("heading", { level: 2 }) ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuHeading2 />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleHeading({ level: 3 }))}
          variant={editor.isActive("heading", { level: 3 }) ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuHeading3 />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleHeading({ level: 4 }))}
          variant={editor.isActive("heading", { level: 4 }) ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuHeading4 />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleHeading({ level: 5 }))}
          variant={editor.isActive("heading", { level: 5 }) ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuHeading5 />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleHeading({ level: 6 }))}
          variant={editor.isActive("heading", { level: 6 }) ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuHeading6 />
        </Button>
      )}
      {mode != "simple" && <span className={styles.divider} />}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleBulletList())}
          disabled={!editor.can().chain().focus().toggleBulletList().run()}
          variant={editor.isActive("bulletList") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuList />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleOrderedList())}
          disabled={!editor.can().chain().focus().toggleOrderedList().run()}
          variant={editor.isActive("orderedList") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <PiListNumbers />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleTaskList())}
          disabled={!taskListState?.canToggle}
          variant={taskListState?.isActive ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
          data-tooltip-top={t("textEditorTaskList")}
        >
          <LuListChecks />
        </Button>
      )}
      {mode != "simple" && <span className={styles.divider} />}
      {mode != "simple" && (
        <Button
          onClick={() => toggleCodeOnSelectionOnly(editor)}
          disabled={!editor.can().chain().focus().toggleCodeBlock().run()}
          variant={editor.isActive("codeBlock") || editor.isActive("code") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuCodeXml />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => applyBlockFormatToSelectionOnly(editor, (chain) => chain.toggleBlockquote())}
          disabled={!editor.can().chain().focus().toggleBlockquote().run()}
          variant={editor.isActive("blockquote") ? ButtonVariants.contrast : ButtonVariants.hoverFilled}
        >
          <LuQuote />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => editor.chain().focus().setHorizontalRule().run()}
          disabled={!editor.can().chain().focus().setHorizontalRule().run()}
          variant={ButtonVariants.hoverFilled}
        >
          <MdHorizontalRule />
        </Button>
      )}
      {mode != "simple" && <span className={styles.divider} />}
      {mode != "simple" && (
        <Button
          onClick={() => editor.chain().focus().undo().run()}
          disabled={!editor.can().chain().focus().undo().run()}
          variant={ButtonVariants.hoverFilled}
        >
          <LuUndo2 />
        </Button>
      )}
      {mode != "simple" && (
        <Button
          onClick={() => editor.chain().focus().redo().run()}
          disabled={!editor.can().chain().focus().redo().run()}
          variant={ButtonVariants.hoverFilled}
        >
          <LuRedo2 />
        </Button>
      )}
      {mode != "simple" && <span className={styles.divider} />}
      {mode != "simple" && workspaceIdForImages && (
        <>
          <Button
            onClick={pickPhoto}
            disabled={isLoading}
            variant={ButtonVariants.hoverFilled}
          >
            <LuImage />
          </Button>
          <input
            ref={imagePickerButtonRef}
            type="file"
            accept="image/*"
            className={styles.photoInput}
            onChange={onSelectFile}
          />
        </>
      )}
      {mode != "simple" && <TableControls editor={editor} />}
      {mode != "simple" && workspaceForTaskLinks && <TaskLinkButton editor={editor} workspace={workspaceForTaskLinks} />}
      {mode != "simple" && endContent && (
        <>
          <span className={styles.divider} />
          {endContent}
        </>
      )}
    </div>
  ) : null;
};

export default ActionBar;
