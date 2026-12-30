S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; rm -rf $S/m/cfg3
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf $S/cls3; mkdir $S/cls3; cp -r src/main/resources/* $S/cls3; javac $M -cp $HOME/.m2/repository/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar -d $S/cls3 src/main/java/eco/*.java $S/ens3/eco/Ensaio3.java || exit 1
XDG_CONFIG_HOME=$S/m/cfg3 timeout 30 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls3:$HOME/.m2/repository/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar -Dfotos=$S/m eco.Ensaio3 $S/m/A 2>&1 | grep -v CssStyleHelper | sed 's/^WARNING.*/AVISO/' | uniq -c
