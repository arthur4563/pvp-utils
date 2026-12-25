/**
 * BankPvP Mod Sync (früher PvP Utils): merkt sich, welche Cosmetics und welchen Kill-Effekt jemand trägt, damit andere mit der Mod sie sehen.
 * Gespeichert werden nur Spieler-UUID, Outfit, das eigene Umhang-Bild (wenn jemand eins hochlädt) und die Prüfsumme eines Zufalls-Schlüssels. Keine Namen, keine IP-Adressen, kein Server.
 *
 *   POST /v1/me   {id, key, data}   eigenes Outfit speichern (data = null: löschen)
 *   POST /v1/cape {id, key, img}    eigenes Umhang-Bild (Base64, PNG oder JPG, 160x128), eins pro Spieler; Antwort {hash}
 *   GET  /v1/cape/HASH              Umhang-Bild. Wird gelöscht, sobald das Outfit nicht mehr darauf verweist
 *   GET  /v1/list?since=REV         alles, was sich seit REV geändert hat
 *   GET  /v1/live?since=REV         offene Verbindung (WebSocket): schickt erst dasselbe wie list, danach jede Änderung sofort.
 *                                   Mit &emote=1 kommen auch Emotes an: {emote: {id, k}}. Sie werden nicht gespeichert.
 *                                   Der Client schickt darüber {id, key, data} und bekommt {ok: REV} oder {error} zurück.
 */
import { DurableObject } from "cloudflare:workers";

const DAY = 86400_000, KEEP = 45 * DAY, MAX_USERS = 20000, MAX_BODY = 4096, MAX_IMG = 24000, MAX_CAPES = 5000;
/** Prüfsummen von Bildern, die niemand mehr sehen soll */
const BLOCKED = new Set([]);
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const json = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json", "cache-control": "no-store" } });

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    if (url.pathname === "/") return new Response("BankPvP Mod Sync läuft.");
    if (url.pathname === "/v1/cape" && req.method === "POST" || req.method === "GET" && /^\/v1\/cape\/[0-9a-f]{32}$/.test(url.pathname)) {
      if (Number(req.headers.get("content-length") || 0) > MAX_IMG * 1.4 + 500) return json({ error: "zu groß" }, 413);
      return env.HUB.get(env.HUB.idFromName("hub")).fetch(req);
    }
    if ((url.pathname === "/v1/list" || url.pathname === "/v1/live") && req.method === "GET" || url.pathname === "/v1/me" && req.method === "POST") {
      if (Number(req.headers.get("content-length") || 0) > MAX_BODY) return json({ error: "zu groß" }, 413);
      return env.HUB.get(env.HUB.idFromName("hub")).fetch(req);
    }
    return json({ error: "gibt es nicht" }, 404);
  },
};

/** Nur bekannte Felder mit kurzen, harmlosen Werten durchlassen. */
export function clean(d) {
  if (!d || typeof d !== "object" || Array.isArray(d)) return null;
  const word = (v) => typeof v === "string" && /^[a-z0-9_]{1,24}$/.test(v), name = (v) => typeof v === "string" && /^[A-Za-z0-9_]{2,16}$/.test(v), num = (v) => Number.isInteger(v) && v >= -1000 && v <= 0xffffff;
  const map = (o, ok) => { const r = {}; if (o && typeof o === "object") for (const [k, v] of Object.entries(o).slice(0, 20)) if (word(k) && ok(v)) r[k] = v; return r; };
  const out = { p: map(d.p, word), s: map(d.s, num), m: map(d.m, num), c: map(d.c, num), f: map(d.f, name), o: map(d.o, num), t: map(d.t, (v) => Array.isArray(v) && v.length === 6 && v.every((n) => Number.isInteger(n) && Math.abs(n) <= 180)) };
  const l = map(d.l, word); if (Object.keys(l).length) out.l = l;
  if (typeof d.h === "string" && /^[0-9a-f]{32}$/.test(d.h) && !BLOCKED.has(d.h)) out.h = d.h;
  if (d.k && typeof d.k === "object") { out.k = map(d.k, num); if (word(d.k.style)) out.k.style = d.k.style; if (Array.isArray(d.k.fav)) out.k.fav = d.k.fav.filter(word).slice(0, 40); }
  return out;
}

/** Breite und Höhe aus dem Kopf einer PNG- oder JPG-Datei, sonst null. */
export function dims(d) {
  const v = new DataView(d.buffer, d.byteOffset, d.length);
  if (d.length > 33 && v.getUint32(0) === 0x89504e47 && v.getUint32(4) === 0x0d0a1a0a && v.getUint32(12) === 0x49484452) return [v.getUint32(16), v.getUint32(20)];
  if (d.length > 20 && d[0] === 0xff && d[1] === 0xd8) for (let i = 2; i + 9 < d.length && d[i] === 0xff; i += 2 + v.getUint16(i + 2)) if (d[i + 1] >= 0xc0 && d[i + 1] <= 0xc3) return [v.getUint16(i + 7), v.getUint16(i + 5)];
  return null;
}

export class Hub extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.sql = ctx.storage.sql;
    this.sql.exec("CREATE TABLE IF NOT EXISTS users (id TEXT PRIMARY KEY, hash TEXT NOT NULL, data TEXT, rev INTEGER NOT NULL, seen INTEGER NOT NULL)");
    this.sql.exec("CREATE INDEX IF NOT EXISTS by_rev ON users (rev)");
    this.sql.exec("CREATE TABLE IF NOT EXISTS capes (owner TEXT PRIMARY KEY, hash TEXT NOT NULL, keyhash TEXT NOT NULL, img BLOB NOT NULL, at INTEGER NOT NULL)");
    this.sql.exec("CREATE INDEX IF NOT EXISTS by_hash ON capes (hash)");
    this.rev = this.sql.exec("SELECT COALESCE(MAX(rev), 0) AS r FROM users").one().r;
    this.count = this.sql.exec("SELECT COUNT(*) AS n FROM users").one().n;
    this.hits = new Map(); // Anfragen pro Adresse in dieser Minute, nur im Speicher
    this.minute = 0; this.pruned = 0;
    this.wait = new Map(); this.timer = null; // Änderungen, die schon verschickt, aber noch nicht gespeichert sind: id -> {hash, s, rev, seen}
    this.speed = new WeakMap();
    ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
  }

  /** Höchstens limit Anfragen pro Minute und Adresse. */
  busy(req, kind, limit) {
    const now = Math.floor(Date.now() / 60000), k = kind + (req.headers.get("cf-connecting-ip") || "lokal");
    if (now !== this.minute) { this.minute = now; this.hits.clear(); }
    const n = (this.hits.get(k) || 0) + 1; this.hits.set(k, n); return n > limit;
  }

  async fetch(req) {
    const url = new URL(req.url);
    if (url.pathname.startsWith("/v1/cape")) return this.cape(req, url);
    if (req.method === "GET") {
      if (this.busy(req, "g", 60)) return json({ error: "zu viele Anfragen" }, 429);
      const since = Math.max(0, parseInt(url.searchParams.get("since") || "0", 10) || 0);
      if (url.pathname !== "/v1/live") return json(this.list(since));
      if (req.headers.get("upgrade")?.toLowerCase() !== "websocket") return json({ error: "nur WebSocket" }, 426);
      const [client, server] = Object.values(new WebSocketPair());
      this.ctx.acceptWebSocket(server, url.searchParams.get("emote") ? ["emote"] : []); server.send(JSON.stringify(this.list(since)));
      return new Response(null, { status: 101, webSocket: client });
    }
    if (this.busy(req, "p", 20)) return json({ error: "zu viele Anfragen" }, 429);
    const text = await req.text(), r = await this.change(text);
    return r.error ? json({ error: r.error }, r.status) : json({ rev: r.rev });
  }

  /** Umhang-Bilder. Nur echte PNG/JPG in genau 160x128 werden angenommen. */
  async cape(req, url) {
    if (req.method === "GET") {
      if (this.busy(req, "i", 240)) return json({ error: "zu viele Anfragen" }, 429);
      const h = url.pathname.slice(9), r = BLOCKED.has(h) ? null : this.sql.exec("SELECT img FROM capes WHERE hash = ? LIMIT 1", h).toArray()[0];
      return r ? new Response(r.img, { headers: { "content-type": new Uint8Array(r.img)[0] === 0x89 ? "image/png" : "image/jpeg", "x-content-type-options": "nosniff", "content-disposition": "attachment", "cache-control": "private, max-age=3600" } }) : json({ error: "gibt es nicht" }, 404);
    }
    if (this.busy(req, "c", 12)) return json({ error: "zu viele Anfragen" }, 429);
    const text = await req.text(); if (text.length > MAX_IMG * 1.4 + 500) return json({ error: "zu groß" }, 413);
    let b, img; try { b = JSON.parse(text); img = Uint8Array.from(atob(b.img), (c) => c.charCodeAt(0)); } catch { return json({ error: "ungültig" }, 400); }
    if (!UUID.test(b.id) || typeof b.key !== "string" || !/^[0-9a-f]{32,64}$/.test(b.key)) return json({ error: "ungültig" }, 400);
    const size = img.length <= MAX_IMG && dims(img); if (!size || size[0] !== 160 || size[1] !== 128) return json({ error: "kein passendes Bild" }, 400);
    const key = await this.hash(b.key), hash = [...new Uint8Array(await crypto.subtle.digest("SHA-256", img))].map((x) => x.toString(16).padStart(2, "0")).join("").slice(0, 32);
    if (BLOCKED.has(hash)) return json({ error: "gesperrt" }, 403);
    const w = this.wait.get(b.id), own = w ? w.hash : this.sql.exec("SELECT hash FROM users WHERE id = ?", b.id).toArray()[0]?.hash, old = this.sql.exec("SELECT keyhash FROM capes WHERE owner = ?", b.id).toArray()[0]?.keyhash;
    if (own && own !== key || old && old !== key) return json({ error: "falscher Schlüssel" }, 403);
    if (!old && this.sql.exec("SELECT COUNT(*) AS n FROM capes").one().n >= MAX_CAPES) return json({ error: "voll" }, 507);
    this.sql.exec("INSERT INTO capes (owner, hash, keyhash, img, at) VALUES (?, ?, ?, ?, ?) ON CONFLICT (owner) DO UPDATE SET hash = excluded.hash, img = excluded.img, at = excluded.at", b.id, hash, key, img.buffer, Date.now());
    return json({ hash });
  }

  /** Alles seit since. Neuer Dienst mit leerem Speicher: der Client hat eine höhere Nummer und muss von vorne anfangen. */
  list(since) {
    this.flush(); const users = {}, from = since > this.rev ? 0 : since;
    for (const r of this.sql.exec("SELECT id, data FROM users WHERE rev > ? ORDER BY rev", from)) if (r.data !== null || from > 0) users[r.id] = r.data === null ? null : JSON.parse(r.data);
    return { rev: this.rev, full: from === 0, users };
  }

  async webSocketMessage(ws, text) {
    const now = Date.now(), v = this.speed.get(ws) || { at: now, n: 0 }; if (now - v.at > 10_000) { v.at = now; v.n = 0; } v.n++; this.speed.set(ws, v);
    if (v.n > 200) return ws.close(1008, "zu schnell"); if (v.n > 60) return ws.send('{"error":"zu schnell"}');
    if (typeof text === "string" && text.includes('"emote"') && await this.emote(text, ws)) return;
    const r = typeof text === "string" ? await this.change(text, ws) : { error: "ungültig" };
    try { ws.send(JSON.stringify(r.error ? { error: r.error } : { ok: r.rev })); } catch {}
  }
  async webSocketClose(ws, code) { try { ws.close(code === 1005 || code === 1006 ? 1000 : code); } catch {} }
  async webSocketError() {}

  async hash(key) { return [...new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(key)))].map((x) => x.toString(16).padStart(2, "0")).join(""); }

  /** {id, key, emote: "dab"}: nur weitergeben, nichts speichern. Geht nur an Clients, die beim Verbinden danach gefragt haben. */
  async emote(text, from) {
    let b; try { b = JSON.parse(text); } catch { return false; }
    if (!b || typeof b.emote !== "string") return false;
    if (!/^[a-z0-9_]{0,24}$/.test(b.emote) || !UUID.test(b.id) || typeof b.key !== "string") return true;
    const w = this.wait.get(b.id), own = w ? w.hash : this.sql.exec("SELECT hash FROM users WHERE id = ? AND data IS NOT NULL", b.id).toArray()[0]?.hash;
    if (!own || own !== await this.hash(b.key)) return true;
    const msg = JSON.stringify({ emote: { id: b.id, k: b.emote } }); for (const o of this.ctx.getWebSockets("emote")) if (o !== from) try { o.send(msg); } catch {}
    return true;
  }

  /** Eine Änderung prüfen, sofort an alle offenen Verbindungen schicken und kurz danach speichern. */
  async change(text, from) {
    if (text.length > MAX_BODY) return { error: "zu groß", status: 413 };
    let b; try { b = JSON.parse(text); } catch { return { error: "kein JSON", status: 400 }; }
    if (!b || !UUID.test(b.id) || typeof b.key !== "string" || !/^[0-9a-f]{32,64}$/.test(b.key)) return { error: "ungültig", status: 400 };
    const data = b.data === null ? null : clean(b.data);
    if (b.data !== null && !data) return { error: "ungültig", status: 400 };
    const hash = [...new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(b.key)))].map((x) => x.toString(16).padStart(2, "0")).join("");
    const now = Date.now(); this.prune(now);
    const w = this.wait.get(b.id), old = w ? { hash: w.hash, data: w.s } : this.sql.exec("SELECT hash, data FROM users WHERE id = ?", b.id).toArray()[0];
    // Wer zuerst kommt, dem gehört die UUID: ändern geht nur mit demselben Schlüssel
    if (old && old.hash !== hash) return { error: "falscher Schlüssel", status: 403 };
    const s = data === null ? null : JSON.stringify(data);
    if (old && old.data === s) { if (!w) this.sql.exec("UPDATE users SET seen = ? WHERE id = ? AND seen < ?", now, b.id, now - 3600_000); return { rev: this.rev }; }
    if (!old) { if (s === null) return { rev: this.rev }; if (this.count >= MAX_USERS) return { error: "voll", status: 507 }; this.count++; }
    const rev = ++this.rev; this.wait.set(b.id, { hash, s, rev, seen: now });
    // Wer Cosmetics durchklickt, ändert viel auf einmal: gespeichert wird nur der letzte Stand
    if (!this.timer) this.timer = setTimeout(() => this.flush(), 3000);
    const msg = `{"rev":${rev},"full":false,"users":{"${b.id}":${s}}}`;
    for (const o of this.ctx.getWebSockets()) if (o !== from) try { o.send(msg); } catch {}
    return { rev };
  }

  flush() {
    clearTimeout(this.timer); this.timer = null;
    for (const [id, w] of this.wait) this.sql.exec("INSERT INTO users (id, hash, data, rev, seen) VALUES (?, ?, ?, ?, ?) ON CONFLICT (id) DO UPDATE SET data = excluded.data, rev = excluded.rev, seen = excluded.seen", id, w.hash, w.s, w.rev, w.seen);
    // Umhang-Bilder, auf die kein Outfit mehr verweist, sofort löschen
    for (const [id, w] of this.wait) if (!w.s || !w.s.includes('"h":"')) this.sql.exec("DELETE FROM capes WHERE owner = ?", id);
    this.wait.clear();
  }

  /** Einmal am Tag: Outfits von Leuten löschen, die lange nicht da waren. */
  prune(now) {
    if (now - this.pruned < DAY) return;
    this.pruned = now; this.flush();
    // leere Einträge sind Nachzügler-Hinweise für andere Clients und verschwinden erst nach der doppelten Zeit ganz; die höchste Nummer bleibt
    this.sql.exec("DELETE FROM users WHERE data IS NULL AND seen < ? AND rev < ?", now - 2 * KEEP, this.rev);
    for (const r of this.sql.exec("SELECT id FROM users WHERE data IS NOT NULL AND seen < ?", now - KEEP).toArray()) this.sql.exec("UPDATE users SET data = NULL, rev = ? WHERE id = ?", ++this.rev, r.id);
    this.sql.exec("DELETE FROM capes WHERE at < ? AND owner NOT IN (SELECT id FROM users WHERE data IS NOT NULL)", now - DAY);
    this.count = this.sql.exec("SELECT COUNT(*) AS n FROM users").one().n;
  }
}
