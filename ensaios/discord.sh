S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop,jdk.httpserver"
rm -rf "${S:?}/cls19" "${S:?}/m/casa19" "${S:?}/m/cfg19" "${S:?}/dc/cofre"; mkdir -p $S/cls19 $S/m/casa19/Eco/Física $S/m/cfg19 $S/dc/cofre; cp -r src/main/resources/* $S/cls19
javac $M -cp $G -d $S/cls19 src/main/java/eco/*.java $S/ens19/eco/Ensaio19.java || exit 1
Q=$S/m/casa19/Eco/Física; echo "A fotossíntese é boa" > $Q/cartao-1.md; echo "Segredo de outro cartão" > $Q/cartao-2.md; printf '' > $Q/cartao-3.md; printf 'cartao-1.md=60,80\ncartao-2.md=60,350\ncartao-3.md=400,520\n' > $Q/posicoes.properties
V=$(grep -m1 -oP '(?<=<version>)[^<]+' pom.xml)
PATH=$S/dc/bin:/usr/bin COFRE=$S/dc/cofre XDG_CONFIG_HOME=$S/m/cfg19 timeout 55 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls19:$G -Duser.home=$S/m/casa19 -Dfotos=$S/m -Dcofre=$S/dc/cofre -Dversao=$V -Djava.awt.headless=true eco.Ensaio19 $Q > $S/19.log 2>&1
grep -c '^ok' $S/19.log; grep -E 'FALHA|Exception|^\sat eco' $S/19.log; grep -q 'ok   FIM' $S/19.log || echo "FALHA não chegou ao fim"
grep -rlE 'SEGREDO_|123456789012345678' $S/m/casa19 $S/m/cfg19 $S/19.log $S/dc/cofre/args && echo "FALHA segredo em arquivo, saída ou argumentos" || echo "segredo só no cofre"
