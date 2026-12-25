import { readFileSync } from "fs";
import path from "path";
import { ImageResponse } from "next/og";
import { getComparison, getPublishedComparisonSlugs } from "@/lib/comparisons";

// Emitted as /compare/<slug>/og.png at `next build`: the social card for that comparison.
export const dynamic = "force-static";
export const dynamicParams = false;

const OG_SIZE = { width: 1200, height: 630 };

export function generateStaticParams() {
  return getPublishedComparisonSlugs().map((slug) => ({ slug }));
}

const PRODUCT_PICTURE_SIZE = { width: 1080, height: 380 };
const HEADLINE_FONT_SIZE = 104;
const HEADLINE_WITHOUT_SUBTITLE_FONT_SIZE = 73;

const assetOf = (fileName: string) => readFileSync(path.join(process.cwd(), "assets", fileName));

const productPictureDataUrl = () => `data:image/png;base64,${assetOf("og-product.png").toString("base64")}`;

export function GET(_request: Request, { params }: { params: { slug: string } }) {
  const comparison = getComparison(params.slug);
  const [headline, subtitle] = (comparison?.title ?? "Jinear compared").split(/:\s*/);
  const headlineFontSize = subtitle ? HEADLINE_FONT_SIZE : HEADLINE_WITHOUT_SUBTITLE_FONT_SIZE;

  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
          flexDirection: "column",
          padding: "48px 60px 0",
          overflow: "hidden",
          background: "#ffffff",
          color: "#1d1d1f",
          fontFamily: "Inter",
        }}
      >
        <div style={{ display: "flex", flexShrink: 0, fontSize: 26, fontWeight: 600, letterSpacing: "0.24em" }}>
          JINEAR<span style={{ color: "#c2561a" }}>.</span>
        </div>
        <div
          style={{
            flexShrink: 0,
            marginTop: 26,
            fontSize: headlineFontSize,
            fontWeight: 600,
            lineHeight: 1.08,
            letterSpacing: "-0.045em",
          }}
        >
          {headline}
        </div>
        {subtitle ? (
          <div style={{ flexShrink: 0, marginTop: 18, fontSize: 40, color: "#6e6e73", letterSpacing: "-0.025em" }}>
            {subtitle}
          </div>
        ) : null}
        <img
          src={productPictureDataUrl()}
          alt=""
          {...PRODUCT_PICTURE_SIZE}
          style={{ marginTop: 32, flexShrink: 0, border: "1px solid #d2d2d7", borderRadius: 18 }}
        />
      </div>
    ),
    {
      ...OG_SIZE,
      fonts: [
        { name: "Inter", data: assetOf("fonts/Inter-400.ttf"), weight: 400, style: "normal" },
        { name: "Inter", data: assetOf("fonts/Inter-600.ttf"), weight: 600, style: "normal" },
      ],
    }
  );
}
