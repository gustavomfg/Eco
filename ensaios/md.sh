S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf $S/cls18 $S/m/casa5 $S/m/cfg18; Q=$S/m/casa5/Eco/L; mkdir -p $S/cls18 $Q; cp -r src/main/resources/* $S/cls18
javac $M -cp $G -d $S/cls18 src/main/java/eco/*.java $S/ens18/eco/Ensaio18.java || exit 1
printf '# Fotossíntese\nUsa luz, **água e CO₂** do ar.\n## Subtítulo\n2 ** 3 ** 4 e #hashtag\n```\n# comentário **x**\n```' > $Q/cartao-1.md
{ echo '# Um texto longo que quebra em mais de uma linha'; for i in $(seq 25); do echo "linha $i comum"; done; echo 'o **fim importante** aqui'; } > $Q/cartao-2.md
printf 'começo **meio** fim\n\n### Pequeno\ntexto' > $Q/cartao-3.md; printf '' > $Q/cartao-4.md; printf 'só texto\ncomum' > $Q/cartao-5.md
printf 'cartao-1.md=60,80,300,240\ncartao-2.md=60,350,260,200\ncartao-3.md=420,80\ncartao-4.md=420,300\ncartao-5.md=420,520\n' > $Q/posicoes.properties
XDG_CONFIG_HOME=$S/m/cfg18 timeout 50 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls18:$G -Duser.home=$S/m/casa5 -Dfotos=$S/m -Djava.awt.headless=true eco.Ensaio18 $Q > $S/18.log 2>&1
cat $S/18.log | grep -v WARN
