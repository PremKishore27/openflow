#!/bin/bash
# Runs the iPhone's shared text rules on this Mac and checks them against the shared examples.
set -euo pipefail
cd "$(dirname "$0")/.."
out="$(mktemp -d)/openflow-swift-check"
swiftc -o "$out" ios/Shared/*.swift scripts/swift-check/main.swift
"$out" shared-tests/formatting-cases.tsv
