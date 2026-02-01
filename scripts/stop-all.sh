#!/bin/bash
# scripts/stop-all.sh

echo "Stopping all recommendation services..."
pkill -f "rec-recall" || true
pkill -f "rec-prerank" || true
pkill -f "rec-rank" || true
pkill -f "rec-rerank" || true
pkill -f "rec-mix" || true
pkill -f "rec-gateway" || true
echo "All services stopped."
