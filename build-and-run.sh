#!/bin/sh
# Linux / macOS
# ./build-and-run.sh build | server | client | demo
cd "$(dirname "$0")"
case "$1" in
  build)
    rm -rf bin && mkdir bin
    javac -encoding UTF-8 -d bin $(find src -name '*.java') && echo "Build selesai." ;;
  server) java -cp "bin:lib/*" reservasi.server.BookingStreamServer server.properties ;;
  client) java -cp bin reservasi.client.ui.LoginFrame ;;
  demo)   java -cp bin reservasi.tools.ConcurrencyDemo localhost 5050 ;;
  *) echo "Pakai: $0 build|server|client|demo" ;;
esac
