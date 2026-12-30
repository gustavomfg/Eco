S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf "${S:?}/cls24" "${S:?}/m/casa24" "${S:?}/m/cfg24"; C=$S/m/casa24; mkdir -p $S/cls24; cp -r src/main/resources/* $S/cls24
for q in a b; do mkdir -p $C/Eco/$q; printf "texto $q" > $C/Eco/$q/cartao-1.md; done
javac $M -cp $G -d $S/cls24 src/main/java/eco/*.java $S/ens24/eco/Ensaio24.java || exit 1
XDG_CONFIG_HOME=$S/m/cfg24 timeout 40 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls24:$G -Duser.home=$C -Dfotos=$S/m -Djava.awt.headless=true eco.Ensaio24 $C/Eco/a > $S/24.log 2>&1
