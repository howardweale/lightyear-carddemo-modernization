#!/usr/bin/env bash
# Compile and judge each submitted translation in containers without network or repository access.
# This reports results: a wrong translation is a finding. Only a broken harness fails the job.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
image='eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630'
closed=(docker run --rm -i --init --network none --read-only --tmpfs /tmp --cap-drop ALL
        --security-opt no-new-privileges --memory 1g --pids-limit 256 --user "$(id -u):$(id -g)")
summary="${GITHUB_STEP_SUMMARY:-/dev/null}"
docker pull --quiet "$image"
"${closed[@]}" "$image" sh -c 'test ! -e "$1"' sh "$root"
echo 'Checked: the container cannot see the repository.' | tee -a "$summary"
shopt -s nullglob
for folder in "$root"/factory/big-iron-inn/candidates/*/; do
  name="$(basename "$folder")"
  out="$(mktemp -d)"
  if ! "${closed[@]}" -v "${folder}src:/src:ro" -v "$out:/out" "$image" \
      sh -c 'find /src -name "*.java" -print0 | xargs -0 javac -d /out'; then
    echo "$name: does not compile" | tee -a "$summary"
    continue
  fi
  python -B "$root/tools/big_iron_inn_judge.py" --out "$out.json" -- \
    "${closed[@]}" -v "$out:/app:ro" -v '{work}:{work}' "$image" java -cp /app inn.Main || true
  docker ps --quiet | xargs --no-run-if-empty docker kill >/dev/null 2>&1 || true
  python -I - "$name" "$out.json" <<'PY' | tee -a "$summary"
import json, sys
report = json.load(open(sys.argv[2], encoding='utf-8'))
print(f'{sys.argv[1]}: {report["counts"]}')
for row in report['cases']:
    print(f'- {row["id"]} ({row["origin"]}): {row["result"]} {row["note"][:300]}')
PY
done
