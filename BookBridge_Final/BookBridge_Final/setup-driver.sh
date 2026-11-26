#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p lib
driver=lib/h2-2.3.232.jar
if [ ! -s "$driver" ]; then
  echo "Downloading H2 2.3.232 from Maven Central (internet needed once)..."
  curl --fail --location --retry 2 --output "$driver.part" https://repo.maven.apache.org/maven2/com/h2database/h2/2.3.232/h2-2.3.232.jar
  mv "$driver.part" "$driver"
fi
java -cp "$driver" org.h2.tools.Shell -help >/dev/null
