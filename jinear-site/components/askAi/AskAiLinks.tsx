"use client";

import { useState } from "react";
import { ForwardChevron } from "@/components/sitePage/Chevrons";
import { ASK_AI_PROMPT } from "@/utils/constants";
import styles from "./AskAiLinks.module.scss";

const PROMPT_COPIED_MESSAGE_MILLISECONDS = 2000;
const ENCODED_ASK_AI_PROMPT = encodeURIComponent(ASK_AI_PROMPT);

const ASK_AI_ASSISTANTS = [
  { name: "Claude", href: `https://claude.ai/new?q=${ENCODED_ASK_AI_PROMPT}` },
  { name: "ChatGPT", href: `https://chatgpt.com/?prompt=${ENCODED_ASK_AI_PROMPT}` },
  { name: "Gemini", href: `https://www.google.com/search?udm=50&q=${ENCODED_ASK_AI_PROMPT}` },
];

const AskAiLinks = ({ showsForwardChevrons }: { showsForwardChevrons: boolean }) => {
  const [promptIsCopied, setPromptIsCopied] = useState(false);

  const copyPrompt = async () => {
    try {
      await navigator.clipboard.writeText(ASK_AI_PROMPT);
    } catch {
      return;
    }
    setPromptIsCopied(true);
    window.setTimeout(() => setPromptIsCopied(false), PROMPT_COPIED_MESSAGE_MILLISECONDS);
  };

  return (
    <>
      {ASK_AI_ASSISTANTS.map(({ name, href }) => (
        <a key={name} href={href} target="_blank" rel="noreferrer">
          {name}
          {showsForwardChevrons && <ForwardChevron />}
        </a>
      ))}
      <button type="button" className={styles.copyPromptButton} onClick={copyPrompt}>
        <span aria-live="polite">{promptIsCopied ? "Copied" : "Copy the prompt"}</span>
      </button>
    </>
  );
};

export default AskAiLinks;
