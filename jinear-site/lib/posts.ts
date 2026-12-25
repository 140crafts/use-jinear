import { createCollection, type Entry, type EntryFrontmatter, type EntryMeta } from "./content";

// File-based blog: one Markdown/MDX file per post under content/blog/.

export interface PostFrontmatter extends EntryFrontmatter {
  /** Absolute URL of a 1200x630 image (or 2x): shown above the post title and used as the social card. */
  cover?: string;
  /** Absolute URL of an mp4 that plays once above the post title. It starts and ends on the picture in `cover`. */
  coverVideo?: string;
}
export type PostMeta = EntryMeta<PostFrontmatter>;
export type Post = Entry<PostFrontmatter>;

const posts = createCollection<PostFrontmatter>("blog");

export const getPostSlugs = posts.getSlugs;
export const getPost = posts.getEntry;
export const getAllPostsWithContent = posts.getAllWithContent;
export const getAllPosts = posts.getAll;
export const getPublishedSlugs = posts.getPublishedSlugs;
