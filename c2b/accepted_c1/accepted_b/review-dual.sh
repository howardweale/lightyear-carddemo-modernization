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
export PYTHONPATH="$PWD/accepted_a"
umask 077
mkdir "$out"
printf '%s  %s\n' fb074ef6d475d75bcf947b49a31748dfc9ca3f05512a0a610d9fb44e62c856c6 "$archive" | sha256sum --check
python3.12 -m venv "$out/venv"
python="$out/venv/bin/python"
"$python" -m pip --isolated install --no-index --only-binary=:all: --require-hashes --find-links "$wheels" -r accepted_a/requirements.lock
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
cid=$(docker run --detach --pull=never --network=none --mount "type=bind,src=$PARITY_SOCKET,dst=/var/run/postgresql" -e POSTGRES_HOST_AUTH_METHOD=trust -e 'POSTGRES_INITDB_ARGS=--encoding=UTF8 --locale=C' "$image" -c listen_addresses= -c max_connections=160 -c fsync=on -c synchronous_commit=on)
close_fixture() {
    rc=$?
    trap - EXIT
    if (( rc != 0 )); then
        case ${ENDPOINT_DATABASE:-} in
            b_endpoint_normal|b_endpoint_ambiguous)
                docker exec "$cid" pg_dump -U postgres --no-owner --no-privileges -n ep "$ENDPOINT_DATABASE" > "$out/partial-endpoint.sql" || true ;;
        esac
        docker logs "$cid" > "$out/partial-engine.log" 2>&1 || true
        case ${PARITY_DATABASE:-} in
            a_mixed_normal|a_mixed_ambiguous)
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
CREATE ROLE b_reader LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE b_coordinator LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE b_t0 LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE b_t1 LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_worker0 LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_worker1 LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_reader LOGIN NOSUPERUSER NOBYPASSRLS;
CREATE ROLE a_scheduler LOGIN NOSUPERUSER NOBYPASSRLS;
SQL

for variant in normal ambiguous; do
    export PARITY_DATABASE="a_mixed_$variant" ENDPOINT_DATABASE="b_endpoint_$variant"
    psql_in -d postgres -c "CREATE DATABASE $PARITY_DATABASE"
    psql_in -d postgres -c "REVOKE ALL ON DATABASE $PARITY_DATABASE FROM PUBLIC; GRANT CONNECT ON DATABASE $PARITY_DATABASE TO a_worker0,a_worker1,a_scheduler,a_reader"
    psql_in -d postgres -c "CREATE DATABASE $ENDPOINT_DATABASE"
    psql_in -d postgres -c "REVOKE ALL ON DATABASE $ENDPOINT_DATABASE FROM PUBLIC; GRANT CONNECT ON DATABASE $ENDPOINT_DATABASE TO b_t0,b_t1,b_coordinator,b_reader"
    psql_in -d "$PARITY_DATABASE" < accepted_a/control.sql
    psql_in -d "$ENDPOINT_DATABASE" < endpoint.sql
    target="$out/dual-$variant"
    "$python" -B run_dual.py "$archive" "$target" "$variant"
    DUAL_EXPORT="$target/$variant" "$python" -B -m unittest -v test_dual
    "$python" -B offline.py "$target/$variant" "$variant"
    docker exec "$cid" pg_dump -U postgres --no-owner --no-privileges -n ctl "$PARITY_DATABASE" > "$target/control-dump.sql"
    docker exec "$cid" pg_dump -U postgres --no-owner --no-privileges -n ep "$ENDPOINT_DATABASE" > "$target/endpoint-dump.sql"
done
