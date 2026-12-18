# Anarchy AutoEat + Panic

Mod kliencki **Fabric** na **Minecraft 1.21.4** (pod serwery anarchii, gdzie max to 30 serc).

## Funkcje

- **AutoEat z GUI**
  - suwak *Zacznij jeść przy* i suwak *Jedz do* (start jest zawsze niżej niż cel)
  - jedzenie z **offhand** (opcja)
  - automatyczny wybór jedzenia z **ekwipunku** (opcja), po jedzeniu przedmioty wracają na miejsce
  - złote jabłka domyślnie wyłączone
- **Ucieczka pod ziemię** przy niskim HP
  - kopie 3 bloki w dół, stawia blok nad głową
  - czeka aż HP wróci do ustawionej liczby serc, potem się odkopuje i wychodzi pillarem
  - po wyjściu patrzy w wyznaczony kierunek
- **Hologram kierunku** w świecie (strzałka + nazwa strony świata)
- **HUD serc**: ile masz, ile masz maksymalnie teraz i ile można osiągnąć (limit 30), wybór rogu ekranu
- Ładne GUI z podglądem paska serc i progami ucieczki

## Klawisze (do zmiany w ustawieniach sterowania)

| Klawisz | Akcja |
|---|---|
| `G` | otwórz GUI |
| `H` | ustaw kierunek = tam gdzie patrzysz |

Konfiguracja zapisuje się w `config/anarchyauto.json`.

## Budowanie

Wymagane Java 21.

```
./gradlew build
```

Gotowy jar: `build/libs/anarchyauto-<wersja>.jar`. Wrzuć do `mods/` razem z Fabric Loader (>= 0.16.10) i Fabric API dla 1.21.4.

Po wrzuceniu na GitHub workflow `build` zbuduje jar automatycznie (zakładka *Actions* → artefakt `anarchyauto-jar`).

## Uwaga

Automatyzacja (AutoEat, kopanie, stawianie bloków) bywa zabroniona regulaminem serwerów. Używasz na własną odpowiedzialność.
