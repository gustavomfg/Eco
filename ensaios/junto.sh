S=$(cd "$(dirname "$0")" && pwd); cd "$S/../.."; G=$(find ~/.m2/repository/com/google/code/gson -name 'gson-2.13.2.jar')
MP=$(find ~/.m2/repository/org/openjfx -name "javafx-*-27.0.1-linux.jar" | paste -sd:); M="--module-path $MP --add-modules javafx.controls,java.desktop"
rm -rf "${S:?}/cls20" "${S:?}/m/casa20"; Q=$S/m/casa20/Eco/L; mkdir -p $S/cls20 $Q $S/j20; cp -r src/main/resources/* $S/cls20
printf '#!/usr/bin/bash\n[ "$1" = lookup ] && printf "https://discord.com/api/webhooks/123456789012345678/%%s\\ngrupo de estudos" "$(printf x%%.0s {1..68})"\n' > $S/j20/secret-tool; chmod +x $S/j20/secret-tool
printf '# Fotossíntese\nUsa luz, **água e CO₂** do ar.' > $Q/cartao-1.md; echo 'texto longo' > $Q/cartao-2.md; printf 'cartao-1.md=60,80\ncartao-2.md=60,350\n' > $Q/posicoes.properties
javac $M -cp $G -d $S/cls20 src/main/java/eco/*.java $S/ens20/eco/Ensaio20.java || exit 1
PATH=$S/j20:/usr/bin XDG_CONFIG_HOME=$S/m/cfg20 timeout 40 java -Dglass.platform=Headless -Dprism.order=sw --enable-native-access=javafx.graphics $M -cp $S/cls20:$G -Duser.home=$S/m/casa20 -Dfotos=$S/m -Djava.awt.headless=true eco.Ensaio20 $Q > $S/20.log 2>&1
