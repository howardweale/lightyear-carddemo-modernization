"""Private installation entry, with no environment-selected adapter or provider fallback."""
import argparse
import sys
from .paired_run import score, sign_and_go


def main(argv=None):
    parser = argparse.ArgumentParser(prog="posttran-beacon")
    parser.add_argument("action", choices=("sign-and-go", "reveal-score"))
    args = parser.parse_args(argv)
    try:
        # Separately installed, reviewed service adapter. -I excludes cwd/PYTHONPATH.
        if not sys.flags.isolated:
            raise ValueError("isolated-python-required")
        from .installed_lock import verify_before_use  # PR 5 reviewed lock consumer
        from lightyear_beacon_installation import open_governing_installation
        with open_governing_installation() as install:
            raw = install.reviewed_mandate()
            verify_before_use(install, raw)
            result = (sign_and_go if args.action == "sign-and-go" else score)(install, raw)
            sys.stdout.buffer.write(result)
    except (KeyboardInterrupt, Exception):
        print("POSTTRAN-BEACON REFUSED", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
