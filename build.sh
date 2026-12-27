#!/bin/sh
javac -encoding UTF-8 -cp lib/algs4.jar -d out $(find src -name "*.java") && echo "Build finished."
