// Test gegen einen laufenden Dienst: node test.mjs http://localhost:8787
const U = process.argv[2] || "http://localhost:8787", A = crypto.randomUUID(), B = crypto.randomUUID(), K = "a".repeat(32), K2 = "b".repeat(32);
let bad = 0; const ok = (n, c) => { console.log((c ? "OK      " : "FEHLER  ") + n); if (!c) bad++; };
const put = async (id, key, data) => { const r = await fetch(U + "/v1/me", { method: "POST", body: JSON.stringify({ id, key, data }) }); return [r.status, await r.json()]; };
const list = async (s = 0) => (await fetch(U + "/v1/list?since=" + s)).json();
const r0 = (await list()).rev;
ok("speichern", (await put(A, K, { p: { head: "krone" }, s: { head: 120 }, k: { style: "zug", fav: ["zug", "hai"], size: 120 } }))[0] === 200);
let l = await list(r0); ok("andere sehen es", l.users[A]?.p.head === "krone" && l.users[A].k.style === "zug" && l.users[A].k.fav.length === 2);
ok("gleiches Outfit ändert nichts", (await put(A, K, { p: { head: "krone" }, s: { head: 120 }, k: { style: "zug", fav: ["zug", "hai"], size: 120 } }))[1].rev === l.rev);
ok("fremder Schlüssel wird abgelehnt", (await put(A, K2, { p: { head: "beanie" } }))[0] === 403 && (await list()).users[A].p.head === "krone");
await put(B, K2, { p: { back: "engel", "<b>": "x", face: "<script>" }, f: { pet: "böse name!" }, böse: 1 });
l = await list(l.rev); ok("nur Neues kommt, Unfug wird entfernt", !l.users[A] && JSON.stringify(l.users[B]) === '{"p":{"back":"engel"},"s":{},"m":{},"c":{},"f":{},"o":{},"t":{}}');
await put(A, K, { p: { head: "krone" }, t: { head: [4, -8, 0, 15, 0, -180], back: [1, 2], face: [0, 0, 0, 0, 0, 999] } }); l = await list(l.rev); ok("Lage kommt an, kaputte wird entfernt", JSON.stringify(l.users[A].t) === '{"head":[4,-8,0,15,0,-180]}');
await put(A, K, null); l = await list(l.rev); ok("löschen", l.users[A] === null && !(A in (await list()).users));
ok("ungültige UUID", (await put("x", K, {}))[0] === 400); ok("zu groß", (await put(A, K, { p: { a: "x".repeat(5000) } }))[0] === 413); ok("höhere Nummer = alles neu", (await list(1e9)).full === true && B in (await list(1e9)).users);
let n = 0; for (let i = 0; i < 25; i++) if ((await put(B, K2, { p: { back: "engel" }, s: { back: 100 + i } }))[0] === 429) n++; ok("Bremse bei zu vielen Anfragen", n > 0);
await new Promise((r) => setTimeout(r, 1)); console.log(bad ? "FEHLER: " + bad : "ALLES OK"); process.exit(bad ? 1 : 0);
