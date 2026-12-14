# Player Overview (Fabric, Minecraft 26.3)

`/overview <Spieler>` öffnet ein GUI-Overlay mit allen Infos über den Spieler.
`/overview` ohne Namen zeigt dich selbst. Namen werden per Tab vervollständigt.

## Tabs
- **Übersicht:** Leben, Rüstung, Hunger, Luft, XP, Position, Dimension, Biom, Blickrichtung, Status (fliegt, schleicht …), Ausrüstung
- **Inventar:** komplettes Inventar + Hotbar + Rüstung/Nebenhand (Item-Namen per Maus-Hover)
- **Enderkiste**
- **Effekte & Stats:** aktive Effekte mit Restzeit, Spielzeit, Tode, Kills, Sprünge

Das Fenster aktualisiert sich jede Sekunde live und pausiert das Spiel nicht. Schließen mit ESC oder X.

## Wo funktioniert was?
| Situation | Daten |
|---|---|
| Einzelspieler / Server mit dieser Mod, du bist OP | Alles |
| Server mit Mod, kein OP | Über dich selbst alles, über andere nur Client-Daten |
| Server ohne Mod | Über dich selbst fast alles; andere: Leben, Rüstung, Position, Ausrüstung (nur in Sichtweite), sonst Ping + Spielmodus |

Berechtigung für Permission-Mods (z. B. LuckPerms): `playeroverview.view_others` (Standard: OP Level 2).

## Bauen über GitHub
1. Neues Repo anlegen und den Inhalt dieses Ordners hochladen.
2. Unter **Actions** läuft der Build automatisch (oder "Run workflow").
3. Fertige Datei: im Build-Lauf unter **Artifacts → PlayerOverview** → `playeroverview-1.0.0.jar`.
4. In den `mods`-Ordner zusammen mit Fabric API (26.3) legen.
