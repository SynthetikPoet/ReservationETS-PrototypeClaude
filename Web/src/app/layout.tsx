import type { Metadata, Viewport } from "next";
import { Archivo } from "next/font/google";

import { AppHeader } from "@/components/AppHeader";
import "./globals.css";

/** One family at two widths: condensed for room numbers and figures, normal for reading. */
const archivo = Archivo({
    variable: "--font-archivo",
    subsets: ["latin"],
    axes: ["wdth"],
});

export const metadata: Metadata = {
    title: { default: "ReservationETS", template: "%s · ReservationETS" },
    description: "Achalandage des pavillons et des salles de l'ÉTS en temps réel, et réservation de salles.",
};

export const viewport: Viewport = {
    themeColor: "#1d2b36",
};

/**
 * Root layout: header with the live status, then the page.
 * @param props The page content.
 * @returns The HTML document.
 */
export default function RootLayout({ children }: LayoutProps<"/">) {
    return (
        <html lang="fr-CA" className={`${archivo.variable} antialiased`}>
            <body className="min-h-dvh">
                <a
                    href="#contenu"
                    className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:rounded-md focus:bg-surface focus:px-4 focus:py-3"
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
