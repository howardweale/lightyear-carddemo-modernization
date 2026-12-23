#!/usr/bin/env bash
# Compile and judge each submitted translation in containers without network or repository access.
# This reports results: a wrong translation is a finding. Only a broken harness fails the job.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd -P)"
image='eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630'
closed=(docker run --rm -i --init --label big-iron-inn --network none --read-only --tmpfs /tmp:size=64m
        --cap-drop ALL --security-opt no-new-privileges --memory 1g --pids-limit 256 --user "$(id -u):$(id -g)")
summary="${GITHUB_STEP_SUMMARY:-/dev/null}"
reports="$(mktemp -d)"
# Everything a candidate can write to outside its container is on this small disk.
disk="$(mktemp -d)"
sudo mount -t tmpfs -o "size=64m,mode=0700,uid=$(id -u),gid=$(id -g)" tmpfs "$disk"
export TMPDIR="$disk"

compile() { # sources, classes: status 0 or the compiler's; the job stops if the container itself failed
  local status=0
  "${closed[@]}" -v "$1:/src:ro" -v "$2:/out" "$image" \
    sh -c 'find /src -type f -name "*.java" -print0 | xargs -0 javac -d /out' || status=$?
  if [ "$status" -ge 125 ]; then
    echo "Harness failure: the compiler's container ended with $status" | tee -a "$summary"
    exit 1
  fi
  return "$status"
}

judge() { # report, judge options, --, container options and command: stops the job if the judge itself failed
  local report="$1" options=() status=0
  shift
  while [ "$1" != -- ]; do options+=("$1"); shift; done
  shift
  python -B "$root/tools/big_iron_inn_judge.py" --out "$report" "${options[@]}" -- \
    "${closed[@]}" --name '{name}' -v '{work}/seed:{work}/seed:ro' -v '{work}/out:{work}/out' "$@" >/dev/null || status=$?
  if [ "$status" != 0 ] && [ "$status" != 3 ]; then
    echo "Harness failure: the judge ended with $status" | tee -a "$summary"
    exit 1
  fi
  if [ -n "$(docker ps --all --quiet --filter label=big-iron-inn)" ]; then
    echo 'Harness failure: a candidate container is still there' | tee -a "$summary"
    exit 1
  fi
}

docker pull --quiet "$image"

# First prove the harness: a wrong program that looks for gaps in its container, then one that never answers.
classes="$(mktemp -d)"
compile "$root/tests/fixtures/big_iron_inn/probe" "$classes"
judge "$reports/probe.json" -- -v "$classes:/app:ro" "$image" java -cp /app inn.Main "$root"
judge "$reports/silent.json" --case AS-040 --timeout 5 -- "$image" sleep 600
python -I - "$reports" <<'PY' | tee -a "$summary"
import json, sys
probe, silent = (json.load(open(f'{sys.argv[1]}/{name}.json', encoding='utf-8'))['cases'] for name in ('probe', 'silent'))
wanted = "step 1: screen: expected 'BI00A', got 'PROBE'"
wrong = [row for row in probe if row['result'] != 'failed' or not row['note'].startswith(wanted)]
wrong += [row for row in silent if row['note'] != 'no complete answer in time']
if wrong or len(probe) != 16 or len(silent) != 1:
    sys.exit(f'Harness failure: {wrong}')
print('Checked: containers see no repository or network, cannot change the seed, and are removed.')
PY

shopt -s nullglob
for folder in "$root"/factory/big-iron-inn/candidates/*/; do
  name="$(basename "$folder")"
  if [ ! -d "${folder}src" ] || [ "$(realpath "${folder}src")" != "${folder}src" ]; then
    echo "$name: no real src folder" | tee -a "$summary"
    continue
  fi
  classes="$(mktemp -d)"
  if ! compile "${folder}src" "$classes"; then
    echo "$name: does not compile" | tee -a "$summary"
    continue
  fi
  judge "$reports/$name.json" -- -v "$classes:/app:ro" "$image" java -cp /app inn.Main
  python -I - "$name" "$reports/$name.json" <<'PY' | tee -a "$summary"
import json, sys
report = json.load(open(sys.argv[2], encoding='utf-8'))
print(f'{sys.argv[1]}: {report["counts"]}')
for row in report['cases']:
    print(f'- {row["id"]} ({row["origin"]}): {row["result"]} {row["note"][:300]} {row.get("stderr", "")}')
PY
done
