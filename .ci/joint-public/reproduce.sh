#!/usr/bin/env bash
# Attended operator only. Inputs are public source and reviewed CI receipt bytes.
set -euo pipefail
umask 077
[[ $# = 3 ]] || { echo 'Usage: bash reproduce.sh CHECKOUT CI_RECEIPT_DIR NEW_EXT4_OUTPUT'; exit 2; }
kit=$(cd -- "$(dirname -- "$0")" && pwd -P)
repo=$(cd -- "$1" && pwd -P)
ci=$(cd -- "$2" && pwd -P)
parent=$(cd -- "$(dirname -- "$3")" && pwd -P)
leaf=$(basename -- "$3")
[[ "$leaf" =~ ^[a-zA-Z0-9_-]+$ ]] && [[ "$(stat -f -c %T "$parent")" == ext2/ext3 ]] && [[ "$(stat -c '%a:%u' "$parent")" == "700:$(id -u)" ]] || { echo 'REFUSED output parent'; exit 2; }
[[ $(id -u) != 0 && "$parent/" != "$repo/"* && "$parent/" != "$ci/"* ]] || { echo 'REFUSED account or output path'; exit 2; }
export GIT_NO_REPLACE_OBJECTS=1
commit=e2dcf33c294b8517eedcdf7d920c8ec466d8a166
tree=de3213a69dee288a9c1b8f77fc7bfafd42dffe45
[[ "$(git -C "$repo" rev-parse HEAD)" = "$commit" && "$(git -C "$repo" rev-parse "$commit^{tree}")" = "$tree" ]] || { echo 'REFUSED source'; exit 2; }
# Only named public Git objects enter the container. Ignore local checkout/scratch files.
out="$parent/$leaf"
mkdir -- "$out"
mkdir -- "$out/source" "$out/context" "$out/results" "$out/ci" "$out/driver"
( cd "$ci" && sha256sum --strict -c "$kit/CI-SHA256SUMS" )
while read -r sum name; do cp -- "$ci/$name" "$out/ci/$name"; done < "$kit/CI-SHA256SUMS"
( cd "$out/ci" && sha256sum --strict -c "$kit/CI-SHA256SUMS" )
cp -- "$kit/reproduce.py" "$out/driver/"
git -C "$repo" archive "$commit" -- src/lightyear_mainframe src/lightyear_business_rules tools/legacy_twin spec/mainframe docs/factory/twin-limits.md docs/factory/decision-classification.json | tar -xf - -C "$out/source"
mkdir -p "$out/context/tools/legacy_twin"
cp "$out/source/tools/legacy_twin/"{reproducible.Containerfile,install-pinned.sh} "$out/context/tools/legacy_twin/"
# Keep only the public scratch directories in the mount set.
docker_cli=/usr/bin/docker
[[ -x "$docker_cli" ]] || { echo 'REFUSED local Docker client'; exit 2; }
D=("$docker_cli" --host unix:///var/run/docker.sock)
arch=$("${D[@]}" info --format '{{.OSType}}/{{.Architecture}}')
prior=$("${D[@]}" ps -aq)
[[ "$arch" =~ ^linux/(x86_64|amd64)$ && -z "$prior" ]] || { echo 'REFUSED engine'; exit 2; }
base=ubuntu@sha256:f610ab94648195aa356059f5b41d6085c9d4d903c072430cdd1af7bdb646106b
"${D[@]}" image inspect "$base" --format '{{range .RepoDigests}}{{println .}}{{end}}' | grep -Fx "$base" >/dev/null || { echo 'REFUSED base missing or digest mismatch'; exit 2; }
"${D[@]}" build --pull=false --no-cache --platform linux/amd64 --iidfile "$out/toolchain.iid" -f "$out/context/tools/legacy_twin/reproducible.Containerfile" "$out/context" > "$out/toolchain-build.log" 2>&1
iid=$(cat "$out/toolchain.iid")
[[ "$iid" =~ ^sha256:[0-9a-f]{64}$ && "$("${D[@]}" image inspect "$iid" --format '{{.Os}}/{{.Architecture}}')" == linux/amd64 ]]
"${D[@]}" run --pull=never --rm --network none --platform linux/amd64 --read-only --cap-drop ALL --security-opt no-new-privileges --user "$(id -u):$(id -g)" --tmpfs /tmp:rw,exec,mode=1777 --mount "type=bind,src=$out/source,dst=/source,readonly" --mount "type=bind,src=$out/ci,dst=/ci,readonly" --mount "type=bind,src=$out/driver,dst=/driver,readonly" --mount "type=bind,src=$out/results,dst=/output" --env PYTHONPATH=/source/src:/source --env PYTHONDONTWRITEBYTECODE=1 --workdir /source "$iid" python3 -B /driver/reproduce.py | tee "$out/build.stdout"
remaining=$("${D[@]}" ps -aq)
[[ -z "$remaining" ]] || { echo 'REFUSED engine close-out'; exit 2; }
( cd "$out" && sha256sum toolchain.iid results/a9/reproduction.json results/two-machine-comparison.json results/PUBLIC-REPRODUCTION.json )
