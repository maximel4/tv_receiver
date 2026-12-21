#!/bin/bash
# Test de stabilité de l'A850 avec le pilote noyau officiel (dvb_usb_af9015).
# But : savoir si le démod se fige aussi sous Linux lors de réglages répétés
# (=> clé / alimentation fragile) ou non (=> différence dans notre pilote Python).
#
# Prérequis (une fois) :
#   sudo apt install dvb-tools
#   sudo cp a850/firmware/4.95.0.0/dvb-usb-af9015.fw /lib/firmware/
#   sudo modprobe dvb_usb_af9015      # le blacklist n'empêche que le chargement auto
#   puis débrancher / rebrancher la clé, et vérifier : ls /dev/dvb/adapter0
#
# Après le test, rendre la clé à notre outil :
#   sudo modprobe -r dvb_usb_af9015   # puis débrancher / rebrancher
set -u
TUNE=$(mktemp)
for f in 514000000 586000000 522000000 594000000 674000000; do
  printf '[F%s]\n\tDELIVERY_SYSTEM = DVBT\n\tFREQUENCY = %s\n\tBANDWIDTH_HZ = 8000000\n\n' "$f" "$f" >> "$TUNE"
done
[ -e /dev/dvb/adapter0/frontend0 ] || { echo "Pas de /dev/dvb/adapter0 : pilote non chargé ?"; exit 1; }
ok=0; ko=0
for run in $(seq 1 12); do
  out=$(dvbv5-scan -a 0 -T 2 -o /dev/null "$TUNE" 2>&1)
  n_lock=$(grep -c "Lock" <<<"$out"); n_tot=5
  echo "passe $run : $n_lock/$n_tot verrouillés"
  ok=$((ok + n_lock)); ko=$((ko + n_tot - n_lock))
done
rm -f "$TUNE"
echo "Total : $ok réglages verrouillés, $ko échecs sur $((ok + ko))"
echo "Messages noyau récents :"; sudo dmesg | grep -iE "af9015|af9013|mxl|dvb" | tail -15
