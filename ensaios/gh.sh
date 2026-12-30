S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf $S/cls15 $S/m/casa3 $S/m/cfg15 $S/gh/bin $S/gh/contas; mkdir -p $S/cls15 $S/m/casa3/Eco $S/gh/bin $S/gh/contas/fulana; cp -r src/main/resources/* $S/cls15
javac $M -cp $HOME/.m2/repository/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar -d $S/cls15 src/main/java/eco/*.java $S/ens15/eco/Ensaio15.java || exit 1
cp $S/gh/gh.falso $S/gh/bin/gh; chmod +x $S/gh/bin/gh; ln -s /usr/bin/git $S/gh/bin/git
Q="$S/m/casa3/Eco/Física 2"; mkdir "$Q"; cp $S/m/A/*.md $S/m/A/posicoes.properties "$Q"; mkdir "$Q/lixeira"; echo segredo > "$Q/lixeira/velho.md"; echo CHAVE=abc > "$Q/.env"; echo x > "$Q/prova.pdf"
printf '[url "file://%s/"]\n\tinsteadOf = https://github.com/\n[commit]\n\tgpgsign = true\n[user]\n\temail = verdadeiro@exemplo.com\n\tname = Nome\n' $S/gh/contas > $S/gh/config
echo ok > $S/gh/contas/modo; echo PRIVATE > $S/gh/contas/visibilidade; git init -q --bare $S/gh/contas/fulana/ocupado.git
JB=$(readlink -f $(command -v java)); PATH=$S/gh/bin GHF=$S/gh/contas GIT_CONFIG_GLOBAL=$S/gh/config GIT_CONFIG_NOSYSTEM=1 XDG_CONFIG_HOME=$S/m/cfg15 /usr/bin/timeout 50 $JB -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls15:$HOME/.m2/repository/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar -Duser.home=$S/m/casa3 -Dfotos=$S/m -Dghf=$S/gh -Djava.awt.headless=true eco.Ensaio15 "$Q" > $S/15.log 2>&1
