S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf "${S:?}/cls25" "${S:?}/m/casa25" "${S:?}/m/cfg25"; C=$S/m/casa25; mkdir -p $S/cls25 $C/fora $C/Eco/b/.git $C/Eco/b/lixeira; printf x > $C/Eco/b/.git/config; printf y > $C/Eco/b/lixeira/velho.md; cp -r src/main/resources/* $S/cls25
for q in a b c; do mkdir -p $C/Eco/$q; printf "texto $q" > $C/Eco/$q/cartao-1.md; done
javac $M -cp $G -d $S/cls25 src/main/java/eco/*.java $S/ens25/eco/Ensaio25.java || exit 1
XDG_CONFIG_HOME=$S/m/cfg25 timeout 40 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls25:$G -Duser.home=$C -Dfotos=$S/m -Djava.awt.headless=true eco.Ensaio25 $C/Eco/b > $S/25.log 2>&1
