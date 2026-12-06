import { type RefObject, useEffect } from "react";

const CHAT_BOTTOM_MARGIN_PIXELS = 24;

const scrollPageToKeepChatBottomInView = (chatBottom: number, chatGrowth: number) => {
  const viewportHeight = window.innerHeight;
  const chatBottomBeforeGrowth = chatBottom - chatGrowth;
  const chatBottomWasVisible = chatBottomBeforeGrowth > 0 && chatBottomBeforeGrowth <= viewportHeight;
  const lowestChatBottom = viewportHeight - CHAT_BOTTOM_MARGIN_PIXELS;
  if (!chatBottomWasVisible || chatBottom <= lowestChatBottom) {
    return;
  }
  window.scrollBy({ top: chatBottom - lowestChatBottom, behavior: "instant" });
};

export const useKeepChatBottomInView = (chatPanelRef: RefObject<HTMLElement>) => {
  useEffect(() => {
    const chatPanel = chatPanelRef.current;
    if (!chatPanel || typeof ResizeObserver === "undefined") {
      return;
    }
    let previousChatHeight = chatPanel.offsetHeight;
    const chatResizeObserver = new ResizeObserver(() => {
      const chatHeight = chatPanel.offsetHeight;
      const chatGrowth = chatHeight - previousChatHeight;
      previousChatHeight = chatHeight;
      if (chatGrowth > 0) {
        scrollPageToKeepChatBottomInView(chatPanel.getBoundingClientRect().bottom, chatGrowth);
      }
    });
    chatResizeObserver.observe(chatPanel);
    return () => chatResizeObserver.disconnect();
  }, [chatPanelRef]);
};
