#!/usr/bin/env bash
# ═══════════════════════════════════════════════════════
# grpcurl test scripts for matching-service (port 9090)
# Prerequisites: grpcurl installed (brew install grpcurl)
#               proto file at contracts/matching.proto
# ═══════════════════════════════════════════════════════

GRPC_HOST="localhost:9090"
PROTO="../../contracts/matching.proto"

echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo " 1. Register a freelancer (unary)"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
grpcurl -plaintext \
  -import-path "$(dirname "$PROTO")" \
  -proto matching.proto \
  -d '{
    "name": "Ahmed Ben Salah",
    "email": "ahmed@dev.tn",
    "skills": ["Java","Spring Boot","Docker","Kubernetes"]
  }' \
  $GRPC_HOST \
  tn.freelance.matching.v1.MatchingService/RegisterFreelancer

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo " 2. MatchFreelancers – unary RPC"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
grpcurl -plaintext \
  -import-path "$(dirname "$PROTO")" \
  -proto matching.proto \
  -d '{
    "mission_id": "demo-mission-001",
    "required_skills": ["Java","Docker"],
    "max_results": 5
  }' \
  $GRPC_HOST \
  tn.freelance.matching.v1.MatchingService/MatchFreelancers

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo " 3. StreamMatches – server streaming RPC"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
grpcurl -plaintext \
  -import-path "$(dirname "$PROTO")" \
  -proto matching.proto \
  -d '{
    "mission_id": "demo-mission-001",
    "required_skills": ["Java","Docker"]
  }' \
  $GRPC_HOST \
  tn.freelance.matching.v1.MatchingService/StreamMatches

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo " Done!"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
