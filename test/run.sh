#!/bin/bash
# Startet einen Paper-Server mit dem Plugin und lässt die Bots testen.
set -e
ROOT=$PWD
mkdir -p /tmp/server/plugins /tmp/bot
cd /tmp/server
URL=$(curl -sf -A "freezenick-test (github.com/lm3310893-wq)" https://fill.papermc.io/v3/projects/paper/versions/1.21.11/builds/latest | jq -r '.downloads."server:default".url')
curl -sf -o paper.jar "$URL"
cp "$ROOT"/build/libs/*.jar plugins/
echo eula=true > eula.txt
printf 'online-mode=false\nenforce-secure-profile=false\nspawn-protection=0\nlevel-type=minecraft\\:flat\n' > server.properties
touch cmd
tail -f cmd | java -Xmx2G -jar paper.jar --nogui > server.log 2>&1 &
for i in $(seq 1 90); do grep -q 'Done (' server.log && break; sleep 2; done
cp "$ROOT"/test/bot.js /tmp/bot/
(cd /tmp/bot && npm install --silent mineflayer@4.39.1 && CMD=/tmp/server/cmd node bot.js) && RESULT=0 || RESULT=1
sleep 8
echo "---- Server-Log ----"; grep -iE 'freezenick|exception|error|Tester' server.log | head -60
if grep -qE 'Exception|Could not pass event' server.log; then echo "FAIL Fehler im Server-Log"; RESULT=1; fi
exit $RESULT
