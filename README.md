# Piller-appen

[![Bygg APK](https://github.com/felixarvid2/Piller-appen/actions/workflows/build.yml/badge.svg)](https://github.com/felixarvid2/Piller-appen/actions/workflows/build.yml)
[![Senaste release](https://img.shields.io/github/v/release/felixarvid2/Piller-appen)](https://github.com/felixarvid2/Piller-appen/releases/latest)

En liten Android-app för när du är förkyld och inte minns när du tog den senaste Alvedonen.
Tryck på medicinen du tog. Appen visar hur länge du ska vänta och skickar en notis när du får ta
den igen.

**[Ladda ner Piller-appen.apk](https://github.com/felixarvid2/Piller-appen/releases/latest/download/Piller-appen.apk)** (Android 8.0 eller senare)

<p>
  <img src="docs/bilder/ljust.png" width="300" alt="Piller-appen i ljust läge: Paracetamol kan tas om 2 h 14 min och Ipren kan tas nu">
  <img src="docs/bilder/morkt.png" width="300" alt="Samma vy i mörkt läge">
</p>

## Det här gör appen

- **Ett tryck per dos.** Varje medicin har ett eget kort med knappen *Jag tog en nu*. Glömde du
  registrera dosen väljer du *Annan tid* och ställer in klockslaget.
- **Nedräkning.** Kortet visar väntetiden med stora siffror och klockslaget när medicinen kan tas
  igen. Medan tiden går fylls kortet från vänster med medicinens färg. När hela kortet är färgat
  står det *Kan tas nu*.
- **Dygnsgräns.** Kapslarna på kortet visar hur många doser du tagit de senaste 24 timmarna och hur
  många som är kvar. Efter fyra
  paracetamol visar den när den äldsta dosen är ett dygn gammal, även om 4 timmar redan har gått.
- **Notis.** När väntetiden är slut kommer *Nu kan du ta Paracetamol igen*. Larmet är exakt och
  fungerar när telefonen sover. Efter en omstart läggs larmen tillbaka. En notis som missades
  medan telefonen var avstängd visas i efterhand (upp till 12 timmar).
- **Varning.** Försöker du registrera en dos för tidigt frågar appen först. En dos du registrerat
  av misstag kan du ångra direkt i rutan längst ner, via ⋮ på kortet eller i historiken.
- **Egna mediciner.** Lägg till nässpray, hostmedicin eller något annat med egen väntetid, dygnsgräns
  och färg. Tiderna för Paracetamol och Ipren går också att ändra.
- **Uppdateringar.** Vid varje start frågar appen GitHub efter senaste releasen. Finns en nyare
  version visas en ruta med knappen *Ladda ner*.

All data stannar på telefonen. Appen använder internet bara för att leta efter nya versioner.

## Förinlagda mediciner

| Medicin | Minst mellan doser | Högst per dygn |
|---|---|---|
| Paracetamol (Alvedon, Panodil) | 4 h | 4 doser, 4 g |
| Ipren (ibuprofen) | 4 h | 3 doser à 400 mg, 1200 mg |

Tiderna gäller vuxna och kommer från bipacksedlarna på FASS. Där står 4–6 timmar mellan doserna
och appen använder den kortaste tiden. Vill du hellre ha 6 timmar ändrar du det under ⋮ →
*Ändra*. Följ alltid bipacksedeln eller det din läkare har sagt. Appen ersätter ingen
medicinsk rådgivning.

Källor: [Ipren, produktresumé (Läkemedelsverket)](https://docetp.mpa.se/LMF/Ipren%20film-coated%20tablet%20SmPC_09001bee807a4bcf.pdf),
[Alvedon, bipacksedel (FASS)](https://fass.se/product/19581115000027/pl).

## Installera

1. Öppna länken till [Piller-appen.apk](https://github.com/felixarvid2/Piller-appen/releases/latest/download/Piller-appen.apk)
   på telefonen.
2. Öppna den nedladdade filen. Första gången frågar Android om webbläsaren får installera appar
   från okända källor. Svara ja.
3. Starta appen och tillåt notiser.

Nya versioner installeras ovanpå den gamla. Historiken och dina egna mediciner finns kvar.

## Utveckling

Appen är skriven i Kotlin med Jetpack Compose och Material 3. Den behöver inga andra bibliotek än
AndroidX.

```
./gradlew testDebugUnitTest assembleRelease
```

APK-filen hamnar i `app/build/outputs/apk/release/app-release.apk`. Alla byggen signeras med
`app/debug.keystore` (lösenord `android`). Med samma nyckel överallt går en ny version att
installera över en gammal. Eftersom repot är publikt skyddar nyckeln inte mot att någon annan bygger
en app med samma signatur.

| Fil | Innehåll |
|---|---|
| `DoseLogic.kt` | Nästa tillåtna tid (intervall och dygnsgräns) och varningar |
| `Store.kt` | Sparar mediciner och doser, standardmedicinerna |
| `Reminders.kt` | Larm via AlarmManager, notiser, omstart |
| `Updates.kt` | Hämtar senaste releasen från GitHub och jämför versioner |
| `PillerApp.kt` | Appens tillstånd och dialogrutor |
| `HomeScreen.kt`, `MedicineCard.kt`, `Dialogs.kt` | Gränssnittet |
| `Theme.kt` | Färger, typsnitt och former |
| `Format.kt` | Klockslag och tidslängder på svenska |

Testerna ligger i `app/src/test` och körs vid varje push av arbetsflödet *Bygg APK*.
`ScreenshotTest.kt` ritar appen i ljust och mörkt läge. Bilderna sparas i `app/build/skarmbilder`
och som artefakten `skarmbilder` på varje bygge.

Typsnittet är [Familjen Grotesk](https://github.com/Familjen-Sthlm/Familjen-Grotesk), licensierat
under [SIL Open Font License](docs/licenser/FamiljenGrotesk-OFL.txt).

## Göra en release

1. Höj `versionName` och `versionCode` i `app/build.gradle.kts`.
2. Skriv vad som är nytt i `docs/releases/vX.Y.Z.md`, till exempel `docs/releases/v1.2.0.md`.
3. Pusha till `main`.

Arbetsflödet *Release* kör då testerna, bygger APK-filen och skapar releasen `vX.Y.Z` med
`Piller-appen.apk` bifogad. Stämmer inte `versionName` med filnamnet avbryts det. Ändrar du en
befintlig notes-fil uppdateras den releasen. Appen hittar den nya versionen nästa gång den startar.
