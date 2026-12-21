#!/usr/bin/env bash
# Takes a heap dump of the running lab app BEFORE it crashes.
# Take two dumps a few minutes apart and compare them in Eclipse MAT.
#
# Usage: ./scripts/heap-dump.sh [label]
# Windows: run the same jcmd commands from a terminal (see README).

set -eu
LABEL="${1:-manual}"
PID=$(jcmd | grep -i "heap-leak-lab\|HeapLeakLabApplication" | grep -v JCmd | awk '{print $1}' | head -n 1)

if [ -z "$PID" ]; then
  echo "Lab app not found. Is it running? Output of 'jcmd':"
  jcmd
  exit 1
fi

mkdir -p dumps
FILE="$(pwd)/dumps/heap-${LABEL}-$(date +%Y%m%d-%H%M%S).hprof"
echo "Dumping heap of PID $PID to $FILE ..."
jcmd "$PID" GC.heap_dump "$FILE"
echo "Done. Open it in Eclipse MAT: File > Open Heap Dump."
