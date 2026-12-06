import AskAiLinks from "./AskAiLinks";
import styles from "./AskAiLine.module.scss";

const AskAiLine = ({ className }: { className?: string }) => (
  <p className={className ? `${styles.line} ${className}` : styles.line}>
    <span>Ask an AI about Jinear:</span>
    <AskAiLinks showsForwardChevrons={true} />
  </p>
);

export default AskAiLine;
