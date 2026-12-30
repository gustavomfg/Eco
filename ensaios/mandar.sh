S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
C=$S/m/casa23; [ -d $C ] && chmod -R u+w $C; rm -rf "${S:?}/cls23" "${S:?}/m/casa23" "${S:?}/m/cfg23"; mkdir -p $S/cls23 $C/Eco/{a,b,c,e_v}; cp -r src/main/resources/* $S/cls23
cd $C/Eco; printf um > a/cartao-1.md; printf dois > a/cartao-2.md; printf três > a/cartao-3.md; printf 'já estava' > b/cartao-1.md
printf 'cartao-1.md=60.0,80.0,300.0,200.0\ncartao-2.md=500.0,200.0,260.0,170.0\ncartao-3.md=60.0,450.0,260.0,170.0\n' > a/posicoes.properties; printf 'cartao-1.md=60,80,260,170\n' > b/posicoes.properties
sv(){ printf '<svg xmlns="http://www.w3.org/2000/svg">\n<g>\n%s\n</g>\n</svg>\n' "$1"; }
sv '<rect id="fmesmo" x="500" y="450" width="150" height="90"/><text id="ft"><tspan x="800" y="500">solto</tspan></text><polyline stroke-width="8" points="850,100 900,150 950,100"/>
<path data-seta="360 180 500 280" data-inicio="1 0.5 cartao:cartao-1.md" data-fim="0 0.5 cartao:cartao-2.md"/><path data-seta="200 280 200 450" data-inicio="0.5 1 cartao:cartao-1.md" data-fim="0.5 0 cartao:cartao-3.md"/><path data-seta="650 490 800 490" data-inicio="1 0.5 #fmesmo" data-fim="0 0.5 #ft"/>' > a/desenho.svg
sv '<rect id="fmesmo" x="100" y="300" width="100" height="60"/>' > b/desenho.svg
cd "$S/../.."; javac $M -cp $G -d $S/cls23 src/main/java/eco/*.java $S/ens23/eco/Ensaio23.java || exit 1
XDG_CONFIG_HOME=$S/m/cfg23 timeout 40 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls23:$G -Duser.home=$C -Dfotos=$S/m -Djava.awt.headless=true eco.Ensaio23 $C/Eco/a > $S/23.log 2>&1
