#!/usr/bin/env bash
# Compile and judge each submitted translation in containers without network or repository access.
# This reports results: a wrong translation is a finding. Only a broken harness fails the job.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd -P)"
source "$root/factory/big-iron-inn/containers.sh"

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
  no_container_left
}

# First prove the harness: a wrong program that looks for gaps in its container, one that never
# answers, and right answers replayed. Only the replay may see the repository.
classes="$(mktemp -d -p "$disk")"
compile "$root/tests/fixtures/big_iron_inn/probe" "$classes"
judge "$reports/probe.json" -- -v "$classes:/app:ro" "$image" "${start[@]}" java -cp /app inn.Main "$root"
rm -rf "$classes"
judge "$reports/silent.json" --case AS-040 --timeout 5 -- "$image" "${start[@]}" sleep 600
for right in 1:SD-01 1:SD-04 3:AS-092 3:SB-211; do
  case="${right#*:}"
  judge "$reports/right-$case.json" --stage "${right%:*}" --case "$case" -- -v "$root:/repo:ro" "$python_image" "${start[@]}" \
    python -B /repo/tests/fixtures/big_iron_inn/replay.py "$case" none
done
python -I - "$reports" <<'PY' | tee -a "$summary"
import json, sys
names = ('probe', 'silent', 'right-SD-01', 'right-SD-04', 'right-AS-092', 'right-SB-211')
probe, silent, *right = (json.load(open(f'{sys.argv[1]}/{name}.json', encoding='utf-8'))['cases'] for name in names)
wanted = "step 1: screen: expected 'BI00A', got 'PROBE'"
wrong = [row for row in probe if row['result'] != 'failed' or not row['note'].startswith(wanted)]
wrong += [row for row in silent if row['note'] != 'no complete answer in time']
wrong += [row for rows in right for row in rows if row['result'] != 'passed']
if wrong or [len(probe), len(silent), *map(len, right)] != [18, 1, 1, 1, 1, 1]:
    sys.exit(f'Harness failure: {wrong}')
print('Checked in containers: no repository at its path, no network but loopback, a read-only seed, '
      'a silent program stopped, right answers passed with and without batch jobs, no container left.')
PY

run_one() { # folder under factory/big-iron-inn, name, the stages whose cases it must pass
  local source classes stage report submissions="$1" name="$2"
  shift 2
  source="$(sources_of "$submissions" "$name")"
  if [ ! -d "$source" ] || [ "$(realpath "$source")" != "$source" ]; then
    echo "$submissions/$name: no real src folder" | tee -a "$summary"
    return
  fi
  classes="$(mktemp -d -p "$disk")"
  if ! compile "$source" "$classes"; then
    echo "$submissions/$name: does not compile" | tee -a "$summary"
    rm -rf "$classes"
    return
  fi
  for stage in "$@"; do
    report="$reports/$submissions-$name-$stage.json"
    judge "$report" --stage "$stage" -- -v "$classes:/app:ro" "$image" "${start[@]}" java -cp /app inn.Main
    python -I - "$submissions/$name, stage $stage cases" "$report" <<'PY' | tee -a "$summary"
import json, sys
report = json.load(open(sys.argv[2], encoding='utf-8'))
print(f'{sys.argv[1]}: {report["counts"]}')
for row in report['cases']:
    print(f'- {row["id"]} ({row["origin"]}): {row["result"]} {row["note"][:300]} {row.get("stderr", "")}')
PY
  done
  rm -rf "$classes"
}

run_stage() { # folder under factory/big-iron-inn, the stages whose cases it must pass
  local folder submissions="$1"
  shift
  for folder in "$root/factory/big-iron-inn/$submissions"/*/; do
    run_one "$submissions" "$(basename "$folder")" "$@"
  done
}

shopt -s nullglob
run_stage candidates 1
# Each stage includes the programs of those before it, so its submissions must pass their cases too.
run_stage candidates-stage-2 1 2
run_stage candidates-stage-3 1 2 3
echo 'Not a submission: a copy with one letter added, to see whether that explains all its failures.' | tee -a "$summary"
run_one candidates-stage-2 gpt-6.3-astra-diagnostic 1 2
