# uso: bash tudo.sh <pasta de ensaios>; um agente por vez
E=${1:?}; exec 9>$E/trava; flock 9; touch $E/marco
bash $E/ens.sh > $E/ens.saida 2>&1
(for s in gh ia ens3 discord junto; do bash $E/$s.sh > $E/$s.saida 2>&1 & done; wait)
(for s in ens4 md troca mandar atalhos apagar; do bash $E/$s.sh > $E/$s.saida 2>&1 & done; wait); cat $E/ens4.saida
grep -A3 error $E/{ens,gh,ia,ens3,md,discord,junto}.saida
for l in 1 2 4 5 6 7 9 10 11 12 13 15 16 17 18 19 20 22 23 24 25; do [ $E/$l.log -nt $E/marco ] && echo -n "$l: $(grep -c '^ok' $E/$l.log)  " || echo "$l: REGISTRO VELHO"; grep -E 'FALHA|^java' $E/$l.log; done; echo; grep -E '@|quis' $E/ens3.saida
