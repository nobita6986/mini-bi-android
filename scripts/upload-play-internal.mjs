#!/usr/bin/env node
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const DEFAULT_PACKAGE = "vn.hrpartner.bi";
const DEFAULT_NOTES_LANGUAGE = "vi";
const TESTING_TRACKS = new Set(["internal", "alpha", "beta"]);
const API_BASE = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications";
const UPLOAD_BASE = "https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications";

function loadDotEnv(repoRoot) {
  const envPath = path.join(repoRoot, ".env");
  if (!fs.existsSync(envPath)) return;
  for (const rawLine of fs.readFileSync(envPath, "utf8").split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith("#")) continue;
    const eq = line.indexOf("=");
    if (eq <= 0) continue;
    const key = line.slice(0, eq).trim();
    let val = line.slice(eq + 1).trim();
    if ((val.startsWith('"') && val.endsWith('"')) || (val.startsWith("'") && val.endsWith("'"))) {
      val = val.slice(1, -1);
    }
    if (!process.env[key]) process.env[key] = val;
  }
}

function parseArgs(argv) {
  const opts = {
    packageName: DEFAULT_PACKAGE,
    track: "internal",
    tracksRaw: null,
    allowProduction: false,
    status: "completed",
    dryRun: false,
  };
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    const next = () => {
      if (i + 1 >= argv.length) throw new Error(`Missing value for ${arg}`);
      return argv[++i];
    };
    switch (arg) {
      case "--aab": opts.aab = next(); break;
      case "--package": opts.packageName = next(); break;
      case "--track": opts.track = next().toLowerCase(); break;
      case "--tracks": opts.tracksRaw = next(); break;
      case "--allow-production": opts.allowProduction = true; break;
      case "--status": opts.status = next().toLowerCase(); break;
      case "--release-name": opts.releaseName = next(); break;
      case "--notes-vi": opts.notesVi = next(); break;
      case "--notes-en": opts.notesEn = next(); break;
      case "--mapping": opts.mapping = next(); break;
      case "--symbols": opts.symbols = next(); break;
      case "--key": opts.keyPath = next(); break;
      case "--dry-run": opts.dryRun = true; break;
      default: throw new Error(`Unknown option: ${arg}`);
    }
  }
  const rawList = opts.tracksRaw ? opts.tracksRaw.split(",") : [opts.track];
  const tracks = [...new Set(rawList.map((t) => t.trim().toLowerCase()).filter(Boolean))];
  if (tracks.length === 0) {
    throw new Error("No tracks specified.");
  }
  for (const t of tracks) {
    if (TESTING_TRACKS.has(t)) continue;
    if (t === "production" && opts.allowProduction) continue;
    if (t === "production") {
      throw new Error(`Track "production" requires explicit --allow-production flag.`);
    }
    throw new Error(`Track "${t}" is not allowed. Use testing tracks (${[...TESTING_TRACKS].join(", ")}) or "production" with --allow-production.`);
  }
  opts.tracks = tracks;
  if (opts.status !== "completed" && opts.status !== "draft") {
    throw new Error(`Invalid --status "${opts.status}". Use completed or draft.`);
  }
  if (!opts.dryRun && !opts.aab) {
    throw new Error("Missing --aab <path> (or pass --dry-run to test permissions).");
  }
  return opts;
}

async function fetchAccessToken(sa) {
  const now = Math.floor(Date.now() / 1000);
  const tokenUri = sa.token_uri || "https://oauth2.googleapis.com/token";
  const header = Buffer.from(JSON.stringify({ alg: "RS256", typ: "JWT" })).toString("base64url");
  const claims = Buffer.from(JSON.stringify({
    iss: sa.client_email,
    scope: "https://www.googleapis.com/auth/androidpublisher",
    aud: tokenUri,
    iat: now,
    exp: now + 3600,
  })).toString("base64url");
  const unsigned = `${header}.${claims}`;
  const sig = crypto.createSign("RSA-SHA256").update(unsigned).sign(sa.private_key).toString("base64url");
  const res = await fetch(tokenUri, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${unsigned}.${sig}`,
    }),
  });
  const json = await res.json().catch(() => ({}));
  if (!res.ok || !json.access_token) {
    throw new Error(`OAuth token exchange failed (${res.status}): ${json.error_description || json.error || "unknown"}`);
  }
  return json.access_token;
}

async function apiRequest(url, method, token, body, contentType) {
  const headers = { Authorization: `Bearer ${token}` };
  if (contentType) headers["Content-Type"] = contentType;
  const res = await fetch(url, { method, headers, body });
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  return { ok: res.ok, status: res.status, data };
}

function formatApiError(res) {
  const msg = res.data?.error?.message || (typeof res.data === "string" ? res.data : JSON.stringify(res.data));
  return `HTTP ${res.status}: ${msg}`;
}

async function uploadDeobfuscation(encodedPkg, editId, versionCode, type, filePath, token) {
  const bytes = fs.readFileSync(filePath);
  const res = await apiRequest(
    `${UPLOAD_BASE}/${encodedPkg}/edits/${editId}/apks/${versionCode}/deobfuscationFiles/${type}?uploadType=media`,
    "POST",
    token,
    bytes,
    "application/octet-stream"
  );
  if (!res.ok) throw new Error(`Upload ${type} failed (${formatApiError(res)})`);
}

async function main() {
  const repoRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
  loadDotEnv(repoRoot);
  const opts = parseArgs(process.argv.slice(2));

  const keyPath = opts.keyPath || process.env.PLAY_SERVICE_ACCOUNT_JSON;
  if (!keyPath || !fs.existsSync(keyPath)) {
    throw new Error("Service account JSON not found. Set PLAY_SERVICE_ACCOUNT_JSON in .env or pass --key <path>.");
  }
  const sa = JSON.parse(fs.readFileSync(keyPath, "utf8"));
  if (!sa.client_email || !sa.private_key) {
    throw new Error("Invalid service account JSON (missing client_email or private_key).");
  }

  let aabPath = null;
  let mappingPath = null;
  let symbolsPath = null;
  if (!opts.dryRun) {
    aabPath = path.resolve(opts.aab);
    if (!fs.existsSync(aabPath)) throw new Error(`AAB not found: ${aabPath}`);
    if (opts.mapping) {
      mappingPath = path.resolve(opts.mapping);
      if (!fs.existsSync(mappingPath)) throw new Error(`Mapping file not found: ${mappingPath}`);
    }
    if (opts.symbols) {
      symbolsPath = path.resolve(opts.symbols);
      if (!fs.existsSync(symbolsPath)) throw new Error(`Symbols file not found: ${symbolsPath}`);
    }
  }

  console.log(`Authenticating service account: ${sa.client_email}`);
  const token = await fetchAccessToken(sa);
  const encodedPkg = encodeURIComponent(opts.packageName);
  const pkgUrl = `${API_BASE}/${encodedPkg}`;

  const editRes = await apiRequest(`${pkgUrl}/edits`, "POST", token, "{}", "application/json");
  if (!editRes.ok || !editRes.data?.id) {
    throw new Error(`Create edit failed (${formatApiError(editRes)})`);
  }
  const editId = editRes.data.id;

  const deleteEdit = async () => {
    await apiRequest(`${pkgUrl}/edits/${editId}`, "DELETE", token).catch(() => {});
  };

  try {
    if (opts.dryRun) {
      for (const track of opts.tracks) {
        const trackRes = await apiRequest(`${pkgUrl}/edits/${editId}/tracks/${track}`, "GET", token);
        if (!trackRes.ok) throw new Error(`Read track "${track}" failed (${formatApiError(trackRes)})`);
        console.log(`Dry-run OK for ${opts.packageName} [track=${track}]:`);
        console.log(JSON.stringify(trackRes.data?.releases || [], null, 2));
      }
      await deleteEdit();
      return;
    }

    const aabBytes = fs.readFileSync(aabPath);
    console.log(`Uploading AAB (${aabBytes.length} bytes) to edit ${editId}...`);

    const upRes = await apiRequest(
      `${UPLOAD_BASE}/${encodedPkg}/edits/${editId}/bundles?uploadType=media`,
      "POST",
      token,
      aabBytes,
      "application/octet-stream"
    );
    if (!upRes.ok || !upRes.data?.versionCode) {
      throw new Error(`AAB upload failed (${formatApiError(upRes)})`);
    }
    const { versionCode, sha256 } = upRes.data;
    console.log(`Uploaded bundle: versionCode=${versionCode}, sha256=${sha256}`);

    if (mappingPath) await uploadDeobfuscation(encodedPkg, editId, versionCode, "proguard", mappingPath, token);
    if (symbolsPath) await uploadDeobfuscation(encodedPkg, editId, versionCode, "nativeCode", symbolsPath, token);

    const releaseNotes = [];
    if (opts.notesVi) releaseNotes.push({ language: DEFAULT_NOTES_LANGUAGE, text: opts.notesVi });
    if (opts.notesEn) releaseNotes.push({ language: "en-US", text: opts.notesEn });

    const buildTrackPayload = (track, status) => {
      const release = {
        versionCodes: [String(versionCode)],
        status,
        ...(opts.releaseName ? { name: opts.releaseName } : {}),
        ...(releaseNotes.length > 0 ? { releaseNotes } : {}),
      };
      return JSON.stringify({ track, releases: [release] });
    };

    const publishedSummary = [];
    for (const track of opts.tracks) {
      let finalStatus = opts.status;
      let trackRes = await apiRequest(
        `${pkgUrl}/edits/${editId}/tracks/${track}`,
        "PUT",
        token,
        buildTrackPayload(track, finalStatus),
        "application/json"
      );
      if (
        !trackRes.ok &&
        finalStatus === "completed" &&
        formatApiError(trackRes).toLowerCase().includes("only releases with status draft may be created on draft app")
      ) {
        console.log(`Track "${track}" rejected completed status (draft app state); retrying as draft release...`);
        finalStatus = "draft";
        trackRes = await apiRequest(
          `${pkgUrl}/edits/${editId}/tracks/${track}`,
          "PUT",
          token,
          buildTrackPayload(track, finalStatus),
          "application/json"
        );
      }
      if (!trackRes.ok) throw new Error(`Track "${track}" update failed (${formatApiError(trackRes)})`);
      publishedSummary.push(`${track}(status=${finalStatus})`);
    }

    const commitRes = await apiRequest(`${pkgUrl}/edits/${editId}:commit`, "POST", token);
    if (!commitRes.ok) throw new Error(`Commit edit failed (${formatApiError(commitRes)})`);

    console.log(`SUCCESS: Published versionCode=${versionCode} to tracks=[${publishedSummary.join(", ")}].`);
  } catch (err) {
    await deleteEdit();
    throw err;
  }
}

main().catch((err) => {
  console.error(`ERROR: ${err.message}`);
  process.exit(1);
});
