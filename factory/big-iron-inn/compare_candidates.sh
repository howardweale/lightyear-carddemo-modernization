#!/usr/bin/env bash
# Send two translations the same random key sequences and report where they differ.
# This reports results: a difference is a finding. Only a broken harness fails the job, or a translation that
# cannot be compared because it does not compile or gives different answers to the same keys.
# Usage: compare_candidates.sh STAGE LEFT RIGHT WALKS, with two folder names under candidates/ or candidates-stage-STAGE/.
# NAME-diagnostic is a copy of NAME with its patch in diagnostics/ applied. It is not a submission.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd -P)"
source "$root/factory/big-iron-inn/containers.sh"
stage="$1" left="$2" right="$3" walks="$4"
submissions=candidates
[ "$stage" = 1 ] || submissions="candidates-stage-$stage"

compare() { # report, comparison options, --, container options, image, command
  local report="$1" options=() status=0
  shift
  while [ "$1" != -- ]; do options+=("$1"); shift; done
  shift
  python -B "$root/tools/big_iron_inn_compare.py" --stage "$stage" --disk "$disk" --out "$report" "${options[@]}" -- \
    "${closed[@]}" --name '{name}' -v '{work}/seed:{work}/seed:ro' -v '{work}/out:{work}/out' "$@" >/dev/null || status=$?
  if [ "$status" != 0 ] && [ "$status" != 3 ]; then
    echo "Harness failure: the comparison ended with $status" | tee -a "$summary"
    exit 1
  fi
  no_container_left
}

for name in "$left" "$right"; do
  source="$(sources_of "$submissions" "$name")"
  mkdir "$disk/$name"
  if [ ! -d "$source" ] || [ "$(realpath "$source")" != "$source" ] || ! compile "$source" "$disk/$name"; then
    echo "Nothing to compare: $name has no real src folder, or does not compile" | tee -a "$summary"
    exit 1
  fi
done
java=(-v '{side}:/app:ro' "$image" "${start[@]}" java -cp /app inn.Main)

# First prove the harness: a planted fault is found, and each translation agrees with itself.
compare "$reports/planted.json" --left none --right data --walks 20 -- -v "$root:/repo:ro" "$python_image" "${start[@]}" \
  python -B /repo/tests/fixtures/big_iron_inn/echo.py '{side}' "$stage"
for name in "$left" "$right"; do
  compare "$reports/self-$name.json" --left "$disk/$name" --right "$disk/$name" --walks 20 -- "${java[@]}"
done
python -I - "$reports" "$stage" "$left" "$right" <<'PY' | tee -a "$summary"
import json, sys
folder, stage, left, right = sys.argv[1:]
planted, first, second = (json.load(open(f'{folder}/{name}.json', encoding='utf-8'))
                          for name in ('planted', f'self-{left}', f'self-{right}'))
faults = {row['signature'] for row in planted['findings']}
# From stage 2 on, the fault must also be found on a screen that stage 1 does not have, and in stage 3 after a job.
places = {fault.split(':')[0] for fault in faults}
only_check_in = places == {'BI04A F10'}
if {fault.split(': ')[1] for fault in faults} != {'data in ROM'} or only_check_in != (stage == '1') \
        or ('JOB BJ02' in places) != (stage == '3'):
    sys.exit(f'Harness failure: the planted fault gave {planted["findings"]}')
print(f'Left is {left}, right is {right}. A planted fault was found.')
for name, report in ((left, first), (right, second)):
    # A program that breaks the protocol both times agrees with itself. That is its own fault, not the harness's.
    shown = [(row, row['examples'][0]['shown'][0]) for row in report['findings']]
    broke = [row for row, first in shown if first['where'] == 'answer' and first['left'] == first['right']]
    if broke != report['findings']:
        sys.exit(f'Nothing to compare: {name} differs from itself: {report["findings"]}')
    print(f'{name} agreed with itself in {report["walks"]} walks.')
    for row in broke:
        print(f'- {name}, both times: {row["signature"]} ({row["times"]} times)')
PY

compare "$reports/compared.json" --left "$disk/$left" --right "$disk/$right" --walks "$walks" -- "${java[@]}"
python -I - "$reports/compared.json" <<'PY' | tee -a "$summary"
import json, sys
compared = json.load(open(sys.argv[1], encoding='utf-8'))
print(f'{compared["walks"]} random walks, {compared["walks without a difference"]} without a difference, '
      f'{compared["agreed"].get("screens", 0)} screens and {compared["agreed"].get("jobs", 0)} jobs the same.')
for row in compared['findings']:
    print(f'- {row["signature"]} ({row["times"]} times in {row["walks"]} walks)')
PY
# Everything needed to check a finding against the source, in the job's log.
cat "$reports/compared.json"
