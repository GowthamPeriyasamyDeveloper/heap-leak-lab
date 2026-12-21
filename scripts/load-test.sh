#!/usr/bin/env bash
# Sends steady traffic to one leak scenario so the heap grows slowly, like in production.
#
# Usage:  ./scripts/load-test.sh <cache|threadlocal|metrics> [delay-seconds] [base-url]
# Example: ./scripts/load-test.sh cache 0.2
#
# Stop with Ctrl+C. Status (heap, cache size, meters) is printed every 20 requests.

set -u
SCENARIO="${1:-}"
DELAY="${2:-0.2}"
BASE_URL="${3:-http://localhost:8080}"

case "$SCENARIO" in
  cache)       METHOD=GET;  URL="$BASE_URL/api/reports/C-1001?from=2026-01-01&to=2026-03-31" ;;
  threadlocal) METHOD=GET;  URL="$BASE_URL/api/audit/ping" ;;
  metrics)     METHOD=POST; URL="$BASE_URL/api/orders/simulate?count=1000" ;;
  *) echo "Usage: $0 <cache|threadlocal|metrics> [delay-seconds] [base-url]"; exit 1 ;;
esac

echo "Scenario: $SCENARIO  ->  $METHOD $URL  (every ${DELAY}s)"
i=0
while true; do
  i=$((i + 1))
  code=$(curl -s -o /dev/null -w "%{http_code}" -X "$METHOD" "$URL")
  if [ "$code" != "200" ]; then
    echo "Request $i returned HTTP $code - the app may be out of memory. Check the dumps/ folder."
  fi
  if [ $((i % 20)) -eq 0 ]; then
    echo "[$i requests] $(curl -s "$BASE_URL/api/lab/status")"
  fi
  sleep "$DELAY"
done
