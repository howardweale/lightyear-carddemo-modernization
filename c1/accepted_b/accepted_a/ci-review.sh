#!/usr/bin/env bash
# Future isolated public CI only. Takes already-staged fixture bytes, wheels and image.
set -eu -o pipefail
test "${GITHUB_ACTIONS:-}" = true
test "${RUNNER_ENVIRONMENT:-}" = github-hosted
test "${RUNNER_OS:-}" = Linux
test "${RUNNER_ARCH:-}" = X64
test "$#" = 3
archive=$(realpath -e "$1")
wheels=$(realpath -e "$2")
out=$(realpath -m "$3")
cd "$(dirname "$0")"
umask 077
mkdir "$out"
printf '%s  %s\n' fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6 "$archive" | sha256sum --check
python3.12 -m venv "$out/venv"
python="$out/venv/bin/python"
"$python" -m pip --isolated install --no-index --only-binary=:all: --require-hashes --find-links "$wheels" -r requirements.lock
"$python" -m pip freeze > "$out/versions.txt"
image='docker.io/library/postgres@sha256:c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03'
test -z "${DOCKER_HOST:-}"
test "$(docker context inspect --format '{{.Endpoints.docker.Host}}')" = 'unix:///var/run/docker.sock'
test "$(docker image inspect --format '{{.Os}}/{{.Architecture}}' "$image")" = 'linux/amd64'
docker image inspect --format '{{json .RepoDigests}}' "$image" > "$out/image-digests.json"
"$python" -c 'import json,sys; d=sys.argv[2].split("@")[1]; sys.exit(0 if any(x.split("@")[-1]==d for x in json.load(open(sys.argv[1]))) else 1)' "$out/image-digests.json" "$image"
sock_parent=$(mktemp -d)
export PARITY_SOCKET="$sock_parent/socket"
mkdir "$PARITY_SOCKET"
cid=$(docker run --detach --pull=never --network=none --mount "type=bind,src=$PARITY_SOCKET,dst=/var/run/postgresql" -e POSTGRES_HOST_AUTH_METHOD=trust -e 'POSTGRES_INITDB_ARGS=--encoding=UTF8 --locale=C' "$image" -c listen_addresses= -c max_connections=90 -c fsync=on -c synchronous_commit=on)
close_fixture() {
    rc=$?
    trap - EXIT
    if (( rc != 0 )); then
        docker logs "$cid" > "$out/partial-engine.log" 2>&1 || true
        case ${PARITY_DATABASE:-} in
            a_replay_normal|a_replay_ambiguous|a_mixed_normal|a_mixed_ambiguous)
                docker exec "$cid" pg_dump -U postgres --no-owner --no-privileges -n ctl "$PARITY_DATABASE" > "$out/partial-control.sql" || true ;;
        esac
    fi
    docker rm --force --volumes "$cid" >/dev/null || exit 1
    exit "$rc"
}
trap close_fixture EXIT
ready=false
for ((i=0; i<90; i++)); do
    if docker exec "$cid" sh -c 'test "$(cat /proc/1/comm)" = postgres && pg_isready -q -U postgres'; then ready=true; break; fi
    sleep 1
done
test "$ready" = true
psql_in() { docker exec -i "$cid" psql -X -v ON_ERROR_STOP=1 -U postgres "$@"; }
psql_in -d postgres <<'SQL'
CREATE ROLE a_worker0 LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_worker1 LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_reader LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_scheduler LOGIN NOSUPERUSER NOBYPASSRLS;
SQL
for mode in replay mixed; do
    for variant in normal ambiguous; do
        export PARITY_DATABASE="a_${mode}_${variant}"
        db=$PARITY_DATABASE
        psql_in -d postgres -c "CREATE DATABASE $db"
        psql_in -d postgres -c "REVOKE ALL ON DATABASE $db FROM PUBLIC; GRANT CONNECT ON DATABASE $db TO a_worker0,a_worker1,a_scheduler,a_reader"
        psql_in -d "$db" < control.sql
        target="$out/${mode}-${variant}"
        "$python" -B run_increment.py "$mode" "$variant" "$archive" "$target"
        if [[ $mode == replay ]]; then
            PARITY_TEST_REFERENCE="$target/reference/$variant" "$python" -B -m unittest -v test_control
        fi
        docker exec "$cid" pg_dump -U postgres --no-owner --no-privileges -n ctl "$db" > "$target/control-dump.sql"
    done
done
