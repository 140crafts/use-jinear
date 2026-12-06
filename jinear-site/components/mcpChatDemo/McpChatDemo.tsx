"use client";

import { type RefObject, useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { LuArrowUp, LuChevronDown } from "react-icons/lu";
import ProductImage from "@/components/productMedia/ProductImage";
import { BackChevron, ForwardChevron } from "@/components/sitePage/Chevrons";
import site from "@/components/sitePage/SitePage.module.scss";
import {
  type McpDemoExchange,
  type McpDemoReplyBlock,
  type McpDemoResult,
  type McpDemoToolCall,
  mcpDemoTranscript,
} from "@/lib/mcpDemo";
import { MCP_DOCS_URL } from "@/utils/constants";
import { COUNTDOWN_RING_CIRCUMFERENCE, COUNTDOWN_RING_RADIUS, type ChatReplayState, useChatReplay } from "./useChatReplay";
import { useKeepChatBottomInView } from "./useKeepChatBottomInView";
import styles from "./McpChatDemo.module.scss";

type DemoSlide = "chat" | "result";

const WAIT_SECONDS = 5;
const HOVER_SPEED_MULTIPLIER = 0.25;
const RESULT_IMAGE_SIZES = "(min-width: 760px) 680px, calc(100vw - 64px)";
const RESULT_SLIDE_DELAY_MILLISECONDS = 1500;
const SCROLL_POSITION_TOLERANCE_PIXELS = 2;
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

const scrollLeftOfSlide = (stage: HTMLDivElement, slide: DemoSlide) =>
  slide === "chat" ? 0 : stage.scrollWidth - stage.clientWidth;

const stageIsAtSlide = (stage: HTMLDivElement, slide: DemoSlide) =>
  Math.abs(stage.scrollLeft - scrollLeftOfSlide(stage, slide)) <= SCROLL_POSITION_TOLERANCE_PIXELS;

const nearestSlideOf = (stage: HTMLDivElement): DemoSlide =>
  stage.scrollLeft > scrollLeftOfSlide(stage, "result") / 2 ? "result" : "chat";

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
        {toolCallsAreRunning && shownToolCallCount === 0 && <ThinkingDots assistantName={assistantName} />}
        {runningToolCall && <RunningToolCall toolCall={runningToolCall} toolCallNumber={shownToolCallCount} />}
        {!toolCallsAreRunning && exchange.toolCalls.length > 0 && <UsedToolCalls toolCalls={exchange.toolCalls} />}
        {shownWordCount > 0 && <ReplyText replyBlocks={exchange.replyBlocks} shownWordCount={shownWordCount} />}
      </div>
    </div>
  );
};

interface ResultCardProps {
  result: McpDemoResult;
  assistantName: string;
  resultIsWritten: boolean;
  cardRef: RefObject<HTMLElement>;
  backToChatButtonRef: RefObject<HTMLButtonElement>;
  goBackToChat: () => void;
  replayConversationFromStart: () => void;
}

const ResultCard = ({
  result,
  assistantName,
  resultIsWritten,
  cardRef,
  backToChatButtonRef,
  goBackToChat,
  replayConversationFromStart,
}: ResultCardProps) => (
  <section
    ref={cardRef}
    className={resultIsWritten ? `${styles.resultCard} ${styles.writtenResultCard}` : styles.resultCard}
    aria-label={`The note that ${assistantName} wrote`}
  >
    <ProductImage
      imageName={result.imageName}
      phoneImageName={result.phoneImageName}
      alt={result.alt}
      sizes={RESULT_IMAGE_SIZES}
      zoomButtonClassName={styles.resultImage}
    />
    <div className={styles.resultBody}>
      <p className={styles.resultCaption}>
        <span className={styles.resultCaptionName}>Written by {assistantName}.</span> {result.alt}
      </p>
      <div className={`${styles.endRow} ${styles.resultEndRow}`}>
        <button ref={backToChatButtonRef} type="button" className={styles.textButton} onClick={goBackToChat}>
          <BackChevron />
          Back to the chat
        </button>
        <button type="button" className={styles.textButton} onClick={replayConversationFromStart}>
          Replay from the start
        </button>
      </div>
    </div>
  </section>
);

const McpChatDemo = ({ showConnectLink }: { showConnectLink: boolean }) => {
  const { assistantName, exchanges } = mcpDemoTranscript;
  const stageRef = useRef<HTMLDivElement>(null);
  const chatPanelRef = useRef<HTMLElement>(null);
  const resultCardRef = useRef<HTMLElement>(null);
  const seeTheNoteButtonRef = useRef<HTMLButtonElement>(null);
  const backToChatButtonRef = useRef<HTMLButtonElement>(null);
  const scrollTargetSlideRef = useRef<DemoSlide | null>(null);
  const focusTargetAfterSlideRef = useRef<HTMLElement | null>(null);
  const allExchangesWereShownAtOnceRef = useRef(false);
  const [visibleSlide, setVisibleSlide] = useState<DemoSlide>("chat");
  useKeepChatBottomInView(chatPanelRef);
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
    chatPanelRef,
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
  const transcriptResult = exchanges[resultExchangeIndex]?.result;
  const resultIsWritten = resultExchangeIndex >= 0 && completedExchangeCount > resultExchangeIndex;
  const stageIsLocked = !resultIsWritten && visibleSlide === "chat";

  const showSlide = useCallback((slide: DemoSlide) => {
    const stage = stageRef.current;
    if (!stage) {
      return;
    }
    if (stageIsAtSlide(stage, slide)) {
      scrollTargetSlideRef.current = null;
      setVisibleSlide(slide);
      return;
    }
    scrollTargetSlideRef.current = slide;
    const viewerPrefersReducedMotion = window.matchMedia(REDUCED_MOTION_QUERY).matches;
    stage.scrollTo({ left: scrollLeftOfSlide(stage, slide), behavior: viewerPrefersReducedMotion ? "auto" : "smooth" });
  }, []);

  useEffect(() => {
    if (!resultIsWritten || allExchangesWereShownAtOnceRef.current) {
      return;
    }
    const resultSlideTimeout = window.setTimeout(() => showSlide("result"), RESULT_SLIDE_DELAY_MILLISECONDS);
    return () => window.clearTimeout(resultSlideTimeout);
  }, [resultIsWritten, showSlide]);

  useEffect(() => {
    chatPanelRef.current?.toggleAttribute("inert", visibleSlide !== "chat");
    resultCardRef.current?.toggleAttribute("inert", visibleSlide !== "result");
    const focusTarget = focusTargetAfterSlideRef.current;
    focusTargetAfterSlideRef.current = null;
    focusTarget?.focus({ preventScroll: true });
  }, [visibleSlide]);

  const followStageScroll = () => {
    const stage = stageRef.current;
    if (!stage) {
      return;
    }
    const scrollTargetSlide = scrollTargetSlideRef.current;
    if (scrollTargetSlide !== null && !stageIsAtSlide(stage, scrollTargetSlide)) {
      return;
    }
    scrollTargetSlideRef.current = null;
    setVisibleSlide(nearestSlideOf(stage));
  };

  const stopFollowingScrollTarget = () => {
    scrollTargetSlideRef.current = null;
  };

  const openResultSlide = () => {
    focusTargetAfterSlideRef.current = backToChatButtonRef.current;
    showSlide("result");
  };

  const goBackToChat = () => {
    focusTargetAfterSlideRef.current = seeTheNoteButtonRef.current;
    showSlide("chat");
  };

  const showEveryExchange = () => {
    allExchangesWereShownAtOnceRef.current = true;
    showAllExchanges();
  };

  const replayConversationFromStart = () => {
    allExchangesWereShownAtOnceRef.current = false;
    showSlide("chat");
    replayFromStart();
  };

  return (
    <div className={styles.demo}>
      <div
        ref={stageRef}
        className={stageIsLocked ? `${styles.stage} ${styles.lockedStage}` : styles.stage}
        onScroll={followStageScroll}
        onPointerDown={stopFollowingScrollTarget}
        onTouchStart={stopFollowingScrollTarget}
        onWheel={stopFollowingScrollTarget}
      >
        <section ref={chatPanelRef} className={styles.chatPanel} aria-label={`A conversation with ${assistantName}`}>
          <div className={styles.chatHeader}>
            <span className={styles.chatTitle}>{assistantName}</span>
            <span>Jinear connected</span>
          </div>

          <div
            className={styles.conversation}
            aria-label="Conversation"
            aria-live="polite"
            aria-busy={exchangeIsInProgress}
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
                    <button type="button" className={styles.textButton} onClick={showEveryExchange}>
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
                <span className={styles.composerControls}>
                  {transcriptResult && (
                    <button
                      ref={seeTheNoteButtonRef}
                      type="button"
                      className={styles.textButton}
                      onClick={openResultSlide}
                    >
                      See the note
                      <ForwardChevron />
                    </button>
                  )}
                  <button type="button" className={styles.textButton} onClick={replayConversationFromStart}>
                    Replay from the start
                  </button>
                </span>
              </div>
            )}
          </div>
        </section>

        {transcriptResult && (
          <ResultCard
            result={transcriptResult}
            assistantName={assistantName}
            resultIsWritten={resultIsWritten}
            cardRef={resultCardRef}
            backToChatButtonRef={backToChatButtonRef}
            goBackToChat={goBackToChat}
            replayConversationFromStart={replayConversationFromStart}
          />
        )}
      </div>

      <div className={site.linkRow}>
        {showConnectLink && (
          <Link href="/mcp">
            Connect your assistant
            <ForwardChevron />
          </Link>
        )}
        <a href={MCP_DOCS_URL} target="_blank" rel="noreferrer">
          Read the MCP docs
          <ForwardChevron />
        </a>
      </div>
      <p className={styles.disclosure}>
        A real conversation with {assistantName} on the Brightwave demo workspace, edited for this page.
      </p>
    </div>
  );
};

export default McpChatDemo;
