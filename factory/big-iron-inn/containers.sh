# Containers for submitted programs, shared by judge_candidates.sh and compare_candidates.sh.
# A submitted program gets no network and no repository.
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

sources_of() { # submissions folder, name: prints its source folder. NAME-diagnostic is a copy of NAME with its patch applied.
  local submissions="$1" name="${2%-diagnostic}" copy
  local folder="$root/factory/big-iron-inn/$submissions/$name/src"
  if [ "$name" != "$2" ]; then
    copy="$(mktemp -d)"
    cp -r "$folder" "$copy/src"
    patch --quiet --fuzz=0 --strip=1 --directory="$copy" \
      < "$root/factory/big-iron-inn/diagnostics/$submissions-$name.patch" >&2 || return 1
    folder="$copy/src"
  fi
  echo "$folder"
}

no_container_left() {
  if [ -n "$(docker ps --all --quiet --filter label=big-iron-inn)" ]; then
    echo 'Harness failure: a candidate container is still there' | tee -a "$summary"
    exit 1
  fi
}

docker pull --quiet "$image"
docker pull --quiet "$python_image"
