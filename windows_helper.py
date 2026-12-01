"""Synthetic Windows elevated helper. No elevation or host mutation."""
from endpoint import main

if __name__ == "__main__":
    raise SystemExit(main("windows"))
