from flask import Flask, request, jsonify
from model import forecast_demand, detect_anomalies, cluster_products

app = Flask(__name__)

# Health Check 
@app.route('/', methods=['GET'])
def health():
    return jsonify({
        "status":    "running",
        "service":   "Inventory ML API",
        "endpoints": ["/predict", "/anomaly", "/cluster"]
    })

# Demand Forecasting 
@app.route('/predict', methods=['POST'])
def predict():
    data = request.json

    sales   = data.get('sales', [])
    stock   = data.get('current_stock', 0)
    name    = data.get('product_name', 'Product')

    if len(sales) < 4:
        return jsonify({"error": "Need at least 4 weeks of sales history"}), 400

    result = forecast_demand(sales, stock, name)
    return jsonify(result)

#  Anomaly Detection 
@app.route('/anomaly', methods=['POST'])
def anomaly():
    data       = request.json
    quantities = data.get('quantities', [])
    name       = data.get('product_name', 'Product')

    result = detect_anomalies(quantities, name)
    return jsonify(result)

#  Product Clustering 
@app.route('/cluster', methods=['POST'])
def cluster():
    data     = request.json
    products = data.get('products', [])

    if not products:
        return jsonify({"error": "No products provided"}), 400

    result = cluster_products(products)
    return jsonify(result)

# Run 
if __name__ == '__main__':
    print("Starting Inventory ML API on port 5000...")
    app.run(host='0.0.0.0', port=5000, debug=False)