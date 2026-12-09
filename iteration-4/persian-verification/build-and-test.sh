#!/usr/bin/env bash
# Builds the three Iteration 4 artifacts (contract, server, client), runs the verification suite,
# and leaves the jars in ./build/dist. Exit code 0 = everything passed.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(dirname "$HERE")"                      # the Iteration 4 folder holding persian-contract/-server/-client
BUILD="$HERE/build"
DIST="$BUILD/dist"
JUNIT="$ROOT/persian-client/lib/junit-platform-console-standalone-1.10.2.jar"
MYSQL="$ROOT/persian-server/lib/mysql-connector-j-8.3.0.jar"

die() { echo "BUILD FAILED: $1" >&2; exit 2; }

rm -rf "$BUILD" && mkdir -p "$BUILD"/{contract,server,client,verify} "$DIST"

echo "== 1/4 persian-contract"
javac -encoding UTF-8 -d "$BUILD/contract" $(find "$ROOT/persian-contract/src/main/java" -name '*.java') \
  || die "persian-contract does not compile"
jar --create --file "$DIST/persian-contract.jar" -C "$BUILD/contract" . || die "could not package the contract"

echo "== 2/4 persian-server"
javac -encoding UTF-8 -cp "$BUILD/contract:$MYSQL" -d "$BUILD/server" \
  $(find "$ROOT/persian-server/src/main/java" -name '*.java') || die "persian-server does not compile"
jar --create --file "$DIST/persian-server.jar" --main-class edu.persianlearningapp.server.ServerMain \
  -C "$BUILD/server" . || die "could not package the server"

echo "== 3/4 persian-client"
javac -encoding UTF-8 -cp "$BUILD/contract" -d "$BUILD/client" \
  $(find "$ROOT/persian-client/src/main/java" -name '*.java') 2>"$BUILD/client-errors.txt" \
  || die "persian-client does not compile. Apply iteration4-compile-fixes.patch first (see DEPLOYMENT.md). First error: $(grep -m1 error: "$BUILD/client-errors.txt")"
jar --create --file "$DIST/persian-client.jar" --main-class edu.persianlearningapp.client.ClientMain \
  -C "$BUILD/client" . || die "could not package the client"

echo "== 4/4 verification suite"
CP="$BUILD/contract:$BUILD/server:$BUILD/client:$MYSQL"
javac -encoding UTF-8 -cp "$CP:$JUNIT" -d "$BUILD/verify" $(find "$HERE/src/test/java" -name '*.java') \
  || die "verification tests do not compile"
java -jar "$JUNIT" -cp "$CP:$BUILD/verify" --scan-classpath "$BUILD/verify" \
  --details=tree --reports-dir "$BUILD/reports" --disable-banner
RESULT=$?
echo "Artifacts: $DIST"
exit $RESULT
