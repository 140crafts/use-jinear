import { type RefObject, useEffect, useRef, useState } from "react";

export type ChatReplayPhase = "idle" | "counting" | "thinking" | "streaming";

export interface ChatReplayState {
  completedExchangeCount: number;
  phase: ChatReplayPhase;
  shownToolCallCount: number;
  shownWordCount: number;
  autoSendIsOn: boolean;
}

export interface ChatReplayExchangeLength {
  toolCallCount: number;
  replyWordCount: number;
}

interface ChatReplayOptions {
  chatPanelRef: RefObject<HTMLElement>;
  exchangeLengths: ChatReplayExchangeLength[];
  waitSeconds: number;
  hoverSpeedMultiplier: number;
}

export const COUNTDOWN_RING_RADIUS = 19;
export const COUNTDOWN_RING_CIRCUMFERENCE = 2 * Math.PI * COUNTDOWN_RING_RADIUS;

const THINKING_MILLISECONDS = 750;
const TOOL_CALL_MILLISECONDS = 380;
const WORDS_PER_STREAM_STEP = 2;
const STREAM_STEP_MILLISECONDS = 55;
const MAIN_VIEW_ROOT_MARGIN = "0px 0px -35% 0px";
const MAIN_VIEW_SHARE_TO_START_COUNTDOWN = 0.9;
const VISIBILITY_THRESHOLD_STEP_COUNT = 20;
const VISIBILITY_THRESHOLDS = Array.from(
  { length: VISIBILITY_THRESHOLD_STEP_COUNT + 1 },
  (_, step) => step / VISIBILITY_THRESHOLD_STEP_COUNT,
);
const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

const INITIAL_REPLAY_STATE: ChatReplayState = {
  completedExchangeCount: 0,
  phase: "idle",
  shownToolCallCount: 0,
  shownWordCount: 0,
  autoSendIsOn: true,
};

const isMainlyInMainView = ({ isIntersecting, boundingClientRect, intersectionRect, rootBounds }: IntersectionObserverEntry) => {
  const mainViewHeight = rootBounds?.height ?? window.innerHeight;
  const heightThatCanBeInMainView = Math.min(boundingClientRect.height, mainViewHeight);
  return isIntersecting && intersectionRect.height >= heightThatCanBeInMainView * MAIN_VIEW_SHARE_TO_START_COUNTDOWN;
};

export const useChatReplay = ({ chatPanelRef, exchangeLengths, waitSeconds, hoverSpeedMultiplier }: ChatReplayOptions) => {
  const [replayState, setReplayState] = useState(INITIAL_REPLAY_STATE);
  const replayStateRef = useRef(INITIAL_REPLAY_STATE);
  const sendBoxRef = useRef<HTMLButtonElement>(null);
  const countdownProgressCircleRef = useRef<SVGCircleElement>(null);
  const sendBoxIsHoveredRef = useRef(false);
  const countdownFrameRef = useRef<number | null>(null);
  const stepTimeoutRef = useRef<number | null>(null);
  const streamIntervalRef = useRef<number | null>(null);
  const firstCountdownObserverRef = useRef<IntersectionObserver | null>(null);

  const updateReplayState = (replayStateChange: Partial<ChatReplayState>) => {
    replayStateRef.current = { ...replayStateRef.current, ...replayStateChange };
    setReplayState(replayStateRef.current);
  };

  const allExchangesAreCompleted = () => replayStateRef.current.completedExchangeCount >= exchangeLengths.length;

  const drawCountdownProgress = (progressShare: number) => {
    const strokeDashoffset = COUNTDOWN_RING_CIRCUMFERENCE * (1 - progressShare);
    countdownProgressCircleRef.current?.style.setProperty("stroke-dashoffset", String(strokeDashoffset));
  };

  const stopCountdown = () => {
    if (countdownFrameRef.current !== null) {
      cancelAnimationFrame(countdownFrameRef.current);
      countdownFrameRef.current = null;
    }
    drawCountdownProgress(0);
  };

  const stopAllTimers = () => {
    stopCountdown();
    if (stepTimeoutRef.current !== null) {
      window.clearTimeout(stepTimeoutRef.current);
      stepTimeoutRef.current = null;
    }
    if (streamIntervalRef.current !== null) {
      window.clearInterval(streamIntervalRef.current);
      streamIntervalRef.current = null;
    }
    firstCountdownObserverRef.current?.disconnect();
    firstCountdownObserverRef.current = null;
  };

  const startCountdown = () => {
    stopCountdown();
    if (allExchangesAreCompleted()) {
      updateReplayState({ phase: "idle" });
      return;
    }
    updateReplayState({ phase: "counting" });
    let progressShare = 0;
    let previousFrameTime: number | null = null;
    const advanceCountdown = (frameTime: number) => {
      const elapsedMilliseconds = frameTime - (previousFrameTime ?? frameTime);
      previousFrameTime = frameTime;
      const speedMultiplier = sendBoxIsHoveredRef.current ? hoverSpeedMultiplier : 1;
      progressShare += (elapsedMilliseconds / (waitSeconds * 1000)) * speedMultiplier;
      if (progressShare >= 1) {
        countdownFrameRef.current = null;
        sendNextMessage();
        return;
      }
      drawCountdownProgress(progressShare);
      countdownFrameRef.current = requestAnimationFrame(advanceCountdown);
    };
    countdownFrameRef.current = requestAnimationFrame(advanceCountdown);
  };

  const finishExchange = () => {
    updateReplayState({
      completedExchangeCount: replayStateRef.current.completedExchangeCount + 1,
      phase: "idle",
      shownToolCallCount: 0,
      shownWordCount: 0,
    });
    if (replayStateRef.current.autoSendIsOn && !allExchangesAreCompleted()) {
      startCountdown();
    }
  };

  const streamReply = () => {
    const replyWordCount = exchangeLengths[replayStateRef.current.completedExchangeCount].replyWordCount;
    updateReplayState({ phase: "streaming", shownWordCount: 0 });
    streamIntervalRef.current = window.setInterval(() => {
      const shownWordCount = Math.min(replyWordCount, replayStateRef.current.shownWordCount + WORDS_PER_STREAM_STEP);
      updateReplayState({ shownWordCount });
      if (shownWordCount < replyWordCount) {
        return;
      }
      if (streamIntervalRef.current !== null) {
        window.clearInterval(streamIntervalRef.current);
        streamIntervalRef.current = null;
      }
      finishExchange();
    }, STREAM_STEP_MILLISECONDS);
  };

  const showNextToolCall = () => {
    const toolCallCount = exchangeLengths[replayStateRef.current.completedExchangeCount].toolCallCount;
    const shownToolCallCount = replayStateRef.current.shownToolCallCount + 1;
    updateReplayState({ shownToolCallCount });
    const nextStep = shownToolCallCount < toolCallCount ? showNextToolCall : streamReply;
    stepTimeoutRef.current = window.setTimeout(nextStep, TOOL_CALL_MILLISECONDS);
  };

  const sendNextMessage = () => {
    const { phase, completedExchangeCount } = replayStateRef.current;
    if ((phase !== "idle" && phase !== "counting") || allExchangesAreCompleted()) {
      return;
    }
    stopCountdown();
    firstCountdownObserverRef.current?.disconnect();
    firstCountdownObserverRef.current = null;
    sendBoxIsHoveredRef.current = false;
    if (window.matchMedia(REDUCED_MOTION_QUERY).matches) {
      finishExchange();
      return;
    }
    updateReplayState({ phase: "thinking", shownToolCallCount: 0, shownWordCount: 0 });
    const nextStep = exchangeLengths[completedExchangeCount].toolCallCount > 0 ? showNextToolCall : streamReply;
    stepTimeoutRef.current = window.setTimeout(nextStep, THINKING_MILLISECONDS);
  };

  const toggleAutoSend = () => {
    const autoSendIsOn = !replayStateRef.current.autoSendIsOn;
    updateReplayState({ autoSendIsOn });
    const { phase } = replayStateRef.current;
    if (phase !== "idle" && phase !== "counting") {
      return;
    }
    if (autoSendIsOn) {
      startCountdown();
      return;
    }
    stopCountdown();
    updateReplayState({ phase: "idle" });
  };

  const showAllExchanges = () => {
    stopAllTimers();
    updateReplayState({
      completedExchangeCount: exchangeLengths.length,
      phase: "idle",
      shownToolCallCount: 0,
      shownWordCount: 0,
    });
  };

  const replayFromStart = () => {
    stopAllTimers();
    updateReplayState({ completedExchangeCount: 0, phase: "idle", shownToolCallCount: 0, shownWordCount: 0 });
    if (replayStateRef.current.autoSendIsOn) {
      startCountdown();
    }
  };

  const markSendBoxHovered = () => {
    sendBoxIsHoveredRef.current = true;
  };

  const markSendBoxNotHovered = () => {
    sendBoxIsHoveredRef.current = false;
  };

  useEffect(() => {
    const chatPanel = chatPanelRef.current;
    if (!chatPanel) {
      return stopAllTimers;
    }
    if (typeof IntersectionObserver === "undefined") {
      startCountdown();
      return stopAllTimers;
    }
    const firstCountdownObserver = new IntersectionObserver(
      ([chatPanelEntry]) => {
        if (!isMainlyInMainView(chatPanelEntry)) {
          return;
        }
        firstCountdownObserver.disconnect();
        firstCountdownObserverRef.current = null;
        const { autoSendIsOn, phase } = replayStateRef.current;
        if (autoSendIsOn && phase === "idle") {
          startCountdown();
        }
      },
      { rootMargin: MAIN_VIEW_ROOT_MARGIN, threshold: VISIBILITY_THRESHOLDS },
    );
    firstCountdownObserverRef.current = firstCountdownObserver;
    firstCountdownObserver.observe(chatPanel);
    return stopAllTimers;
    // The timers read the replay state through refs, so the first render's functions stay correct.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return {
    replayState,
    sendBoxRef,
    countdownProgressCircleRef,
    sendNextMessage,
    toggleAutoSend,
    showAllExchanges,
    replayFromStart,
    markSendBoxHovered,
    markSendBoxNotHovered,
  };
};
