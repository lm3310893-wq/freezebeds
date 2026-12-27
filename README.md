# ❄ Freeze Beds (Fabric, Minecraft 1.21.1)

**Stand:** Der Code wurde noch nicht kompiliert und nicht im Spiel getestet.
Wenn der Bau oder der Start einen Fehler zeigt, schick die Fehlermeldung zurück.

## .jar bauen
**Ohne Programme zu installieren (GitHub):**
1. Auf github.com ein neues Repository anlegen.
2. Den Inhalt dieses Ordners hochladen, inklusive `.github` (versteckter Ordner).
3. Tab „Actions“ → „Mod bauen“ → nach ein paar Minuten unten „FreezeBeds“ herunterladen.

**Am PC:** JDK 21 und Gradle 8.10 installieren, im Ordner `gradle build`. Ergebnis in `build/libs/`.

## Installieren
1. Fabric Loader für 1.21.1 installieren (fabricmc.net).
2. Fabric API (1.21.1) und `freezebeds-1.0.0.jar` in `.minecraft/mods` legen.

## Benutzen
- **Rechte Umschalttaste**: Menü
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
