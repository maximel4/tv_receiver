#!/bin/bash
# Capture (usbmon) de tout ce que le pilote noyau dvb_usb_af9015 envoie à l'A850
# pendant 2 passes de dvbv5-scan, pour reproduire exactement sa séquence en Python.
# À lancer avec le module chargé et la clé visible (/dev/dvb/adapter0).
# Résultat : a850/reference/linux_usbmon.txt (texte usbmon, EP 0x84 = flux TS exclu).
set -eu
cd "$(dirname "$0")/.."
OUT=a850/reference/linux_usbmon.txt
BUS=$(lsusb -d 07ca:850a | awk '{print $2+0}')
DEV=$(lsusb -d 07ca:850a | awk '{print $4+0}')
[ -n "$BUS" ] || { echo "A850 non trouvée"; exit 1; }
[ -e /dev/dvb/adapter0/frontend0 ] || { echo "Pas de /dev/dvb/adapter0 : pilote non chargé ?"; exit 1; }
sudo modprobe usbmon
TUNE=$(mktemp)
for f in 514000000 586000000 522000000 594000000 674000000; do
  printf '[F%s]\n\tDELIVERY_SYSTEM = DVBT\n\tFREQUENCY = %s\n\tBANDWIDTH_HZ = 8000000\n\n' "$f" "$f" >> "$TUNE"
done
# ':BUS:DEV:EP' -> garde les endpoints 1/2 (commandes) de la clé
sudo sh -c "cat /sys/kernel/debug/usb/usbmon/${BUS}u | grep --line-buffered -E ':${BUS}:0*${DEV}:[12] ' > '$OUT'" &
CAP=$!
sleep 1
for run in 1 2; do
  echo "passe $run"; dvbv5-scan -a 0 -T 2 -o /dev/null "$TUNE" 2>&1 | grep -cE "Lock" || true
  sleep 3   # laisse passer la mise en veille du frontend (sleep) entre deux passes
done
sleep 1
sudo pkill -f "usbmon/${BUS}u" || true
wait $CAP 2>/dev/null || true
rm -f "$TUNE"
sudo chown "$(id -u):$(id -g)" "$OUT"
echo "Capture : $OUT ($(wc -l < "$OUT") lignes)"
