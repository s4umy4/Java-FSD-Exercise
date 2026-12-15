#!/usr/bin/env bash
set -e
rm -rf out
mkdir -p out
find src -name "*.java" > sources.txt
javac -encoding UTF-8 --release 17 -d out @sources.txt
printf '%s\n' "=== CHENNAI RIDE APP ===" > output.txt
set +e
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out com.ridehailing.app.ChennaiRideApp >> output.txt 2>&1
app_status=$?
printf '\n%s\n' "=== SELF CHECK ===" >> output.txt
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp out com.ridehailing.check.SelfCheck >> output.txt 2>&1
check_status=$?
set -e
cat output.txt
if [ "$app_status" -ne 0 ]; then
  exit "$app_status"
fi
exit "$check_status"
