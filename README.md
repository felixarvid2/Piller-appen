# Piller-appen

En enkel Android-app som håller koll på när du tog en förkylningsmedicin och säger till
med en notis när du får ta den igen.

- **Paracetamol** (Alvedon, Panodil m.fl.): minst 4 h mellan doser, högst 4 doser per dygn.
- **Ipren** (ibuprofen): minst 4 h mellan doser, högst 3 doser à 400 mg (1200 mg) per dygn.
- Lägg till egna mediciner (t.ex. nässpray) med eget intervall och egen dygnsgräns.

Värdena är allmänna riktlinjer för vuxna enligt bipacksedlarna (4–6 h mellan doserna).
Följ alltid bipacksedeln eller det din läkare sagt. Du kan ändra tiderna för varje medicin i appen.

## Så fungerar det

1. Tryck **Jag tog en nu** på medicinen du tog (eller **Annan tid** om du glömde registrera den).
2. Kortet visar hur länge du ska vänta och vilken tid du kan ta nästa dos.
   Dygnsgränsen räknas med: har du tagit max antal doser senaste 24 h visas när den äldsta dosen
   har fallit ur fönstret.
3. När väntetiden är slut kommer en notis: *”Nu kan du ta Paracetamol igen”*.
4. Tar du en dos för tidigt varnar appen innan den registreras. Ångra går att göra direkt i
   snackbaren, via ⋮ på kortet eller i historiken.

Notiserna läggs om automatiskt efter omstart av telefonen. All data sparas bara lokalt på telefonen.

## Installera

1. Öppna senaste releasen på telefonen:
   <https://github.com/felixarvid2/Piller-appen/releases/latest/download/Piller-appen.apk>
   (eller fliken **Releases** i repot).
2. Öppna APK-filen och tillåt installation från okänd källa.
3. Tillåt notiser när appen frågar.

Android 8.0 eller senare krävs.

## Uppdateringar

Appen frågar GitHub efter senaste releasen varje gång den startar. Du kan också välja
**⋮ → Sök efter uppdatering**. Finns en nyare version visas en ruta med knappen **Ladda ner**.
Öppna den nedladdade filen så installeras den ovanpå den gamla versionen, och historiken finns kvar.

## Göra en release

1. Höj `versionName` (och `versionCode`) i `app/build.gradle.kts`.
2. Lägg till `docs/releases/vX.Y.Z.md` med vad som är nytt.
3. Pusha. Arbetsflödet *Release* kör testerna, bygger APK:n, skapar releasen `vX.Y.Z` och bifogar
   `Piller-appen.apk`. Om du ändrar en befintlig notes-fil uppdateras den releasen.

## Bygga själv

```
./gradlew testDebugUnitTest assembleRelease
```

APK:n hamnar i `app/build/outputs/apk/release/app-release.apk`. Den är signerad med
`app/debug.keystore` (lösenord `android`), en nyckel som bara används för den här appen. Alla
byggen signeras med samma nyckel, så en ny version kan installeras ovanpå den gamla utan att
historiken försvinner.

## Kod

| Fil | Innehåll |
|---|---|
| `DoseLogic.kt` | Beräknar nästa tillåtna tid (intervall + dygnsgräns) och varningar |
| `Store.kt` | Sparar mediciner och doser, standardmediciner |
| `Reminders.kt` | Larm (AlarmManager), notiser, omschemaläggning efter omstart |
| `MainActivity.kt` | Gränssnittet (Jetpack Compose, Material 3) |
| `Updates.kt` | Kollar senaste releasen på GitHub |
| `Format.kt` | Tider och tidslängder på svenska |
