package beacon

import (
	"encoding/hex"
	"strings"
	"testing"
)

const historicSignature = "b55e7cb2d5c613ee0b2e28d6750aabbb78c39dcc96bd9d38c2c2e12198df95571de8e8e402a0cc48871c7089a2b3af4b"
const historicRandomness = "1466a6cd24e327188770752f6134001c64d6efcc590ccc26b721611ad96f165a"

func TestHistoricalQuicknet(t *testing.T) {
	r := historicRandomness
	for _, supplied := range []*string{&r, nil} {
		seed, err := Derive(Quicknet(), [32]byte{}, 1, Pulse{1, historicSignature, supplied})
		if err != nil || hex.EncodeToString(seed[:]) != "aca50683d6624033e6903ee92950a00acc150b671458c3aa5ed76959e5bbe07d" {
			t.Fatalf("historical vector: %x, %v", seed, err)
		}
	}
}

func TestRefusals(t *testing.T) {
	badRandomness := strings.Repeat("00", 32)
	badChain := Quicknet()
	badChain.PublicKey = strings.Repeat("00", 96)
	for _, tc := range []struct {
		name string
		c    Chain
		r    uint64
		p    Pulse
	}{
		{"wrong member", badChain, 1, Pulse{1, historicSignature, nil}},
		{"wrong round", Quicknet(), 2, Pulse{1, historicSignature, nil}},
		{"signature for another round", Quicknet(), 2, Pulse{2, historicSignature, nil}},
		{"false randomness", Quicknet(), 1, Pulse{1, historicSignature, &badRandomness}},
		{"infinity", Quicknet(), 1, Pulse{1, "c0" + strings.Repeat("00", 47), nil}},
		{"encoding", Quicknet(), 1, Pulse{1, strings.ToUpper(historicSignature), nil}},
	} {
		t.Run(tc.name, func(t *testing.T) {
			if _, err := Derive(tc.c, [32]byte{}, tc.r, tc.p); err == nil {
				t.Fatal("unexpected acceptance")
			}
		})
	}
}
