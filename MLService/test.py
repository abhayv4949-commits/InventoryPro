import requests
import json

BASE = "http://localhost:5000"

print("=" * 50)
print("Testing Inventory ML API")
print("=" * 50)

# Test 1 - Forecasting
print("\n1. Testing /predict (Demand Forecasting)")
r = requests.post(f"{BASE}/predict", json={
    "product_name":   "Laptop",
    "sales":          [45, 52, 48, 61, 55, 70, 65, 80],
    "current_stock":  30
})
print(json.dumps(r.json(), indent=2))

# Test 2 - Anomaly Detection
print("\n2. Testing /anomaly (Anomaly Detection)")
r = requests.post(f"{BASE}/anomaly", json={
    "product_name": "Mouse",
    "quantities":   [20, 22, 18, 21, 500, 19, 23, 20, 18, 25]
})
print(json.dumps(r.json(), indent=2))

# Test 3 - Clustering
print("\n3. Testing /cluster (Product Clustering)")
r = requests.post(f"{BASE}/cluster", json={
    "products": [
        {"id": 1, "name": "Laptop",     "quantity": 45, "reorder_level": 10, "price": 55000, "avg_weekly_sales": 5},
        {"id": 2, "name": "Mouse",      "quantity": 8,  "reorder_level": 15, "price": 599,   "avg_weekly_sales": 20},
        {"id": 3, "name": "Desk Chair", "quantity": 3,  "reorder_level": 5,  "price": 8500,  "avg_weekly_sales": 2},
        {"id": 4, "name": "Notebook",   "quantity": 200,"reorder_level": 50, "price": 40,    "avg_weekly_sales": 30},
        {"id": 5, "name": "Monitor",    "quantity": 12, "reorder_level": 8,  "price": 15000, "avg_weekly_sales": 4},
    ]
})
print(json.dumps(r.json(), indent=2))

print("\n✅ All tests complete!")