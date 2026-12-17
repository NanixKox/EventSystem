#!/usr/bin/env bash

#---
BASE_URL="${BASE_URL:-http://localhost:8080}"
OUT_DIR="${OUT_DIR:-$(cd "$(dirname "$0")" && pwd)/results}"
mkdir -p "$OUT_DIR"
LOG="$OUT_DIR/functional-$(date +%Y%m%d-%H%M%S).log"
RUN=$(date +%s)
P="TEST-$RUN"
PASS=0; FAIL=0
TMP=$(mktemp)

#---
log()  { echo "$*" | tee -a "$LOG"; }
pass() { PASS=$((PASS+1)); log "  PASS: $1"; }
fail() { FAIL=$((FAIL+1)); log "  FAIL: $1"; }

call() {
  local title="$1" method="$2" path="$3" body="${4:-}"
  log ""; log "### $title"; log "> $method $BASE_URL$path"
  if [ -n "$body" ]; then
    log "> body: $body"
    STATUS=$(curl -s -o "$TMP" -w '%{http_code}' -X "$method" "$BASE_URL$path" \
      -H 'Content-Type: application/json' -d "$body")
  else
    STATUS=$(curl -s -o "$TMP" -w '%{http_code}' -X "$method" "$BASE_URL$path")
  fi
  BODY=$(cat "$TMP")
  log "< HTTP $STATUS"
  if command -v jq >/dev/null 2>&1 && echo "$BODY" | jq . >/dev/null 2>&1; then
    log "$(echo "$BODY" | jq .)"
  else
    log "< $BODY"
  fi
}

#---
expect_status() { if [ "$STATUS" = "$1" ]; then pass "status $1"; else fail "expected status $1, got $STATUS"; fi; }
expect_body()   { if echo "$BODY" | grep -q -E "$1"; then pass "response contains: $1"; else fail "response does NOT contain: $1"; fi; }
expect_no_body(){ if echo "$BODY" | grep -q -E "$1"; then fail "response contains (but should not): $1"; else pass "response does not contain: $1"; fi; }
expect_eq()     { if [ "$2" = "$3" ]; then pass "$1 = $3"; else fail "$1: expected $3, got '$2'"; fi; }

#---
first_id()   { echo "$BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2; }
on_hand()    { curl -s "$BASE_URL/api/inventory" | grep -o "\"productCode\":\"$1\",\"onHand\":[0-9]*" | cut -d: -f3; }

PROD()  { echo "{\"productCode\":\"$P\",\"name\":\"$1\",\"description\":\"test product\",\"price\":$2,\"defaultInventory\":$3}"; }
ORDER() { echo "{\"productCode\":\"$1\",\"quantity\":$2,\"customerEmail\":\"tester@example.com\",\"shippingAddress\":\"1 Test Street, Valletta\"}"; }

#---
log "Online Orders functional tests | $BASE_URL | $(date)"

#---
call "1.1 Health check" GET /actuator/health
expect_status 200; expect_body '"status":"UP"'

call "1.2 Seed data: list products" GET /api/products
expect_status 200; expect_body 'SKU-RED-MUG'; expect_body 'SKU-BLUE-NOTEBOOK'

call "1.3 Get product by code" GET /api/products/SKU-RED-MUG
expect_status 200; expect_body '"productCode":"SKU-RED-MUG"'

call "1.4 Get unknown product (404)" GET /api/products/NO-SUCH-PRODUCT
expect_status 404

#---
call "2.1 Create product (default inventory 10)" POST /api/products "$(PROD 'Test Product' 9.99 10)"
expect_status 201; expect_body "\"productCode\":\"$P\""
expect_eq "on-hand after product creation (catalog to inventory sync)" "$(on_hand $P)" 10

call "2.2 Update product (PUT)" PUT /api/products/$P "$(PROD 'Renamed Product' 19.99 10)"
expect_status 200; expect_body '"name":"Renamed Product"'; expect_body '"price":19.99'
expect_eq "on-hand after product update (unchanged, inventory was not empty)" "$(on_hand $P)" 10

call "2.3 Validation: price 0 and blank name (400)" POST /api/products \
  "{\"productCode\":\"BAD-$RUN\",\"name\":\"\",\"description\":\"x\",\"price\":0,\"defaultInventory\":1}"
expect_status 400

#---
call "3.1 List inventory" GET /api/inventory
expect_status 200; expect_body "\"productCode\":\"$P\""

call "3.2 Upsert inventory to 20" POST /api/inventory "{\"productCode\":\"$P\",\"onHand\":20}"
expect_status 201; expect_body '"onHand":20'

call "3.3 Restock +5" PUT /api/inventory/$P/restock/5
expect_status 200; expect_body '"onHand":25'

call "3.4 Restock unknown product (404)" PUT /api/inventory/NO-SUCH-PRODUCT/restock/5
expect_status 404

call "3.5 Validation: negative on-hand (400)" POST /api/inventory "{\"productCode\":\"$P\",\"onHand\":-1}"
expect_status 400

call "3.6 Reset on-hand to 10 for the remaining tests" POST /api/inventory "{\"productCode\":\"$P\",\"onHand\":10}"
expect_status 201; expect_body '"onHand":10'

#---
call "4.1 Order 3 units (happy path)" POST /api/orders "$(ORDER $P 3)"
expect_status 201; expect_body '"status":"SHIPPED"'; expect_body '"inventoryStatus":"RESERVED"'; expect_body '"shippingStatus":"CREATED"'
ORDER_ID=$(first_id)
expect_eq "on-hand after reserving 3 units" "$(on_hand $P)" 7

call "4.2 Shipment exists for the order" GET /api/shipments
expect_status 200; expect_body "\"orderId\":$ORDER_ID,"
SHIPMENT_ID=$(echo "$BODY" | grep -o "\"id\":[0-9]*,\"orderId\":$ORDER_ID," | head -1 | cut -d: -f2 | cut -d, -f1)
log "  (shipment id: $SHIPMENT_ID)"

call "4.3 Order 100 units, insufficient stock (INVENTORY_REJECTED)" POST /api/orders "$(ORDER $P 100)"
expect_status 201; expect_body '"status":"INVENTORY_REJECTED"'; expect_body '"inventoryStatus":"REJECTED"'; expect_body '"shippingStatus":"PENDING"'
REJECTED_ID=$(first_id)
expect_eq "on-hand after rejection (unchanged)" "$(on_hand $P)" 7

call "4.4 Rejected order has no shipment" GET /api/shipments
expect_no_body "\"orderId\":$REJECTED_ID,"

call "4.5 Order for unknown product (rejected)" POST /api/orders "$(ORDER UNKNOWN-$RUN 1)"
expect_status 201; expect_body '"status":"INVENTORY_REJECTED"'

call "4.6 Validation: quantity 0 (400)" POST /api/orders "$(ORDER $P 0)"
expect_status 400

call "4.7 Validation: invalid e-mail (400)" POST /api/orders \
  "{\"productCode\":\"$P\",\"quantity\":1,\"customerEmail\":\"not-an-email\",\"shippingAddress\":\"x\"}"
expect_status 400

call "4.8 Validation: blank shipping address (400)" POST /api/orders \
  "{\"productCode\":\"$P\",\"quantity\":1,\"customerEmail\":\"a@b.com\",\"shippingAddress\":\"\"}"
expect_status 400

call "4.9 List orders" GET /api/orders
expect_status 200; expect_body "\"id\":$ORDER_ID,"

#---
call "5.1 Cancel shipment" PUT /api/shipments/$SHIPMENT_ID/cancel
expect_status 200; expect_body '"status":"CANCELLED"'
expect_eq "on-hand after cancellation (stock returned)" "$(on_hand $P)" 10

call "5.2 Order after cancellation: CANCELLED / RELEASED" GET /api/orders
expect_body "\"id\":$ORDER_ID,[^}]*\"status\":\"CANCELLED\",\"inventoryStatus\":\"RELEASED\",\"shippingStatus\":\"CANCELLED\""

call "5.3 Cancelling again is idempotent" PUT /api/shipments/$SHIPMENT_ID/cancel
expect_status 200; expect_body '"status":"CANCELLED"'
expect_eq "on-hand after second cancellation (unchanged)" "$(on_hand $P)" 10

call "5.4 Cancel unknown shipment (404)" PUT /api/shipments/999999/cancel
expect_status 404

#---
call "6.1 Order exactly the whole stock (10 units)" POST /api/orders "$(ORDER $P 10)"
expect_status 201; expect_body '"status":"SHIPPED"'
expect_eq "on-hand after selling out" "$(on_hand $P)" 0

call "6.2 Order with empty stock" POST /api/orders "$(ORDER $P 1)"
expect_body '"status":"INVENTORY_REJECTED"'

#---
call "7.1 Notifications cover all event types" GET /api/notifications
expect_status 200
for t in ORDER_CREATED INVENTORY_RESERVED INVENTORY_REJECTED SHIPMENT_CREATED SHIPMENT_CANCELLED PRODUCT_UPDATED; do
  expect_body "\"type\":\"$t\""
done

#---
call "8.1 Final state: products"      GET /api/products
call "8.2 Final state: inventory"     GET /api/inventory
call "8.3 Final state: orders"        GET /api/orders
call "8.4 Final state: shipments"     GET /api/shipments
call "8.5 Final state: notifications" GET /api/notifications

#---
log ""; log "================ SUMMARY ================"
log "PASS: $PASS   FAIL: $FAIL"
log "Log written to: $LOG"
rm -f "$TMP"
[ "$FAIL" -eq 0 ]