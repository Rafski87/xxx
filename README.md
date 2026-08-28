# Dzienny Licznik v1

Prosta, offline'owa aplikacja Android (Kotlin + Jetpack Compose + Room) do zliczania
zarobionych/wydanych kwot. Wersja 1 — bez OCR (ML Kit dojdzie w wersji 2, jeśli ta
wersja zadziała bez problemów).

## Status: NIEPRZETESTOWANY kod źródłowy

**Ważne, żeby nie powtórzyć poprzednich doświadczeń:** ten kod nie został przeze mnie
skompilowany ani uruchomiony — moje środowisko nie ma dostępu do Android SDK / serwerów
Google. To jest kompletny, napisany od zera projekt Gradle, ale realny dowód, że działa,
pojawi się dopiero jako zielony ✅ w zakładce **Actions** na Twoim GitHubie, po pierwszym
pushu — albo jako błąd kompilacji, który mi wkleisz, a ja go naprawię.

## Funkcje w tej wersji

- Dodawanie (+) i odejmowanie (−) kwoty
- Aktualna suma na górze ekranu
- Notatka do każdej operacji
- Historia operacji z datą i godziną
- Edycja i usuwanie pojedynczej operacji
- Filtr "od dnia do dnia" (format dd.MM.rrrr)
- Reset danych — tylko po potwierdzeniu w oknie dialogowym
- Eksport wybranego zakresu do CSV (przez systemowe okno "Udostępnij")
- Wszystko zapisywane lokalnie w Room (SQLite), offline

## Stack techniczny

- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3 (celowo NIE najnowsze AGP 9.x — to nowa gałąź z dużymi
  zmianami w skryptach budowania; 8.7.3 jest sprawdzone i szeroko udokumentowane, co
  zmniejsza ryzyko nieznanych błędów kompilacji)
- Gradle 8.9
- Jetpack Compose (BOM 2024.12.01), Material 3
- Room 2.6.1 (KSP, nie kapt)
- minSdk 29 (Android 10), targetSdk/compileSdk 34
- Package: `pl.rafski.dziennylicznik`

## Jak to skompilować przez GitHub Actions (Twój wybór)

1. Stwórz na swoim koncie GitHub nowe, puste repozytorium (np. `dziennylicznik`).
2. Wgraj do niego całą zawartość tego folderu (przez GitHub Desktop, `git push`, albo
   przeciągając pliki w przeglądarce).
3. Wejdź w zakładkę **Actions** w repozytorium — workflow `Build APK` uruchomi się
   automatycznie po pierwszym pushu do brancha `main`.
4. Po zakończeniu (kilka minut) w tym samym uruchomieniu, w sekcji **Artifacts**,
   pojawi się plik `DziennyLicznik-debug-apk` — to jest Twój prawdziwy, skompilowany
   APK do pobrania i zainstalowania na Galaxy S24 Ultra.
5. Jeśli workflow zakończy się na czerwono — skopiuj mi log błędu z Actions, naprawię
   kod i wgrasz ponownie.

## Jak otworzyć w Android Studio (opcjonalnie, do dalszej edycji)

Ten projekt nie zawiera plików `gradlew` / `gradle-wrapper.jar` (to plik binarny,
którego nie mogłem wygenerować bez dostępu do serwerów Gradle). Android Studio przy
pierwszym otwarciu projektu samo zaproponuje dodanie wrappera — zgódź się, albo:
`File → menu Gradle → "Add Gradle Wrapper"`. Wymagany JDK: 17.

## Czego brakuje / co jest świadomie uproszczone w v1

- Brak OCR / ML Kit (planowane w v2, jeśli ta wersja przejdzie testy)
- Filtr dat oparty o proste pole tekstowe (dd.MM.rrrr), nie natywny DatePicker —
  prostsze, mniej podatne na błędy kompilacji w pierwszej iteracji
- Brak ikony aplikacji w wysokiej rozdzielczości — jest prosty wektorowy placeholder
- Brak testów jednostkowych

## Następny krok

Po tym, jak potwierdzisz zielony build w GitHub Actions i przetestujesz APK na
telefonie, przechodzimy do LoopAlarm PRO.
