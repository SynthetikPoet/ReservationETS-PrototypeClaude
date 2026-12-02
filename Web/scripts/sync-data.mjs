// Responsibility: copy the shared campus data into the Web project before dev, build and test.
// Next.js refuses imports from outside the project root, so the app reads a checked-in copy at
// src/data/campus.json. The copy is kept in git so the project still builds on its own; this script
// only refreshes it when ../shared/campus.json exists.
import { copyFileSync, existsSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const webRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const source = resolve(webRoot, "..", "shared", "campus.json");
const target = resolve(webRoot, "src", "data", "campus.json");

if (!existsSync(source)) {
    console.warn(`sync-data: ${source} not found, keeping the existing copy.`);
    process.exit(0);
}

copyFileSync(source, target);
console.log("sync-data: copied shared/campus.json to src/data/campus.json");
