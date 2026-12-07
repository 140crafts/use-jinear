import transcript from "./mcp-demo-transcript.json";

export interface McpDemoToolCall {
  toolName: string;
  summary: string;
}

export interface McpDemoResult {
  imageName: string;
  phoneImageName: string;
  alt: string;
}

export type McpDemoReplyBlock =
  | { kind: "paragraph"; words: string[] }
  | { kind: "list"; itemWords: string[][] };

interface McpDemoExchangeSource {
  message: string;
  toolCalls: McpDemoToolCall[];
  reply: string;
  result?: McpDemoResult;
}

export interface McpDemoExchange extends McpDemoExchangeSource {
  replyBlocks: McpDemoReplyBlock[];
  replyWordCount: number;
}

interface McpDemoTranscriptSource {
  assistantName: string;
  recordedOn: string;
  exchanges: McpDemoExchangeSource[];
}

export interface McpDemoTranscript {
  assistantName: string;
  recordedOn: string;
  exchanges: McpDemoExchange[];
}

const LIST_ITEM_PREFIX = "- ";

const wordsOf = (text: string) => text.split(" ").filter((word) => word.length > 0);

const replyBlockOf = (blockText: string): McpDemoReplyBlock => {
  const lines = blockText.split("\n");
  if (lines.every((line) => line.startsWith(LIST_ITEM_PREFIX))) {
    return { kind: "list", itemWords: lines.map((line) => wordsOf(line.slice(LIST_ITEM_PREFIX.length))) };
  }
  return { kind: "paragraph", words: wordsOf(lines.join(" ")) };
};

const wordCountOf = (replyBlock: McpDemoReplyBlock) =>
  replyBlock.kind === "paragraph"
    ? replyBlock.words.length
    : replyBlock.itemWords.reduce((itemWordTotal, itemWords) => itemWordTotal + itemWords.length, 0);

const exchangeWithReplyBlocksOf = (exchangeSource: McpDemoExchangeSource): McpDemoExchange => {
  const replyBlocks = exchangeSource.reply.split("\n\n").map(replyBlockOf);
  const replyWordCount = replyBlocks.reduce((replyWordTotal, replyBlock) => replyWordTotal + wordCountOf(replyBlock), 0);
  return { ...exchangeSource, replyBlocks, replyWordCount };
};

const transcriptSource = transcript as McpDemoTranscriptSource;

export const mcpDemoTranscript: McpDemoTranscript = {
  assistantName: transcriptSource.assistantName,
  recordedOn: transcriptSource.recordedOn,
  exchanges: transcriptSource.exchanges.map(exchangeWithReplyBlocksOf),
};
