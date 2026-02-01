#!/bin/bash
# scripts/test-api.sh

echo "Testing Recommendation API..."
echo ""

curl -X POST http://localhost:8080/api/recommend \
  -H "Content-Type: application/json" \
  -d '{
    "requestId": "test-001",
    "userContext": {
      "userId": "user_123",
      "deviceId": "device_456",
      "platform": "ios",
      "recentItems": ["item_1", "item_2"]
    },
    "pageSize": 10
  }' | python3 -m json.tool

echo ""
echo "Test completed!"
