"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { LuArrowUp, LuCheck, LuChevronDown, LuChevronLeft, LuChevronRight } from "react-icons/lu";
import ProductImage from "@/components/productMedia/ProductImage";
import {
  type McpDemoExchange,
  type McpDemoReplyBlock,
  type McpDemoResult,
  type McpDemoToolCall,
  mcpDemoTranscript,
} from "@/lib/mcpDemo";
import { MCP_DOCS_URL } from "@/utils/constants";
import { COUNTDOWN_RING_CIRCUMFERENCE, COUNTDOWN_RING_RADIUS, type ChatReplayState, useChatReplay } from "./useChatReplay";
import styles from "./McpChatDemo.module.scss";

const WAIT_SECONDS = 5;
const HOVER_SPEED_MULTIPLIER = 0.25;
const CONVERSATION_END_TOLERANCE_PIXELS = 40;
const RESULT_IMAGE_SIZES = "(min-width: 901px) 860px, calc(100vw - 48px)";
const RESULT_SCROLL_EDGE_TOLERANCE_PIXELS = 4;
const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

interface ExchangeProgress {
  shownToolCallCount: number;
  toolCallsAreRunning: boolean;
  shownWordCount: number;
}

const exchangeProgressOf = (
  exchange: McpDemoExchange,
  exchangeIndex: number,
  replayState: ChatReplayState,
): ExchangeProgress => {
  if (exchangeIndex < replayState.completedExchangeCount) {
    return {
      shownToolCallCount: exchange.toolCalls.length,
      toolCallsAreRunning: false,
      shownWordCount: exchange.replyWordCount,
    };
  }
  if (replayState.phase === "thinking") {
    return { shownToolCallCount: replayState.shownToolCallCount, toolCallsAreRunning: true, shownWordCount: 0 };
  }
  return {
    shownToolCallCount: exchange.toolCalls.length,
    toolCallsAreRunning: false,
    shownWordCount: replayState.shownWordCount,
  };
};

const WindowDots = () => (
  <span className={styles.windowDots} aria-hidden="true">
    <i></i>
    <i></i>
    <i></i>
  </span>
);

const ThinkingDots = ({ assistantName }: { assistantName: string }) => (
  <span className={styles.thinkingDots} role="img" aria-label={`${assistantName} is replying`}>
    <i></i>
    <i></i>
    <i></i>
  </span>
);

const RunningToolCall = ({ toolCall, toolCallNumber }: { toolCall: McpDemoToolCall; toolCallNumber: number }) => (
  <p className={styles.runningToolCall}>
    <span className={styles.runningToolCallPulse} aria-hidden="true"></span>
    <span className={styles.runningToolCallSource}>Jinear</span>
    <span key={toolCallNumber} className={`${styles.runningToolCallDetail} ${styles.fadeUp}`}>
      <code>{toolCall.toolName}</code>
      <span className={styles.toolCallSummary}>{toolCall.summary}</span>
    </span>
  </p>
);

const UsedToolCalls = ({ toolCalls }: { toolCalls: McpDemoToolCall[] }) => {
  const [toolCallListIsOpen, setToolCallListIsOpen] = useState(false);
  const toolCallNoun = toolCalls.length === 1 ? "tool" : "tools";
  return (
    <div className={styles.usedToolCalls}>
      <button
        type="button"
        className={styles.usedToolCallsToggle}
        aria-expanded={toolCallListIsOpen}
        onClick={() => setToolCallListIsOpen((listIsOpen) => !listIsOpen)}
      >
        <LuCheck className={styles.toolCallDoneIcon} aria-hidden="true" />
        Used {toolCalls.length} Jinear {toolCallNoun}
        <LuChevronDown
          className={toolCallListIsOpen ? styles.usedToolCallsChevronOpen : styles.usedToolCallsChevron}
          aria-hidden="true"
        />
      </button>
      {toolCallListIsOpen && (
        <ol className={`${styles.toolCallList} ${styles.fadeUp}`}>
          {toolCalls.map((toolCall, toolCallIndex) => (
            <li key={`${toolCall.toolName}-${toolCallIndex}`}>
              <code>{toolCall.toolName}</code>
              <span className={styles.toolCallSummary}>{toolCall.summary}</span>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
};

const ReplyText = ({ replyBlocks, shownWordCount }: { replyBlocks: McpDemoReplyBlock[]; shownWordCount: number }) => {
  let wordsLeftToShow = shownWordCount;
  const shownWordsOf = (words: string[]) => {
    const shownWords = words.slice(0, Math.max(0, wordsLeftToShow));
    wordsLeftToShow -= words.length;
    return shownWords.join(" ");
  };
  return (
    <div className={styles.replyText}>
      {replyBlocks.map((replyBlock, replyBlockIndex) => {
        if (wordsLeftToShow <= 0) {
          return null;
        }
        if (replyBlock.kind === "paragraph") {
          return <p key={replyBlockIndex}>{shownWordsOf(replyBlock.words)}</p>;
        }
        const shownItems = replyBlock.itemWords.map(shownWordsOf).filter((shownItem) => shownItem.length > 0);
        return (
          <ul key={replyBlockIndex}>
            {shownItems.map((shownItem, itemIndex) => (
              <li key={itemIndex}>{shownItem}</li>
            ))}
          </ul>
        );
      })}
    </div>
  );
};

interface ExchangeProps {
  exchange: McpDemoExchange;
  exchangeProgress: ExchangeProgress;
  assistantName: string;
}

const Exchange = ({ exchange, exchangeProgress, assistantName }: ExchangeProps) => {
  const { shownToolCallCount, toolCallsAreRunning, shownWordCount } = exchangeProgress;
  const runningToolCall = toolCallsAreRunning && shownToolCallCount > 0 ? exchange.toolCalls[shownToolCallCount - 1] : null;
  return (
    <div className={styles.exchange}>
      <p className={`${styles.userMessage} ${styles.fadeUp}`}>{exchange.message}</p>
      <div className={`${styles.assistantReply} ${styles.fadeUp}`}>
        <span className={styles.assistantLabel}>{assistantName}</span>
        {toolCallsAreRunning && shownToolCallCount === 0 && <ThinkingDots assistantName={assistantName} />}
        {runningToolCall && <RunningToolCall toolCall={runningToolCall} toolCallNumber={shownToolCallCount} />}
        {!toolCallsAreRunning && exchange.toolCalls.length > 0 && <UsedToolCalls toolCalls={exchange.toolCalls} />}
        {shownWordCount > 0 && <ReplyText replyBlocks={exchange.replyBlocks} shownWordCount={shownWordCount} />}
      </div>
    </div>
  );
};

type ResultScrollDirection = "back" | "forward";

const ResultWindow = ({ result, assistantName }: { result: McpDemoResult; assistantName: string }) => {
  const resultScrollerRef = useRef<HTMLDivElement>(null);
  const [resultScrollEdges, setResultScrollEdges] = useState({ canScrollBack: false, canScrollForward: false });

  const updateResultScrollEdges = useCallback(() => {
    const resultScroller = resultScrollerRef.current;
    if (!resultScroller) {
      return;
    }
    const maximumScrollLeft = resultScroller.scrollWidth - resultScroller.clientWidth;
    setResultScrollEdges({
      canScrollBack: resultScroller.scrollLeft > RESULT_SCROLL_EDGE_TOLERANCE_PIXELS,
      canScrollForward: resultScroller.scrollLeft < maximumScrollLeft - RESULT_SCROLL_EDGE_TOLERANCE_PIXELS,
    });
  }, []);

  useEffect(() => {
    const resultScroller = resultScrollerRef.current;
    if (!resultScroller) {
      return;
    }
    updateResultScrollEdges();
    const resultScrollerResizeObserver = new ResizeObserver(updateResultScrollEdges);
    resultScrollerResizeObserver.observe(resultScroller);
    return () => resultScrollerResizeObserver.disconnect();
  }, [updateResultScrollEdges]);

  const scrollResult = (resultScrollDirection: ResultScrollDirection) => {
    const resultScroller = resultScrollerRef.current;
    if (!resultScroller) {
      return;
    }
    const directionSign = resultScrollDirection === "forward" ? 1 : -1;
    const viewerPrefersReducedMotion = window.matchMedia(REDUCED_MOTION_QUERY).matches;
    resultScroller.scrollBy({
      left: directionSign * resultScroller.clientWidth,
      behavior: viewerPrefersReducedMotion ? "auto" : "smooth",
    });
  };

  return (
    <figure className={styles.result}>
      <div ref={resultScrollerRef} className={styles.resultScroller} onScroll={updateResultScrollEdges}>
        <div className={styles.resultTrack}>
          <span className={`${styles.snapPoint} ${styles.snapPointStart}`} aria-hidden="true"></span>
          <span className={`${styles.snapPoint} ${styles.snapPointCenter}`} aria-hidden="true"></span>
          <span className={`${styles.snapPoint} ${styles.snapPointEnd}`} aria-hidden="true"></span>
          <div className={styles.resultWindow}>
            <div className={styles.windowBar}>
              <WindowDots />
              <span className={styles.resultUrl}>app.jinear.co / brightwave / {result.appPath}</span>
              <span className={styles.windowLabel}>
                <span className={styles.windowLabelDot} aria-hidden="true"></span>
                Written by {assistantName}
              </span>
            </div>
            <ProductImage
              imageName={result.imageName}
              alt={result.alt}
              sizes={RESULT_IMAGE_SIZES}
              zoomButtonClassName={styles.resultImageButton}
            />
          </div>
        </div>
      </div>
      {resultScrollEdges.canScrollBack && (
        <button
          type="button"
          className={`${styles.resultScrollButton} ${styles.resultScrollButtonBack}`}
          aria-label="Show the left side of the note"
          onClick={() => scrollResult("back")}
        >
          <LuChevronLeft />
        </button>
      )}
      {resultScrollEdges.canScrollForward && (
        <button
          type="button"
          className={`${styles.resultScrollButton} ${styles.resultScrollButtonForward}`}
          aria-label="Show the right side of the note"
          onClick={() => scrollResult("forward")}
        >
          <LuChevronRight />
        </button>
      )}
    </figure>
  );
};

const McpChatDemo = ({ showConnectLink }: { showConnectLink: boolean }) => {
  const { assistantName, exchanges } = mcpDemoTranscript;
  const conversationRef = useRef<HTMLDivElement>(null);
  const conversationIsScrolledToEndRef = useRef(true);
  const {
    replayState,
    sendBoxRef,
    countdownProgressCircleRef,
    sendNextMessage,
    toggleAutoSend,
    showAllExchanges,
    replayFromStart,
    markSendBoxHovered,
    markSendBoxNotHovered,
  } = useChatReplay({
    exchangeLengths: exchanges.map((exchange) => ({
      toolCallCount: exchange.toolCalls.length,
      replyWordCount: exchange.replyWordCount,
    })),
    waitSeconds: WAIT_SECONDS,
    hoverSpeedMultiplier: HOVER_SPEED_MULTIPLIER,
  });
  const { completedExchangeCount, phase, autoSendIsOn } = replayState;
  const exchangeIsInProgress = phase === "thinking" || phase === "streaming";
  const visibleExchangeCount = completedExchangeCount + (exchangeIsInProgress ? 1 : 0);
  const nextExchange = !exchangeIsInProgress ? exchanges[completedExchangeCount] : undefined;
  const allExchangesAreCompleted = completedExchangeCount >= exchanges.length;
  const resultExchangeIndex = exchanges.findIndex((exchange) => exchange.result !== undefined);
  const shownResult =
    resultExchangeIndex >= 0 && completedExchangeCount > resultExchangeIndex ? exchanges[resultExchangeIndex].result : undefined;

  useEffect(() => {
    const conversation = conversationRef.current;
    if (conversation && conversationIsScrolledToEndRef.current) {
      conversation.scrollTop = conversation.scrollHeight;
    }
  }, [replayState]);

  const rememberConversationScrollPosition = () => {
    const conversation = conversationRef.current;
    if (!conversation) {
      return;
    }
    const distanceToEnd = conversation.scrollHeight - conversation.scrollTop - conversation.clientHeight;
    conversationIsScrolledToEndRef.current = distanceToEnd < CONVERSATION_END_TOLERANCE_PIXELS;
  };

  const replayConversationFromStart = () => {
    conversationIsScrolledToEndRef.current = true;
    replayFromStart();
  };

  return (
    <div className={styles.demo}>
      <div className={shownResult ? `${styles.stage} ${styles.stageWithResult}` : styles.stage}>
        <section className={`${styles.window} ${styles.chatWindow}`} aria-label={`A conversation with ${assistantName}`}>
          <div className={styles.windowBar}>
            <WindowDots />
            <span className={styles.chatTitle}>{assistantName}</span>
            <span className={styles.windowLabel}>
              <span className={styles.windowLabelDot} aria-hidden="true"></span>
              Jinear connected
            </span>
          </div>

          <div
            ref={conversationRef}
            className={styles.conversation}
            aria-label="Conversation"
            aria-live="polite"
            aria-busy={exchangeIsInProgress}
            onScroll={rememberConversationScrollPosition}
          >
            {visibleExchangeCount === 0 && (
              <p className={styles.emptyConversation}>Ask {assistantName} about the Brightwave workspace.</p>
            )}
            {exchanges.slice(0, visibleExchangeCount).map((exchange, exchangeIndex) => (
              <Exchange
                key={exchangeIndex}
                exchange={exchange}
                exchangeProgress={exchangeProgressOf(exchange, exchangeIndex, replayState)}
                assistantName={assistantName}
              />
            ))}
          </div>

          <div className={styles.composer}>
            {nextExchange && (
              <>
                <button
                  ref={sendBoxRef}
                  type="button"
                  className={styles.sendBox}
                  aria-label={`Send my next message: ${nextExchange.message}`}
                  onClick={sendNextMessage}
                  onMouseEnter={markSendBoxHovered}
                  onMouseLeave={markSendBoxNotHovered}
                  onFocus={markSendBoxHovered}
                  onBlur={markSendBoxNotHovered}
                >
                  <span className={styles.sendBoxText}>{nextExchange.message}</span>
                  <span className={styles.sendControl} aria-hidden="true">
                    <svg className={styles.countdownRing} viewBox="0 0 44 44" width="44" height="44">
                      <circle className={styles.countdownTrack} cx="22" cy="22" r={COUNTDOWN_RING_RADIUS} />
                      <circle
                        ref={countdownProgressCircleRef}
                        className={styles.countdownProgress}
                        cx="22"
                        cy="22"
                        r={COUNTDOWN_RING_RADIUS}
                        strokeDasharray={COUNTDOWN_RING_CIRCUMFERENCE}
                        strokeDashoffset={COUNTDOWN_RING_CIRCUMFERENCE}
                      />
                    </svg>
                    <span className={styles.sendButton}>
                      <LuArrowUp />
                    </span>
                  </span>
                </button>
                <div className={styles.composerMeta}>
                  <span>
                    Message {completedExchangeCount + 1} of {exchanges.length} ·{" "}
                    {autoSendIsOn ? (
                      <>
                        sends when the circle closes<span className={styles.hoverHint}>, slower while you hover</span>
                      </>
                    ) : (
                      "tap to send"
                    )}
                  </span>
                  <span className={styles.composerControls}>
                    <button type="button" className={styles.textButton} onClick={toggleAutoSend}>
                      {autoSendIsOn ? "Pause" : "Resume"}
                    </button>
                    <button type="button" className={styles.textButton} onClick={showAllExchanges}>
                      Show all
                    </button>
                  </span>
                </div>
              </>
            )}
            {exchangeIsInProgress && (
              <>
                <div className={`${styles.sendBox} ${styles.sendBoxWaiting}`} aria-hidden="true">
                  <span className={styles.sendBoxText}>{assistantName} is working in Jinear</span>
                  <span className={styles.sendControl}>
                    <span className={styles.sendButton}>
                      <LuArrowUp />
                    </span>
                  </span>
                </div>
                <div className={styles.composerMeta}>
                  <span>
                    Message {completedExchangeCount + 1} of {exchanges.length}
                  </span>
                </div>
              </>
            )}
            {allExchangesAreCompleted && (
              <div className={styles.endRow}>
                <span>End of conversation</span>
                <button type="button" className={styles.textButton} onClick={replayConversationFromStart}>
                  Replay from the start
                </button>
              </div>
            )}
          </div>
        </section>

        {shownResult && <ResultWindow result={shownResult} assistantName={assistantName} />}
      </div>

      <p className={styles.actions}>
        {showConnectLink && (
          <Link className={styles.link} href="/mcp">
            Connect your assistant
          </Link>
        )}
        <a className={styles.link} href={MCP_DOCS_URL} target="_blank" rel="noreferrer">
          Read the MCP docs
        </a>
        <span className={styles.disclosure}>
          A real conversation with {assistantName} on the Brightwave demo workspace, edited for this page.
        </span>
      </p>
    </div>
  );
};

export default McpChatDemo;
