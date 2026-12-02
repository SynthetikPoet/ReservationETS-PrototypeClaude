import type { Metadata, Viewport } from "next";
import { Barlow, Barlow_Condensed } from "next/font/google";

import { AppHeader } from "@/components/AppHeader";
import { THEME_INIT_SCRIPT } from "@/components/ui/ThemeToggle";
import "./globals.css";

/** Barlow Condensed for building letters, big numbers and titles (DESIGN.md). */
const barlowCondensed = Barlow_Condensed({
    variable: "--font-barlow-condensed",
    subsets: ["latin"],
    weight: ["600", "700"],
    display: "swap",
});

/** Barlow for everything else. */
const barlow = Barlow({
    variable: "--font-barlow",
    subsets: ["latin"],
    weight: ["400", "500", "600"],
    display: "swap",
});

export const metadata: Metadata = {
    title: { default: "ReservationETS", template: "%s · ReservationETS" },
    description: "Achalandage des pavillons et des salles de l'ÉTS en temps réel, et réservation de salles.",
};

export const viewport: Viewport = {
    themeColor: [
        { media: "(prefers-color-scheme: light)", color: "#12202e" },
        { media: "(prefers-color-scheme: dark)", color: "#e8eef5" },
    ],
};

/**
 * Root layout: header with the live status, then the page.
 * @param props The page content.
 * @returns The HTML document.
 */
export default function RootLayout({ children }: LayoutProps<"/">) {
    return (
        <html
            lang="fr-CA"
            suppressHydrationWarning
            className={`${barlowCondensed.variable} ${barlow.variable} antialiased`}
        >
            <head>
                <script dangerouslySetInnerHTML={{ __html: THEME_INIT_SCRIPT }} />
            </head>
            <body className="min-h-dvh font-sans">
                <a
                    href="#contenu"
                    className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:bg-surface focus:px-4 focus:py-3"
                >
                    Aller au contenu
                </a>
                <AppHeader />
                <main id="contenu" className="mx-auto w-full max-w-6xl px-4 pt-4 pb-16 sm:px-6">
                    {children}
                </main>
            </body>
        </html>
    );
}
