# Dopravní přehled (osobní aplikace pro Android)

Ranní notifikace a přehled trasy domov → práce: provoz (TomTom) a počasí (Open-Meteo).

## Stav ověření

- Kód je napsaný, ale **nebyl spuštěn ani sestaven** (v sandboxu chybí Android SDK a přístup k API byl blokován).
- Parsování odpovědí TomTom je opatrné, ale formát **musíš ověřit** na prvním běhu.
- Výstrahy ČHMÚ zatím **nejsou zapojené**. Počasí jde přes Open-Meteo.
- Kategorie incidentů (`iconCategory`) jsou čísla. Názvy přidáme, až uvidíš skutečná data.

## Spuštění (jednorázově)

1. **TomTom klíč:** registruj se na developer.tomtom.com (bez karty). Klíč přidej do souboru `~/.gradle/gradle.properties`:
   ```
   TOMTOM_KEY=tvůj_klíč
   ```
   Nedávej ho do projektu ani do Gitu.
2. **Adresy a čas:** po prvním spuštění se otevře obrazovka Nastavení. Zadej adresu domova a práce a čas ranní notifikace. Adresy se převedou na souřadnice přes TomTom.
3. **Otevři projekt** v Android Studiu (File → Open → složka `dopravni-prehled`). Při prvním otevření Studio stáhne Gradle wrapper a závislosti.
4. **Spusť** tlačítkem Run na telefonu s Androidem 8.0 nebo novějším. Při prvním spuštění povol notifikace.

Ranní notifikace se pošle přibližně v čase z `Config.MORNING_HOUR:MORNING_MINUTE`. Android může běh zdržet podle úspory baterie, to je běžné u WorkManageru.

## Co dál

- Ověřit odpovědi TomTom a Open-Meteo a upravit parsování.
- Přidat výstrahy ČHMÚ (CAP XML) po ověření jejich URL.
- Případně přidat ŘSD/NDIC, pokud získáš přístup k datům.
