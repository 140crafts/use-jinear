"use client";

import { useEffect, useState } from "react";

const MAC_KEY_LABEL = "⌥";
const OTHER_KEY_LABEL = "Alt";

const ShortcutModifierKey = ({ className }: { className: string }) => {
  const [keyLabel, setKeyLabel] = useState(MAC_KEY_LABEL);

  useEffect(() => {
    const isMac = /Mac/.test(navigator.userAgent);
    setKeyLabel(isMac ? MAC_KEY_LABEL : OTHER_KEY_LABEL);
  }, []);

  return <kbd className={className}>{keyLabel}</kbd>;
};

export default ShortcutModifierKey;
