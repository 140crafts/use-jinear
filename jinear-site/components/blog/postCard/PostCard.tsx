import Link from "next/link";
import type { PostMeta } from "@/lib/posts";
import site from "@/components/sitePage/SitePage.module.scss";

const SENTENCE_END_PATTERN = /(?<=[.!?])\s+/;

const formatDate = (isoDate: string) =>
  new Date(isoDate).toLocaleDateString("en-US", { year: "numeric", month: "short", day: "numeric" });

const capitalized = (word: string) => `${word.charAt(0).toUpperCase()}${word.slice(1)}`;

const leadingSentencesOf = (text: string, sentenceCount: number) =>
  text.split(SENTENCE_END_PATTERN).slice(0, sentenceCount).join(" ");

interface PostCardProps {
  post: PostMeta;
  titleLevel: "h2" | "h3";
  excerptSentenceCount?: number;
}

const PostCard = ({ post, titleLevel: TitleTag, excerptSentenceCount }: PostCardProps) => {
  const firstTag = post.tags?.[0];
  const excerpt = excerptSentenceCount ? leadingSentencesOf(post.description, excerptSentenceCount) : post.description;
  return (
    <li className={site.entry}>
      <p className={site.meta}>
        {firstTag && `${capitalized(firstTag)} · `}
        <time dateTime={post.pubDate}>{formatDate(post.pubDate)}</time>
      </p>
      <TitleTag className={site.entryTitle}>
        <Link href={`/blog/${post.slug}`}>{post.title}</Link>
      </TitleTag>
      <p className={site.entryText}>{excerpt}</p>
    </li>
  );
};

export default PostCard;
