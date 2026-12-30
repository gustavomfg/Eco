S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop,jdk.httpserver"
rm -rf $S/cls17 $S/m/casa4 $S/m/cfg17; mkdir -p $S/cls17 $S/m/casa4/Eco/L $S/m/casa4/Eco/teste2; cp -r src/main/resources/* $S/cls17
javac $M -cp $G -d $S/cls17 src/main/java/eco/*.java $S/ens17/eco/Ensaio17.java || exit 1
Q=$S/m/casa4/Eco/L; echo "A fotossíntese é boa" > $Q/cartao-1.md; echo "Segredo de outro cartão" > $Q/cartao-2.md; printf '' > $Q/cartao-3.md; printf 'cartao-1.md=60,80\ncartao-2.md=60,350\ncartao-3.md=400,520\n' > $Q/posicoes.properties
rm -f $S/ia/cofre.txt
env -u GEMINI_API_KEY PATH=$S/ia/bin:/usr/bin COFRE=$S/ia/cofre.txt XDG_CONFIG_HOME=$S/m/cfg17 timeout 55 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls17:$G -Duser.home=$S/m/casa4 -Dfotos=$S/m -Dcofre=$S/ia/cofre.txt -Djava.awt.headless=true eco.Ensaio17 $Q > $S/17.log 2>&1
