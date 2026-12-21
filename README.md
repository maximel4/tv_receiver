# tv_receiver — AVerMedia A850 (DVB-T) en espace utilisateur

Pilote USB en Python pur (pyusb) pour l'AVerMedia AVerTV Volar Black HD **A850**
(`07ca:850a`) : chargement du firmware, démodulateur AF9013, tuner MxL5003S/5005,
réglage et mesures de réception en temps réel. Objectif : outil de pointage
d'antenne, puis portage Android (API USB Host, sans root).

## Matériel

| Bloc | Puce | Accès |
|---|---|---|
| Bridge USB | Afatech AF9015 (firmware 8051 volatil, `firmware/dvb-usb-af9015.fw`) | EP 0x02/0x81 commandes, EP 0x84 flux TS |
| Démodulateur | AF9013 intégré (I2C 0x1c) | registres via le bridge |
| Tuner | MaxLinear MxL5003S (I2C 0x63, derrière la porte I2C du démod) | écritures seules |

EEPROM : quartz démod 28 MHz, tuner « MXL5005D » ; FI 36,125 MHz inscrite mais
fausse — la valeur réelle est **4,57 MHz** (correctif repris du pilote Linux).

> ⚠️ Ne jamais **lire** le tuner en I2C : il bloque le bus jusqu'à un débranchement.

Pièges constatés :
- **Ne pas** appeler `set_configuration()` ni `clear_halt()` sur une clé déjà configurée :
  l'hôte remet ses data toggles à zéro, pas le firmware 8051 → la 1re commande du
  lancement suivant est perdue (timeout). `AF9015` resynchronise au démarrage.
- Mesure C/N : le démod la fait seul ; 1re valeur ~4 s après un réglage (avant, le
  bit « prêt » de 0xD2E1 est levé avec une valeur 0, ignorée). Lecture seule, voir plus bas.
- **Au moins 2 s entre deux réglages** (`A850.MIN_RETUNE_S`, garde partagée entre
  processus). Reprogrammer le tuner (écritures I2C) juste après le verrouillage du
  réglage précédent fige le démod : il ne verrouille plus rien alors que l'AGC voit
  les multiplex, jusqu'au débranchement (`RECONNECT_USB` ne suffit pas). Le pilote
  Linux le signale (« AF9015 firmware does not like if it gets interrupted by I2C
  adapter request on some critical phases ») ; il n'enchaîne jamais aussi vite.
- **Et 2 s après tout verrouillage** (`A850.MIN_AFTER_LOCK_S`) : `A850.tune` relit le
  bit de verrou (0xD507 bit 6) avant de reprogrammer le tuner, au cas où un canal
  aurait verrouillé tard, juste à l'expiration de l'attente.
- **Blocage encore possible, cause inconnue** : vu 2 fois avec l'interface (au réglage
  suivant une session de flux), jamais reproduit ensuite (60 sessions enchaînées, avec
  et sans trace). Une fois figé, ni le reset 0xAEFF ni la remise à zéro USB ne le
  relancent : débrancher. L'interface le détecte (canaux connus sans porteuse alors
  que le niveau est bon) et rouvre la clé toute seule au rebranchement. Pour enquêter :
  relancer avec `A850_TRACE` et noter ce qui précédait.
- Ne jamais **écrire** dans 0xD2E1 (mesure C/N) : mort immédiate du démod. Les seules
  écritures de mesure sont celles de Linux (fenêtre BER 0xD385 / 0xD391). Lectures
  limitées à la cadence Linux, ≤ 1 / 2 s (`AF9013.read_status` met en cache).
- `AF9013.sleep()` (reset 0xAEFF) n'est pas utilisé ; il était innocent, cf. sa docstring.

Référence : `a850/reference/linux_usbmon.txt` = capture USB du pilote noyau
(2 passes de dvbv5-scan, 10 réglages, tous verrouillés), lisible avec
`python tools/decode_usbmon.py a850/reference/linux_usbmon.txt --no-rc`.
Même format pour notre pilote : `A850_TRACE=/tmp/py.trace python a850/tv.py ...`
puis `python tools/decode_usbmon.py /tmp/py.trace`. C'est la séquence à reproduire
pour le portage Android.

Firmware : `A850_FW=4.95.0.0` ou `5.24.0.0` (sous-dossiers de `a850/firmware/`,
source palosaari.fi) ; par défaut `a850/firmware/dvb-usb-af9015.fw` (= 5.24.0.0).
Les deux fonctionnent ; le pilote Linux est surtout utilisé avec 4.95.0.0.
**Si le module noyau `dvb_usb_af9015` est chargé**, c'est lui qui charge *son* firmware
(`/lib/firmware/dvb-usb-af9015.fw`) au branchement : on démarre alors « déjà à chaud »
et `A850_FW` est sans effet. La version réellement chargée s'affiche à l'ouverture
(« Firmware AF9015 x.y.z.w »).

## Installation

Python ≥ 3.9 ; seule dépendance : `pyusb` (+ `libusb-package` sous Windows, qui
fournit `libusb-1.0.dll`).

### Windows
1. Brancher la clé, puis avec [Zadig](https://zadig.akeo.ie) : *Options → List All
   Devices*, choisir **« A850 DVBT »** (USB ID `07CA 850A`), pilote **WinUSB**,
   *Replace Driver*. Pas de pilote noyau à détacher ni de firmware préchargé : notre
   code charge le firmware à chaque branchement (`a850/firmware/`).
2. ```powershell
   python -m venv .venv
   .\.venv\Scripts\python -m pip install -r requirements.txt
   cd a850
   ..\.venv\Scripts\python server.py
   ```
3. Lecteur : [VLC](https://www.videolan.org) (trouvé dans `Program Files` même hors
   du PATH) ou mpv. Les scripts `tools/*.sh` (comparaison avec le pilote noyau) sont
   propres à Linux.

Non testé sous Windows à ce jour : chargement du firmware à froid, lecture asynchrone
(`usb_stream.py` passe par le backend libusb de pyusb, compatible WinUSB).

### Linux
```bash
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
# 1) INDISPENSABLE : accès USB sans root (sinon /dev/bus/usb/... est root:root 0664,
#    on ne peut ni ouvrir la clé ni détacher le pilote noyau)
echo 'SUBSYSTEM=="usb", ATTR{idVendor}=="07ca", ATTR{idProduct}=="850a", MODE="0666"' \
  | sudo tee /etc/udev/rules.d/60-a850.rules
sudo udevadm control --reload
# 2) CONSEILLÉ : écarter le pilote noyau. Sans lui on le détache à l'ouverture, mais il
#    a déjà chargé son propre firmware et initialisé la clé à sa façon.
echo 'blacklist dvb_usb_af9015' | sudo tee /etc/modprobe.d/a850.conf
sudo rmmod dvb_usb_af9015 2>/dev/null
# puis débrancher / rebrancher la clé
```
Le blacklist n'empêche qu'un chargement automatique : après un `modprobe` manuel
(`tools/test_linux_driver.sh`), refaire `sudo rmmod dvb_usb_af9015`.

## Interface (mode Installateur + mode TV)

```bash
python server.py                   # depuis a850/ ; ouvre http://127.0.0.1:8850/ (--host 0.0.0.0 pour le réseau)
```

- **Installateur** : cocher les canaux à surveiller (bouton « multiplex du site » =
  C26, C27, C35, C36, C46 pour Le Mans-Mayet). Pour chacun : niveau, C/N, **marge**
  (C/N − C/N requis par la modulation : 18,6 dB en 64-QAM 3/4, viser ≥ 6 dB), BER,
  paquets perdus, historique. Un seul canal coché = mesure continue pour le pointage,
  avec un bip optionnel (plus aigu et rapide quand la marge augmente).
- **TV** : recherche des chaînes (site ou bande complète), liste numérotée (NIT), guide
  des programmes (EIT, en cours / suivant / grille), lecture dans VLC (une seule
  fenêtre, réutilisée au zapping), mpv, ffplay ou gst-play.
  Clavier : ↑ ↓, Entrée, + / − pour zapper, Échap.
- Chaque chaîne a son URL : `http://127.0.0.1:8850/stream/<sid>.ts` ;
  **playlist pour VLC** : `http://127.0.0.1:8850/playlist.m3u` (zapper avec N / P dans VLC,
  le serveur change de multiplex tout seul).
- Un seul tuner : la lecture passe avant la surveillance, qui reprend ensuite.
  Plusieurs chaînes du même multiplex peuvent être lues en même temps.

## Android (`android/`)

Appli autonome, **sans root** : la clé se branche en USB-OTG (adaptateur USB-C/micro-USB
→ USB-A, téléphone avec « USB host »). Même pilote, même interface que sur PC :

- pilote porté en Kotlin (`driver/`, `tuner/`), USB par l'API Android USB Host :
  `bulkTransfer` pour les commandes, `UsbRequest.queue` (16 requêtes en vol) pour le flux TS ;
  firmware 4.95 chargé à froid depuis l'APK (même fichier que `a850/firmware/4.95.0.0/`) ;
- même récepteur (`Receiver.kt` ← `receiver.py`), même serveur local sur
  `127.0.0.1:8850` (`WebServer.kt` ← `server.py`) et **même page** (`a850/ui/index.html`,
  affichée dans une WebView) : modes Installateur et TV identiques ;
- lecture par **libVLC** intégré (H.264 + E-AC-3) : toucher (ou glisser depuis le bord
  gauche, touche ←) ouvre le **volet des chaînes** avec le programme en cours ; glisser vers
  le haut / bas (↑ ↓, CH+ / CH−) zappe ; en haut à droite, l'état de la lecture (réglage,
  chargement, débit et marge, erreur) ; en bas, la chaîne, le programme et le suivant ;
- clé branchée → Android propose d'ouvrir l'appli (et donne l'accès USB) ; sinon l'appli
  demande l'autorisation. Démod figé détecté comme sur PC : rebrancher la clé.

Compilation (JDK 17+ ; celui d'Android Studio convient, SDK dans `local.properties`) :

```bash
cd android && ./gradlew assembleDebug        # -> app/build/outputs/apk/debug/app-debug.apk (ARM, ~95 Mo)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Le port USB du téléphone étant pris par la clé, déboguer en **ADB sans fil**
(Options pour les développeurs → Débogage sans fil, puis `adb pair` / `adb connect`) ;
journal : `adb logcat -s A850`.

**Exactitude du port** — tests JVM (`./gradlew testDebugUnitTest`) :
- `GoldenTest` : le pilote Kotlin envoie **exactement les mêmes paquets USB** que le
  pilote Python (validé sur la clé), contre une fausse clé déterministe : ouverture,
  réglages 514 / 522 / 858 MHz, statut, flux ; et les registres du tuner pour les 49
  canaux × 3 largeurs de bande. Références : `python3 tools/golden_a850.py` ;
- `MpegTsTest` : sur des captures réelles (non versionnées) la lecture des tables
  (chaînes, numéros, guide, filtre) est identique à `mpegts.py` :
  `python3 tools/golden_mpegts.py x.ts > x.ts.golden`, puis
  `./gradlew testDebugUnitTest -Ptnt.captures=<dossier des .ts et .ts.golden>`.

Le calcul des registres du tuner (`tuner/Mxl5005sGen.kt`) est **généré** depuis
`a850/mxl5005s_gen.py` (`python3 tools/py2kt_mxl5005s.py`), les tables du démod
(`driver/Af9013Tables.kt`) depuis `af9013_tables.py` (`tools/py2kt_af9013_tables.py`).

## Utilisation (depuis `a850/`)

```bash
python tv.py scan                  # balayage C21..C48
python tv.py scan --site mans      # multiplex du Mans-Mayet seulement
python tv.py tune c26              # mesure continue sur un canal (Ctrl+C)
python tv.py point                 # pointage : boucle sur les 5 multiplex
python tv.py record c26 -o r1.ts --seconds 30   # multiplex complet (~25 Mbit/s)
python tv.py channels                           # chaînes des 5 multiplex -> channels.json (partagé avec l'interface)
python tv.py watch "France 2"                   # regarde une chaîne (lecteur auto)
python tv.py watch "tf1" -o tf1.ts --seconds 60 # enregistre une seule chaîne (~5 Mbit/s)
python tv.py watch "Arte" -o - | mpv -          # ou vers n'importe quel lecteur
```

`watch` ne garde que les PID de la chaîne et réécrit la PAT (`a850/mpegts.py`) ;
nom exact ou partiel, insensible à la casse. Lecteur : vlc, mpv, ffplay, sinon
`gst-play-1.0` (installé par défaut ; flags `0x613` = sans sous-titres DVB, qui
bloquent playbin, avec désentrelacement — les chaînes HD sont en 1080i).
Au Mans : 28 chaînes (TF1, France 2, M6, Arte, BFM TV, France 3 Pays de la Loire,
Le Mans TV…), vidéo H.264, son E-AC-3 ou MPEG-1 Layer II, sous-titres DVB.

Le flux est lu en **asynchrone** (`a850/usb_stream.py`, 16 transferts libusb en vol) :
en lecture synchrone la petite FIFO de la clé déborde entre deux requêtes (~1 % de
blocs perdus, H.264 indécodable). Ordre imposé : `stream(True)` avant de soumettre
les transferts, arrêt du lecteur avant `stream(False)` (`A850.ts_stream()`).

Colonnes : `LOCK` (flux MPEG décodable) / `TPS` (porteuse accrochée seulement) /
`---` ; niveau estimé en dBm ; AGC RF/FI brutes ; C/N en dB ; BER après Viterbi ;
UCB = paquets non corrigés (> 0 = pixellisation).

Repères (TNT française : 64-QAM, FEC 3/4) : C/N requis 18,6 dB, viser ≥ 24,6 dB
(marge ≥ 6 dB, comme l'interface) ; niveau idéal entre -65 et -35 dBm.

## Fichiers

- `a850/af9015.py` — protocole USB du bridge
- `a850/af9013.py` + `af9013_tables.py` — démodulateur
- `a850/mxl5005s.py` + `mxl5005s_gen.py` — tuner (`_gen` est **généré**)
- `a850/a850.py` — assemblage, `a850/tv.py` — outil en ligne de commande
- `a850/tnt.py` — commun à tv.py et à l'interface (émetteurs, C/N requis, channels.json, lecteurs)
- `a850/usb_stream.py` — lecture TS asynchrone ; `a850/mpegts.py` — PAT/PMT/SDT/NIT/EIT, filtre de chaîne
- `a850/server.py` (HTTP, API, flux) + `a850/receiver.py` (pilotage de la clé) + `a850/ui/index.html`
- `a850/channels.json`, `a850/epg.json` — chaînes trouvées et guide (générés, propres au lieu de réception)
- `a850/probe.py` (descripteurs, EEPROM -> eeprom.bin), `a850/eeprom.py` (décodage), `a850/load_fw.py`
- `android/` — appli Android (voir plus haut)
- `tools/` — générateurs (Python et Kotlin) à partir des sources Linux (`a850/reference/linux/`),
  `decode_usbmon.py` (décodeur de traces), `capture_linux_usb.sh` et
  `test_linux_driver.sh` (comparaison avec le pilote noyau, nécessitent sudo)

Code dérivé des pilotes Linux (GPL-2.0) : af9015, af9013, mxl5005s.
