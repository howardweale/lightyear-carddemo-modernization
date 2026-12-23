#!/usr/bin/env bash
# Send two translations the same random key sequences and report where they differ.
# This reports results: a difference is a finding. Only a broken harness fails the job.
# Usage: compare_candidates.sh STAGE LEFT RIGHT WALKS, with two folder names under candidates/ or candidates-stage-2/.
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
  source="$root/factory/big-iron-inn/$submissions/$name/src"
  mkdir "$disk/$name"
  if [ ! -d "$source" ] || [ "$(realpath "$source")" != "$source" ] || ! compile "$source" "$disk/$name"; then
    echo "Harness failure: $name has no real src folder, or does not compile" | tee -a "$summary"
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
python -I - "$reports" "$left" "$right" <<'PY' | tee -a "$summary"
import json, sys
folder, left, right = sys.argv[1:]
planted, first, second = (json.load(open(f'{folder}/{name}.json', encoding='utf-8'))
                          for name in ('planted', f'self-{left}', f'self-{right}'))
if {row['signature'][5:] for row in planted['findings']} != {' F10: data in ROM'}:
    sys.exit(f'Harness failure: the planted fault gave {planted["findings"]}')
for name, report in ((left, first), (right, second)):
    if report['findings']:
        sys.exit(f'Harness failure: {name} differs from itself: {report["findings"]}')
print(f'Left is {left}, right is {right}. A planted fault was found, and each agreed with itself.')
PY

compare "$reports/compared.json" --left "$disk/$left" --right "$disk/$right" --walks "$walks" -- "${java[@]}"
python -I - "$reports/compared.json" <<'PY' | tee -a "$summary"
import json, sys
compared = json.load(open(sys.argv[1], encoding='utf-8'))
print(f'{compared["walks"]} random walks, {compared["walks without a difference"]} without a difference, '
      f'{compared["agreed"].get("screens", 0)} screens the same.')
for row in compared['findings']:
    print(f'- {row["signature"]} ({row["times"]} times in {row["walks"]} walks)')
PY
# Everything needed to check a finding against the source, in the job's log.
cat "$reports/compared.json"
