// Package beacon verifies a retained Quicknet pulse offline and derives one pair seed.
package beacon

import (
	"crypto/sha256"
	"encoding/binary"
	"encoding/hex"
	"errors"

	blst "github.com/supranational/blst/bindings/go"
)

const (
	chainHash = "52db9ba70e0cc0f6eaf7803dd07447a1f5477735fd3f661792ba94600c84e971"
	publicKey = "83cf0f2896adee7eb8b5f01fcad3912212c437e0073e911fb90022d3e760183c8c4b450b6a0a6c3ac6a5776a2d1064510d1fec758c921cc22b0e17e63aaf4bcb5ed66304de9cf809bd274ca73bab4af5a6e9c76a4bc09e76eae8991ef5ece45a"
	scheme    = "bls-unchained-g1-rfc9380"
	blsDomain = "BLS_SIG_BLS12381G1_XMD:SHA-256_SSWU_RO_NUL_"
	seedLabel = "POSTTRAN-BEACON-SEED-v1"
)

// Chain comes from the verified mandate, independently of the mirror response.
type Chain struct {
	Hash, PublicKey, Scheme string
	Genesis, Period         uint64
}

func Quicknet() Chain {
	return Chain{Hash: chainHash, PublicKey: publicKey, Scheme: scheme, Genesis: 1692803367, Period: 3}
}

type Pulse struct {
	Round      uint64
	Signature  string
	Randomness *string // Some mirror formats omit this redundant hash.
}

// Derive takes the exact round from the verified public lock. It has no clock,
// mirror fallback, arm selector, signing operation, or network transport.
func Derive(chain Chain, commitment [32]byte, lockedRound uint64, pulse Pulse) ([32]byte, error) {
	var zero [32]byte
	if chain != Quicknet() {
		return zero, errors.New("beacon-chain")
	}
	if lockedRound == 0 || pulse.Round != lockedRound {
		return zero, errors.New("beacon-round")
	}
	if len(pulse.Signature) != 96 {
		return zero, errors.New("beacon-signature-length")
	}
	sigBytes, err := hex.DecodeString(pulse.Signature)
	if err != nil || hex.EncodeToString(sigBytes) != pulse.Signature {
		return zero, errors.New("beacon-signature-encoding")
	}
	keyBytes, err := hex.DecodeString(publicKey)
	if err != nil {
		return zero, errors.New("beacon-key-encoding")
	}
	key := new(blst.P2Affine).Uncompress(keyBytes)
	sig := new(blst.P1Affine).Uncompress(sigBytes)
	if key == nil || sig == nil || !key.KeyValidate() || !sig.SigValidate(true) {
		return zero, errors.New("beacon-point")
	}
	var roundBE [8]byte
	binary.BigEndian.PutUint64(roundBE[:], lockedRound)
	message := sha256.Sum256(roundBE[:])
	if !sig.Verify(true, key, true, message[:], []byte(blsDomain)) {
		return zero, errors.New("beacon-signature")
	}
	randomness := sha256.Sum256(sigBytes)
	if pulse.Randomness != nil && *pulse.Randomness != hex.EncodeToString(randomness[:]) {
		return zero, errors.New("beacon-randomness")
	}
	chainBytes, err := hex.DecodeString(chain.Hash)
	if err != nil {
		return zero, errors.New("beacon-chain-hash")
	}
	preimage := append([]byte(seedLabel), commitment[:]...)
	preimage = append(preimage, chainBytes...)
	preimage = append(preimage, roundBE[:]...)
	preimage = append(preimage, randomness[:]...)
	return sha256.Sum256(preimage), nil
}
