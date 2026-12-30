#!/usr/bin/env bash
# Roda todos os ensaios, sem abrir janela, em cerca de um minuto. Trabalha numa cópia em target/ensaios:
# não lê nem muda ~/Eco, o cofre de senhas ou a internet. Sai com erro se algo falhou.
cd "$(dirname "$0")/.." || exit 1
./mvnw -q compile || exit 1 # baixa as bibliotecas, se faltarem
T=target/ensaios; [ -d $T ] && chmod -R u+w $T; rm -rf $T; mkdir -p target; cp -r ensaios $T
bash $T/tudo.sh "$PWD/$T" | tee $T/resultado.txt
! grep -qE 'FALHA|REGISTRO VELHO|[1-9][0-9]* falhas|error' $T/resultado.txt
