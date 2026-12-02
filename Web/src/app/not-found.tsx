import Link from "next/link";

/**
 * Shown for an unknown building, floor or room.
 * @returns The page.
 */
export default function NotFound() {
    return (
        <div className="flex flex-col items-start gap-3 py-10">
            <h1 className="text-3xl font-extrabold tracking-tight">Cette page n&apos;existe pas</h1>
            <p className="text-muted">
                Le pavillon, l&apos;étage ou la salle demandé est introuvable. Cherchez la salle depuis l&apos;accueil,
                par exemple « B-2504 » ou « 2504 ».
            </p>
            <Link
                href="/"
                className="min-h-11 rounded-tile bg-brand px-4 py-2.5 font-bold text-paper hover:opacity-90"
            >
                Retour à l&apos;accueil
            </Link>
        </div>
    );
}
