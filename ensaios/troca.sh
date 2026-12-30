S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf "${S:?}/cls22" "${S:?}/m/casa22" "${S:?}/m/cfg22"; C=$S/m/casa22; mkdir -p $S/cls22 $C/fora; cp -r src/main/resources/* $S/cls22
for q in a b c d e f g h i j; do mkdir -p $C/Eco/$q; printf "texto $q" > $C/Eco/$q/cartao-1.md; done
javac $M -cp $G -d $S/cls22 src/main/java/eco/*.java $S/ens22/eco/Ensaio22.java || exit 1
XDG_CONFIG_HOME=$S/m/cfg22 timeout 40 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls22:$G -Duser.home=$C -Dfotos=$S/m -Djava.awt.headless=true eco.Ensaio22 $C/Eco/a > $S/22.log 2>&1
