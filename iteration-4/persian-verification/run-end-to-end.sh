#!/usr/bin/env bash
# Runs the end-to-end workflow against a server that is ALREADY RUNNING (see DEPLOYMENT.md).
# Usage: bash run-end-to-end.sh [server-host] [registry-port]
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
DIST="$HERE/build/dist"
OUT="$HERE/build/end-to-end"
mkdir -p "$OUT"
CP="$DIST/persian-client.jar:$DIST/persian-contract.jar"
javac -encoding UTF-8 -cp "$CP" -d "$OUT" "$HERE/end-to-end/EndToEndDriver.java" || exit 2
HOSTARG=""; [ $# -ge 1 ] && HOSTARG="-Dserver.host=$1"
PORTARG=""; [ $# -ge 2 ] && PORTARG="-Dserver.registryPort=$2"
java $HOSTARG $PORTARG -cp "$CP:$OUT" EndToEndDriver
