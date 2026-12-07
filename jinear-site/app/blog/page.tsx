import { Metadata } from "next";
import SitePage from "@/components/sitePage/SitePage";
import site from "@/components/sitePage/SitePage.module.scss";
import PostCard from "@/components/blog/postCard/PostCard";
import { SITE_URL } from "@/utils/constants";
import { buildMetadata } from "@/utils/seo";
import { getAllPosts } from "@/lib/posts";

export const metadata: Metadata = buildMetadata({
  title: "Blog: Open-Source & Self-Hosting Development Notes",
  description:
    "Changelogs, build notes and the occasional opinion on self-hosted task management, open source, and building Jinear. New posts as features ship.",
  path: "/blog/",
  ogTitle: "Jinear Blog",
  ogDescription:
    "Changelogs, build notes and the occasional opinion on self-hosted task management, open source, and building Jinear.",
});

const BlogIndexPage = () => {
  const posts = getAllPosts();

  const blogJsonLd = {
    "@context": "https://schema.org",
    "@type": "Blog",
    name: "Jinear Blog",
    url: `${SITE_URL}/blog/`,
    blogPost: posts.map((post) => ({
      "@type": "BlogPosting",
      headline: post.title,
      description: post.description,
      datePublished: post.pubDate,
      url: `${SITE_URL}/blog/${post.slug}/`,
    })),
  };

  return (
    <>
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(blogJsonLd) }} />
      <SitePage activeNavLink="blog">
        <h1 className={site.pageTitle}>Notes from the workshop.</h1>
        <p className={site.lede}>Changelogs, build notes and the occasional opinion by me.</p>
        <ul className={`${site.entryList} ${site.pageBody}`}>
          {posts.map((post) => (
            <PostCard key={post.slug} post={post} titleLevel="h2" />
          ))}
        </ul>
      </SitePage>
    </>
  );
};

export default BlogIndexPage;
