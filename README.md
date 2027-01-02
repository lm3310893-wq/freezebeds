# ❄ Freeze Tweaks (Fabric, Minecraft 1.21.11)

**Stand:** Noch nicht im Spiel getestet. Bei Fehlern die `latest.log` schicken.

## .jar bauen
**Ohne Programme zu installieren (GitHub):**
1. Auf github.com ein neues Repository anlegen.
2. Den Inhalt dieses Ordners hochladen, inklusive `.github` (versteckter Ordner).
3. Tab „Actions“ → „Mod bauen“ → nach ein paar Minuten unten „FreezeBeds“ herunterladen.

**Am PC:** JDK 21 und Gradle 9.2 installieren, im Ordner `gradle build`. Ergebnis in `build/libs/`.

## Installieren
1. Fabric Loader für 1.21.11 installieren (fabricmc.net).
2. Fabric API (1.21.11) und `freezetweaks-2.2.0+mc1.21.11.jar` in `.minecraft/mods` legen.

## Benutzen
- **Rechte Umschalttaste**: Menü (änderbar im Menü unter „Einstellungen“ oder in der Steuerung)
- **Anchor-/Crystal-Optimizer** (Reiter „PvP“): lassen Anker und Kristall sofort auf deinem Bildschirm verschwinden,
  ohne auf den Server zu warten. Kein Auto-Klicken. Standardmäßig aus; viele Server verbieten so etwas.
- Cosmetics auswählen, mit **F5** ansehen.
- FPS-Optimizer senkt Grafikeinstellungen und stellt sie beim Ausschalten wieder her.
  Für deutlich mehr FPS zusätzlich die Mod **Sodium** installieren.
- TPS ist eine Schätzung; die ersten Sekunden steht „...“ da.

## Damit Freunde Schneeflocke und Cosmetics sehen
Dafür muss einer `server/server.js` dauerhaft laufen lassen (`node server.js`).
Alle tragen dann in `.minecraft/config/freezebeds.json` dieselbe Adresse ein (Spiel vorher schließen):

    "relayUrl": "http://DEINE-ADRESSE:8787"

Ohne Server siehst du Schneeflocke (Tab-Liste) und Cosmetics nur bei dir selbst.
An den Server gehen deine Spieler-UUID, deine Cosmetics und ein Hash der Minecraft-Server-Adresse.
Der Server prüft nicht, wer eine UUID schickt, er ist also nur für Freunde gedacht.

Manche Minecraft-Server verbieten bestimmte Client-Mods: vorher die Regeln lesen.

Owner: **Asax**
