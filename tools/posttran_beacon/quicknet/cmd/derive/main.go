// Command derive reads one installation-provided JSON request and returns the verified seed.
package main

import (
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"os"

	beacon "lightyear.example/posttran/beacon/quicknet"
)

type request struct {
	Chain      beacon.Chain
	Commitment string
	Round      uint64
	Pulse      beacon.Pulse
}

func derive(in io.Reader) (string, error) {
	var req request
	data := &io.LimitedReader{R: in, N: 8193}
	dec := json.NewDecoder(data)
	dec.DisallowUnknownFields()
	if err := dec.Decode(&req); err != nil {
		return "", err
	}
	if err := dec.Decode(new(any)); err != io.EOF || data.N == 0 {
		return "", errors.New("request-size-or-trailer")
	}
	b, err := hex.DecodeString(req.Commitment)
	if err != nil || len(b) != 32 || hex.EncodeToString(b) != req.Commitment {
		return "", errors.New("commitment")
	}
	seed, err := beacon.Derive(req.Chain, [32]byte(b), req.Round, req.Pulse)
	if err != nil {
		return "", err
	}
	return hex.EncodeToString(seed[:]), nil
}

func main() {
	s, err := derive(os.Stdin)
	if err != nil {
		fmt.Fprintln(os.Stderr, "EXACT-ROUND REFUSED")
		os.Exit(2)
	}
	fmt.Println(s)
}
