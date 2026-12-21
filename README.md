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
- Mesure C/N : écrire 1 dans le bit 3 de 0xD2E1 lance une mesure (~0,4 s) ; juste
  après un réglage le bit « prêt » est levé avec une valeur 0 (ignorée).
- **Au moins 2 s entre deux réglages** (`A850.MIN_RETUNE_S`, garde partagée entre
  processus). Reprogrammer le tuner (écritures I2C) juste après le verrouillage du
  réglage précédent fige le démod : il ne verrouille plus rien alors que l'AGC voit
  les multiplex, jusqu'au débranchement (`RECONNECT_USB` ne suffit pas). Le pilote
  Linux le signale (« AF9015 firmware does not like if it gets interrupted by I2C
  adapter request on some critical phases ») ; il n'enchaîne jamais aussi vite.
- **Et 2 s après tout verrouillage** (`A850.MIN_AFTER_LOCK_S`) : un canal qui verrouille
  *tard*, juste à l'expiration de l'attente, puis un réglage immédiat sur le canal
  suivant figent aussi le démod (vu en balayage). `A850.tune` relit le bit de verrou
  (0xD507 bit 6) avant de reprogrammer le tuner. Une fois figé, même le reset 0xAEFF
  n'est plus acquitté et la remise à zéro USB ne suffit pas : débrancher. L'interface
  le détecte (canaux connus sans porteuse, niveau correct) et attend le rebranchement.
- Ne jamais **écrire** dans les registres de mesure du démod (0xD2E1…) : lecture
  seule, cadence ≤ 1 lecture / 2 s comme Linux (`AF9013.read_status` met en cache).
- Ne pas appeler `AF9013.sleep()` (reset 0xAEFF) hors de la séquence Linux.

Référence : `a850/reference/linux_usbmon.txt` = capture USB du pilote noyau
(2 passes de dvbv5-scan, 10 réglages, tous verrouillés), lisible avec
`python tools/decode_usbmon.py a850/reference/linux_usbmon.txt --no-rc`.
Même format pour notre pilote : `A850_TRACE=/tmp/py.trace python a850/tv.py ...`
puis `python tools/decode_usbmon.py /tmp/py.trace`. C'est la séquence à reproduire
pour le portage Android.

Firmware : `A850_FW=4.95.0.0` ou `5.24.0.0` (sous-dossiers de `a850/firmware/`,
source palosaari.fi) ; par défaut `a850/firmware/dvb-usb-af9015.fw` (= 5.24.0.0).
Les deux fonctionnent ; le pilote Linux est surtout utilisé avec 4.95.0.0.

## Installation

### Windows
1. Installer le pilote **WinUSB** sur « A850 DVBT » avec [Zadig](https://zadig.akeo.ie).
2. ```powershell
   python -m venv .venv
   .\.venv\Scripts\python -m pip install -r requirements.txt
   ```

### Linux
```bash
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
# accès USB sans root
echo 'SUBSYSTEM=="usb", ATTR{idVendor}=="07ca", ATTR{idProduct}=="850a", MODE="0666"' \
  | sudo tee /etc/udev/rules.d/60-a850.rules
# empêcher le pilote noyau de prendre la clé (sinon il est détaché à l'ouverture)
echo 'blacklist dvb_usb_af9015' | sudo tee /etc/modprobe.d/a850.conf
sudo udevadm control --reload && sudo rmmod dvb_usb_af9015 2>/dev/null
# puis débrancher / rebrancher la clé
```

## Interface (mode Installateur + mode TV)

```bash
python server.py                   # ouvre http://127.0.0.1:8850/ (--host 0.0.0.0 pour le réseau)
```

- **Installateur** : cocher les canaux à surveiller (bouton « multiplex du site » =
  C26, C27, C35, C36, C46 pour Le Mans-Mayet). Pour chacun : niveau, C/N, **marge**
  (C/N − C/N requis par la modulation : 18,6 dB en 64-QAM 3/4, viser ≥ 6 dB), BER,
  paquets perdus, historique. Un seul canal coché = mesure continue pour le pointage,
  avec un bip optionnel (plus aigu et rapide quand la marge augmente).
- **TV** : recherche des chaînes (site ou bande complète), liste numérotée (NIT), guide
  des programmes (EIT, en cours / suivant / grille), lecture dans VLC, mpv, ffplay ou
  gst-play. Clavier : ↑ ↓, Entrée, + / − pour zapper, Échap.
- Chaque chaîne a son URL : `http://127.0.0.1:8850/stream/<sid>.ts` ;
  **playlist pour VLC** : `http://127.0.0.1:8850/playlist.m3u` (zapper avec N / P dans VLC,
  le serveur change de multiplex tout seul).
- Un seul tuner : la lecture passe avant la surveillance, qui reprend ensuite.
  Plusieurs chaînes du même multiplex peuvent être lues en même temps.

## Utilisation (depuis `a850/`)

```bash
python tv.py scan                  # balayage C21..C48
python tv.py scan --site mans      # multiplex du Mans-Mayet seulement
python tv.py tune c26              # mesure continue sur un canal (Ctrl+C)
python tv.py point                 # pointage : boucle sur les 5 multiplex
python tv.py record c26 -o r1.ts --seconds 30   # multiplex complet (~25 Mbit/s)
python tv.py channels                           # chaînes des 5 multiplex -> a850/channels.json
python tv.py watch "France 2"                   # regarde une chaîne (lecteur auto)
python tv.py watch "tf1" -o tf1.ts --seconds 60 # enregistre une seule chaîne (~5 Mbit/s)
python tv.py watch "Arte" -o - | mpv -          # ou vers n'importe quel lecteur
```

`watch` ne garde que les PID de la chaîne et réécrit la PAT (`a850/mpegts.py`) ;
nom exact ou partiel, insensible à la casse. Lecteur : mpv, vlc, ffplay, sinon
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

Repères DVB-T 64-QAM FEC 2/3–3/4 : C/N ≥ ~20 dB pour une marge correcte,
niveau idéal entre -65 et -35 dBm.

## Fichiers

- `a850/af9015.py` — protocole USB du bridge
- `a850/af9013.py` + `af9013_tables.py` — démodulateur
- `a850/mxl5005s.py` + `mxl5005s_gen.py` — tuner (`_gen` est **généré**)
- `a850/a850.py` — assemblage, `a850/tv.py` — outil en ligne de commande
- `a850/usb_stream.py` — lecture TS asynchrone ; `a850/mpegts.py` — PAT/PMT/SDT/NIT/EIT, filtre de chaîne
- `a850/server.py` (HTTP, API, flux) + `a850/receiver.py` (pilotage de la clé) + `a850/ui/index.html`
- `a850/channels.json`, `a850/epg.json` — chaînes trouvées et guide (générés)
- `tools/` — générateurs à partir des sources Linux (`a850/reference/linux/`),
  `decode_usbmon.py` (décodeur de traces), `capture_linux_usb.sh` et
  `test_linux_driver.sh` (comparaison avec le pilote noyau, nécessitent sudo)

Code dérivé des pilotes Linux (GPL-2.0) : af9015, af9013, mxl5005s.
