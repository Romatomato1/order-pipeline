#!/usr/bin/env python3
"""Places random orders against order-service to exercise the pipeline.

With the default 30% simulated failure rate in fulfillment-service, a
sustained run demonstrates all three code paths in the Grafana dashboard:
successful fulfillment, retried-then-recovered, and dead-lettered after
retries are exhausted.

Usage:
    python scripts/load-generator.py --rate 5 --duration 60
    python scripts/load-generator.py --count 50
"""
import argparse
import random
import time
import urllib.error
import urllib.request
import json

SKUS = ["SKU-SHOES-001", "SKU-JACKET-014", "SKU-BAG-022", "SKU-WATCH-007", "SKU-SCARF-030"]


def place_order(base_url: str) -> tuple[int, str]:
    payload = {
        "customerId": f"customer-{random.randint(1, 200)}",
        "sku": random.choice(SKUS),
        "quantity": random.randint(1, 3),
        "amountCents": random.randint(1500, 25000),
    }
    body = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        f"{base_url}/orders",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            return resp.status, resp.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8")
    except urllib.error.URLError as e:
        return 0, str(e.reason)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base-url", default="http://localhost:8081", help="order-service base URL")
    parser.add_argument("--rate", type=float, default=3.0, help="orders per second")
    parser.add_argument("--duration", type=float, help="run for this many seconds")
    parser.add_argument("--count", type=int, help="place exactly this many orders (overrides --duration)")
    args = parser.parse_args()

    if not args.count and not args.duration:
        args.duration = 30.0

    interval = 1.0 / args.rate if args.rate > 0 else 0
    placed, ok, failed = 0, 0, 0
    start = time.time()

    print(f"Placing orders against {args.base_url} at {args.rate}/s ...")
    while True:
        if args.count and placed >= args.count:
            break
        if args.duration and (time.time() - start) >= args.duration:
            break

        status, body = place_order(args.base_url)
        placed += 1
        if 200 <= status < 300:
            ok += 1
            order_id = json.loads(body).get("id", "?") if body else "?"
            print(f"[{placed}] 201 Created  order={order_id}")
        else:
            failed += 1
            print(f"[{placed}] {status} FAILED  {body[:120]}")

        time.sleep(interval)

    elapsed = time.time() - start
    print(f"\nDone. Placed {placed} orders ({ok} accepted, {failed} rejected) in {elapsed:.1f}s.")
    print("Watch the Grafana dashboard at http://localhost:3000 to see fulfillment "
          "succeed, retry, and dead-letter in real time.")
    print(f"Order IDs can be looked up via GET {args.base_url}/orders/<id>.")
    print(f"Fulfillment/idempotency state lives in fulfillment-service's own database (fulfillmentdb).")


if __name__ == "__main__":
    main()
