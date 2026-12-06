import React from "react";
import BareNav, { type BareNavLink } from "@/components/homepage/bareNav/BareNav";
import BareFooter from "@/components/homepage/bareFooter/BareFooter";
import styles from "./SitePage.module.scss";

interface SitePageProps {
  activeNavLink?: BareNavLink;
  children: React.ReactNode;
}

const SitePage = ({ activeNavLink, children }: SitePageProps) => (
  <div className={styles.page}>
    <div className={styles.column}>
      <BareNav active={activeNavLink} />
      <main className={styles.main}>{children}</main>
      <BareFooter />
    </div>
  </div>
);

export default SitePage;
