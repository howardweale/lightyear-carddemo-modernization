#!/usr/bin/env bash
# Compile and judge each submitted translation in containers without network or repository access.
# This reports results: a wrong translation is a finding. Only a broken harness fails the job.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd -P)"
image='eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630'
# Only for the control run, which replays right answers.
python_image='python:3.13-slim@sha256:8ecf205d1da0963036b80808e1d91b2a92c6eb305ecf9e663b5b4934e33d0f1f'
closed=(docker run --rm -i --init --label big-iron-inn --log-driver none --network none --read-only --tmpfs /tmp:size=64m
        --cap-drop ALL --security-opt no-new-privileges --memory 1g --pids-limit 256 --user "$(id -u):$(id -g)")
summary="${GITHUB_STEP_SUMMARY:-/dev/null}"
reports="$(mktemp -d)"
# A candidate can write to nothing outside its container except folders on this small disk.
disk="$(mktemp -d)"
sudo mount -t tmpfs -o "size=64m,mode=0700,uid=$(id -u),gid=$(id -g)" tmpfs "$disk"
# Tells the judge that the container is up before the program starts.
start=(sh -c 'echo STARTED; exec "$@"' sh)

compile() { # sources, classes: status 1 if the sources do not compile; the job stops on any other failure
  local status=0
  "${closed[@]}" -v "$1:/src:ro" -v "$2:/out" "$image" sh -ec '
    find /src -type f -name "*.java" -printf "\"%p\"\n" > /tmp/sources
    [ -s /tmp/sources ] || exit 1
    exec javac -d /out @/tmp/sources' || status=$?
  if [ "$status" -gt 1 ]; then
    echo "Harness failure: the compiler or its container ended with $status" | tee -a "$summary"
    exit 1
  fi
  return "$status"
}

judge() { # report, judge options, --, container options, image, command: the job stops if the judge itself failed
  local report="$1" options=() status=0
  shift
  while [ "$1" != -- ]; do options+=("$1"); shift; done
  shift
  python -B "$root/tools/big_iron_inn_judge.py" --disk "$disk" --out "$report" "${options[@]}" -- \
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
docker pull --quiet "$python_image"

# First prove the harness: a wrong program that looks for gaps in its container, one that never
# answers, and right answers replayed. Only the replay may see the repository.
classes="$(mktemp -d -p "$disk")"
compile "$root/tests/fixtures/big_iron_inn/probe" "$classes"
judge "$reports/probe.json" -- -v "$classes:/app:ro" "$image" "${start[@]}" java -cp /app inn.Main "$root"
rm -rf "$classes"
judge "$reports/silent.json" --case AS-040 --timeout 5 -- "$image" "${start[@]}" sleep 600
for case in SD-01 SD-04; do
  judge "$reports/right-$case.json" --case "$case" -- -v "$root:/repo:ro" "$python_image" "${start[@]}" \
    python -B /repo/tests/fixtures/big_iron_inn/replay.py "$case" none
done
python -I - "$reports" <<'PY' | tee -a "$summary"
import json, sys
probe, silent, *right = (json.load(open(f'{sys.argv[1]}/{name}.json', encoding='utf-8'))['cases']
                         for name in ('probe', 'silent', 'right-SD-01', 'right-SD-04'))
wanted = "step 1: screen: expected 'BI00A', got 'PROBE'"
wrong = [row for row in probe if row['result'] != 'failed' or not row['note'].startswith(wanted)]
wrong += [row for row in silent if row['note'] != 'no complete answer in time']
wrong += [row for rows in right for row in rows if row['result'] != 'passed']
if wrong or [len(probe), len(silent), *map(len, right)] != [18, 1, 1, 1]:
    sys.exit(f'Harness failure: {wrong}')
print('Checked in containers: no repository at its path, no network but loopback, a read-only seed, '
      'a silent program stopped, right answers passed, no container left.')
PY

shopt -s nullglob
for folder in "$root"/factory/big-iron-inn/candidates/*/; do
  name="$(basename "$folder")"
  if [ ! -d "${folder}src" ] || [ "$(realpath "${folder}src")" != "${folder}src" ]; then
    echo "$name: no real src folder" | tee -a "$summary"
    continue
  fi
  classes="$(mktemp -d -p "$disk")"
  if ! compile "${folder}src" "$classes"; then
    echo "$name: does not compile" | tee -a "$summary"
    rm -rf "$classes"
    continue
  fi
  judge "$reports/$name.json" -- -v "$classes:/app:ro" "$image" "${start[@]}" java -cp /app inn.Main
  rm -rf "$classes"
  python -I - "$name" "$reports/$name.json" <<'PY' | tee -a "$summary"
import json, sys
report = json.load(open(sys.argv[2], encoding='utf-8'))
print(f'{sys.argv[1]}: {report["counts"]}')
for row in report['cases']:
    print(f'- {row["id"]} ({row["origin"]}): {row["result"]} {row["note"][:300]} {row.get("stderr", "")}')
PY
done
