# Visualsy+ (Fabric, Minecraft 1.21.4)

Etap 1 + 2: ClickGUI z configami i zmianą fontu, komendy `/aura config ...`, moduły Combat, HUD, Custom Crosshair.

## Jak zbudować jara
**GitHub Actions (polecane):** wrzuć ten folder do repo -> zakładka Actions -> `build` -> artefakt `visualsy-plus` (jar).
**Lokalnie:** JDK 21 + Gradle 8.12:  `gradle build`  -> `build/libs/visualsy-plus-0.3.0.jar`
Wymagane: Fabric Loader >= 0.16, Fabric API, MC 1.21.4. Mod jest client-only.

## Sterowanie
- **Right Shift** - ClickGUI (LPM: włącz/wyłącz moduł, PPM: ustawienia; w ustawieniach LPM/PPM zmienia tryb, suwaki przeciągasz)
- Zakładka **HUD -> Edit HUD positions** (albo Settings) - przeciąganie elementów HUD
- `/aura gui`
- `/aura config share` - kopiuje kod do schowka (zapisuje tylko wartości różne od domyślnych, więc jest krótki)
- `/aura config load <kod>` albo samo `/aura config load` - wczytuje kod ze schowka (czat ma limit 256 znaków)
- `/aura config save <nazwa>`, `/aura config use <nazwa>`, `/aura config delete <nazwa>`, `/aura config list`
- Pliki: `config/visualsy_plus/current.json` i `config/visualsy_plus/configs/*.json`

## Moduły
Combat: Hit Marker, Damage Numbers, Hit particles, Hit Bubbles, Target ESP, Totem pop, Hit Color, Hitbox Customizer
HUD: Hud Style, Watermark, Target HUD (3 layouty + opcje), Potions, Cooldowns, Combo Counter, Cooldown Ring, Custom Crosshair

## Własny font
W ClickGUI -> Settings -> GUI font -> "Custom". Domyślnie wskazuje na font `uniform`. Żeby dać własny, zrób resource pack
z plikiem `assets/visualsy_plus/font/custom.json` (provider `ttf` + plik `.ttf`).

## Etap 3 (jeszcze nie zrobiony)
Kill efekty (+ tung tung sahur), pelerynki na elytrze, Player Animations, Custom Sky, Cinematic Text, więcej saturation, optymalizacja FPS, ranga Discord.


## Etap 3 (dodane)
Kill Effect (w tym Tung Tung Sahur), Hit Sounds, Jump Circles/Particles, Ambient Particles, Trails, Halo, China Hat, Atmosphere, Custom Sky, Aspect Ratio, Fullbright, Swing Animations, Hurt Cam, Performance, Cinematic Text (`/aura cinematic <tekst>`).
Nie zrobione: Motion Blur, Color Saturation (shader), pelerynki na elytrze, Player Animations, ranga Discord (wymaga serwera).

## v0.2 - przebudowa wizualna
- ClickGUI: animacja otwarcia, płynny scroll, **wyszukiwarka** (po prostu pisz), poświata włączonych modułów, gradientowe logo.
- HUD: nowe szkło (cień, gradient, ramka, gradientowa linia), styl **Neon**, kolorowy Watermark (FPS/ping), Target HUD z pop-in i śladem obrażeń, paski czasu w Potions, pasek czasu i kolory tierów w Combo, gładszy Cooldown Ring.
- Świat: Target ESP z kometami (+ tryby Dashed, Cylinder), glow na ringach/Halo, China Hat z gradientem, Trails z gradientem i trybem Ribbon, **Shockwave** po zabójstwie, **Vignette** w Color Saturation.
- Hit Marker rozszerza się z białym błyskiem, Damage Numbers rosną z obrażeniami, płynniejsze floating texty.

## v0.2 - nowe moduły HUD
Info HUD (XYZ, kierunek, prędkość), Armor HUD (pancerz + % wytrzymałości), Item Counter (totemy, kryształy, perły, gapple), Keystrokes (WASD + spacja), Low Health Warning (pulsujące czerwone krawędzie przy niskim HP). Wszystkie przeciągasz w HUD -> Edit HUD positions.
Dodatkowo: CPS Counter, Clock (czas realny + w grze), Nearby Players (najbliżsi gracze z HP i dystansem), Session Stats (trafienia, zabójstwa, najlepsze combo).
Układ HUD: domyślne pozycje nie nakładają się (lewa kolumna / prawa kolumna / klawisze na dole). Jeśli masz stary zapis pozycji: ClickGUI -> HUD -> "Reset HUD layout to defaults" albo klawisz L w edytorze HUD. Motywy kolorów: ClickGUI -> Click GUI -> Colour theme.
Compass (pasek kierunków na górze ekranu) i Death Point (po śmierci: współrzędne na czacie, wiązka światła w miejscu śmierci i dystans na ekranie).


## v0.3 - Cosmetics + emotki (nowa zakładka "Cosmetics" w ClickGUI)
Wszystko jest rysowane po stronie klienta (line-art w stylu reszty moda), więc widzisz to tylko Ty. Każdy moduł ma przełącznik
"Other players" - wtedy rysuje to samo także na innych graczach (u nich nic się nie zmienia, widzisz to tylko Ty).
Cosmetics widać w trzeciej osobie (w pierwszej osobie nie rysują się na Tobie). Ukrywają się podczas lotu na elytrze, pływania i czołgania.
- **Wings** - style: Angel, Bat, Butterfly, Fairy. Rozmiar, kąt rozłożenia, machanie (Off / w powietrzu / zawsze), gradient, glow, kolor.
- **Cape** - kołysząca się peleryna (rusza się przy bieganiu, uniku w bok i spadaniu). Wzory: Grid, Stripes, Dense mesh; szerokość, długość, gradient.
- **Ears** - Cat, Rabbit, Fox, Bear, Mouse, Elf, Devil horns. Rozmiar, pochylenie, opadanie (królik), drganie, ruch przy skokach, kolor środka ucha.
- **Tail** - Cat, Fox (biała końcówka), Bunny (pompon), Devil (grot). Rozmiar, merdanie.
- **Emotes** - 12 emotek nad głową (serce, uśmiech, smutek, złość, GG, czaszka, gwiazda, nuta, xD, cool, ogień, zzz) z animacją i cząsteczkami.
  Klawisz **B** otwiera koło emotek (klik albo 1-9, 0, -, =), albo `/aura emote <nazwa>` (np. `/aura emote heart`). Klawisz zmienisz w Controls.


## v0.4 - przezroczyste GUI + Spotify
- **ClickGUI** przebudowane: czarne, przezroczyste "szkło" (widać grę pod spodem), wąski pasek ikon po lewej (nazwa zakładki po najechaniu),
  karty modułów w dwóch kolumnach (ikona, nazwa, opis, `>` = ustawienia, biały przełącznik), licznik `5/15`, wyszukiwarka i przycisk zamknięcia.
  Na małym oknie / dużym GUI scale okno samo się zmniejsza, a karty przechodzą w jedną kolumnę.
- **Music HUD** (HUD -> Music): czarna kapsuła na górze ekranu, wjeżdża gdy puścisz muzykę w Spotify. Tytuł + wykonawca, equalizer, czas i pasek postępu.
  Ustawienia: Spotify only, Center on screen, Equalizer, Show time, Progress bar, Hide after pause.
  Pozycję zmienisz w HUD -> Edit HUD positions (wyłącz "Center on screen", jeśli chcesz przesuwać też w poziomie).
- **Zakładka Music** w ClickGUI: pełny odtwarzacz (płyta, tytuł, pasek, przyciski prev / play-pause / next) + ustawienia paska.
- Komendy: `/aura music playpause`, `/aura music next`, `/aura music prev`.
- Jak to działa: Windows - systemowa sesja multimediów (ukryty PowerShell, bez żadnych bibliotek); macOS - AppleScript; Linux - `playerctl`.
  Działa z aplikacją Spotify (desktop). Spotify w przeglądarce widać po wyłączeniu "Spotify only".

## v0.5
- **Duch `n_2_`**: `/aura player ghost` (działa też literówka `/aura playet ghost`) tworzy fałszywego gracza z czarnym skinem i odwróconym krzyżem.
  Istnieje tylko w Twoim kliencie - do serwera nic nie leci, więc inni go nie widzą. Stoi 4 kratki przed Tobą i cały czas na Ciebie patrzy.
  Nie ma go w tabie, nie da się go uderzyć ani kliknąć (atak jest blokowany po stronie klienta). Usunięcie: `/aura player remove`.
  Tekstura: `assets/visualsy_plus/textures/entity/ghost.png` (64x64, odtworzona z podglądu - możesz podmienić na swój skin).
- **Edytor crosshaira**: HUD -> "Crosshair editor (live preview)", ustawienia Custom Crosshair -> "Open crosshair editor" albo `/aura crosshair`.
  Podgląd x3 na żywo z wyborem tła (ciemne / jasne / trawa / niebo), 6 presetów, suwaki z dokładnym dostrajaniem kółkiem myszy,
  PPM = reset wartości, przełącznik włączenia i "Reset all". Zmiany zapisują się same.
- **Styl paneli HUD** jak na filmie: prawie czarne, zaokrąglone (promień 6), cienka biała ramka, bez kolorowej linii (włączysz ją w Hud Style -> Accent line).


## v0.6 - nowy wygląd GUI (styl "Lumen") + kolory z filmiku
- **ClickGUI**: ciemne szkło z jasną ramką, pasek boczny z ikonami (logo-słońce na górze, ustawienia i avatar na dole), nagłówek z licznikiem `5/15`,
  wyszukiwarka z hintem `Tab`, przycisk gwiazdki (pokazuje tylko włączone moduły) i `x`. Karty w 2 kolumnach: ikona, nazwa, opis,
  **pole klawisza**, `>` (ustawienia) i przełącznik.
- **Klawisze modułów**: kliknij pole `[-]` na karcie -> wciśnij klawisz (Backspace/Delete = wyczyść, Esc = anuluj, PPM na polu = wyczyść).
  W grze ten klawisz włącza/wyłącza moduł (komunikat nad paskiem). Bindy zapisują się w configu.
- `Tab` w GUI przełącza na następną zakładkę (Shift+Tab - poprzednią).
- **Lodowy motyw** (z filmiku): domyślny akcent to jasny błękit (Colour theme -> `Ice`).
- **HUD Style -> Frost** (nowy domyślny): niebiesko-szare szkło z jasną krawędzią; panele z tytułem i akcentowym podkreśleniem.
- **Hot Keys** (HUD): panel z listą modułów, które mają przypisany klawisz (włącz w zakładce HUD). **Potions** ma teraz tytuł (opcja `Title`).


## v0.7 - nowe ClickGUI (osobne panele jak w reference screenie)
- Sześć osobnych, szklanych paneli obok siebie: **Combat, HUD, Animations, Sound, World, Client** (ikona, nazwa, licznik modułów).
  Cały układ sam się skaluje, gdy okno / GUI scale jest za małe.
- Wiersz modułu: nazwa, `>` (ustawienia) i przełącznik. Włączone moduły mają jaśniejsze tło i biały pasek z lewej.
  **LPM** = włącz/wyłącz, **PPM** albo `>` = ustawienia, **ŚPM** (kółko) = przypisz klawisz (Backspace czyści).
- Ustawienia rozwijają się pod modułem: lista trybów z kropkami (radio), suwaki (kółko myszy + **Shift** = dokładne dostrojenie, PPM = reset),
  checkboxy. Przycisk "Reset to defaults" na dole każdego modułu.
- **Panele przeciągasz** za nagłówek, kółko myszy przewija panel pod kursorem (pozycje są pamiętane do końca sesji).
- Prawy górny róg: **Configs** (zapisz / kopiuj kod / wklej kod / reset + lista zapisanych configów: LPM wczytaj, PPM usuń) i pole **"Type to filter..."**
  (po prostu pisz - filtruje moduły i ich ustawienia we wszystkich panelach).
- Client -> `Click GUI` (czcionka, motyw, kolor), `Performance` i grupa `Cosmetics` (Wings, Cape, Ears, Tail, Emotes).
  HUD -> `Hud Style` ma też "Edit HUD positions" i "Reset HUD layout"; `Music` ma mini-odtwarzacz (prev / play / next).
