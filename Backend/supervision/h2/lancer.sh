#!/bin/bash
# Console H2 seule, sur une copie des bases de MS2, MS5 et MS6 (les vraies bases ne sont jamais ouvertes ici)
mkdir -p /copies
copier() {
  for base in /bases/*/*.mv.db; do
    # copie a cote puis renommage : la console ne voit jamais un fichier a moitie copie
    cp "$base" /copies/en-cours && mv /copies/en-cours "/copies/$(basename "$base")"
  done
}
copier
while sleep 10; do copier; done &
exec java -Xmx96m -cp app.jar -Dloader.main=org.h2.tools.Server org.springframework.boot.loader.launch.PropertiesLauncher \
  -web -webAllowOthers -webPort 8092 -properties /reglages
