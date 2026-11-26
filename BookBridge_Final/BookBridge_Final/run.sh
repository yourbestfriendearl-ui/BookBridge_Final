#!/bin/sh
set -eu
cd "$(dirname "$0")"
sh setup-driver.sh
[ -f dist/BookBridge_Final.jar ] || sh build.sh
java -jar dist/BookBridge_Final.jar "$@"
