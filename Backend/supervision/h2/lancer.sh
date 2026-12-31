#!/bin/bash
# console H2 sur une copie des bases, refaite toutes les 10 s
mkdir -p /copies
copier() {
  for base in /bases/*/*.mv.db; do
    # copie puis renommage : jamais de fichier incomplet
    cp "$base" /copies/en-cours && mv /copies/en-cours "/copies/$(basename "$base")"
  done
}
copier
while sleep 10; do copier; done &
exec java -Xmx96m -cp app.jar -Dloader.main=org.h2.tools.Server org.springframework.boot.loader.launch.PropertiesLauncher \
  -web -webAllowOthers -webPort 8092 -properties /reglages
