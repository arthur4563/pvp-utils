# BankPvP Mod Sync
Kleiner Dienst, über den sich Spieler mit der Mod gegenseitig ihre Cosmetics und Kill-Effekte zeigen.
Läuft kostenlos bei Cloudflare.

## Anschalten
1. [Hier klicken](https://deploy.workers.cloudflare.com/?url=https://github.com/arthur4563/pvp-utils/tree/main/server),
   bei Cloudflare ein kostenloses Konto anlegen und GitHub verbinden.
2. Alles so lassen, wie es ist, und auf „Create and deploy“ drücken.
3. Am Ende zeigt Cloudflare eine Adresse, die auf `.workers.dev` endet. Diese Adresse kommt in die Datei
   [`sync.json`](../sync.json): `{ "url": "https://….workers.dev" }`
4. Im Spiel steht danach unter Effekte → Andere Spieler → Verbindung „Verbunden“ (kann 10 Minuten dauern).

## Was gespeichert wird
Spieler-UUID, Outfit, Zeitpunkt der letzten Meldung und die Prüfsumme eines Zufalls-Schlüssels, damit niemand das Outfit
eines anderen ändern kann. Der Dienst speichert keine IP-Adressen und erfährt nicht, wer auf welchem Server spielt.
Outfits von Leuten, die 45 Tage nicht da waren, werden gelöscht. Eigene Umhang-Bilder (höchstens 24 KB, genau 160x128) werden
gelöscht, sobald das Outfit nicht mehr darauf verweist. Ein Bild sperren: seine Prüfsumme in `BLOCKED` in `src/index.js` eintragen.

## Testen
`npm install`, `npm run dev`, dann `node test.mjs http://localhost:8787`
