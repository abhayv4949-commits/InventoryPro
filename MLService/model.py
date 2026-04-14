import pandas as pd
import numpy as np
from sklearn.ensemble import IsolationForest
from sklearn.cluster import KMeans
from sklearn.preprocessing import StandardScaler
import warnings
warnings.filterwarnings('ignore')

# Model 1 Prophet + XGBoost Hybrid Forecasting 
def forecast_demand(sales_history, current_stock, product_name="Product"):
    try:
        from prophet import Prophet
        from xgboost import XGBRegressor

        # Prepare data for Prophet
        dates = pd.date_range(end=pd.Timestamp.today(), 
                              periods=len(sales_history), freq='W')
        df = pd.DataFrame({'ds': dates, 'y': sales_history})

        # Prophet model
        prophet_model = Prophet(
            yearly_seasonality=True,
            weekly_seasonality=True,
            daily_seasonality=False,
            changepoint_prior_scale=0.05
        )
        prophet_model.fit(df)

        # Predict next 4 weeks
        future = prophet_model.make_future_dataframe(periods=4, freq='W')
        prophet_forecast = prophet_model.predict(future)
        prophet_predictions = prophet_forecast['yhat'].tail(4).values

        # XGBoost residual correction
        prophet_train = prophet_forecast['yhat'].head(len(sales_history)).values
        residuals = np.array(sales_history) - prophet_train

        X_train = np.arange(len(residuals)).reshape(-1, 1)
        xgb_model = XGBRegressor(n_estimators=100, random_state=42)
        xgb_model.fit(X_train, residuals)

        # Predict residuals for next 4 weeks
        X_future = np.arange(len(residuals), 
                             len(residuals) + 4).reshape(-1, 1)
        xgb_corrections = xgb_model.predict(X_future)

        # Final ensemble forecast
        final_forecast = prophet_predictions + xgb_corrections
        final_forecast = [max(0, round(float(f))) for f in final_forecast]

        max_demand   = max(final_forecast)
        reorder_qty  = max(0, int(max_demand * 1.3 - current_stock))

        return {
            "product":            product_name,
            "forecast_4_weeks":   final_forecast,
            "reorder_suggestion": reorder_qty,
            "alert":              reorder_qty > 0,
            "model_used":         "Prophet + XGBoost Ensemble"
        }

    except Exception as e:
        # Fallback to simple linear if Prophet fails
        x = np.arange(len(sales_history))
        coeffs = np.polyfit(x, sales_history, 1)
        future_x = np.arange(len(sales_history), len(sales_history) + 4)
        forecast = [max(0, round(float(np.polyval(coeffs, xi)))) 
                    for xi in future_x]
        reorder_qty = max(0, int(max(forecast) * 1.3 - current_stock))
        return {
            "product":            product_name,
            "forecast_4_weeks":   forecast,
            "reorder_suggestion": reorder_qty,
            "alert":              reorder_qty > 0,
            "model_used":         "Linear Regression (fallback)"
        }


# Model 2: Isolation Forest Anomaly Detection 
def detect_anomalies(quantities, product_name="Product"):
    try:
        if len(quantities) < 5:
            return {
                "product":         product_name,
                "anomalies_found": False,
                "anomalies":       [],
                "message":         "Not enough data (need at least 5 transactions)"
            }

        data = np.array(quantities).reshape(-1, 1)
        model = IsolationForest(
            contamination=0.15,
            random_state=42,
            n_estimators=100
        )
        predictions = model.fit_predict(data)

        anomalies = [
            {
                "index":    int(i),
                "quantity": int(quantities[i]),
                "severity": "HIGH" if abs(quantities[i] - np.mean(quantities)) 
                            > 2 * np.std(quantities) else "MEDIUM"
            }
            for i, p in enumerate(predictions) if p == -1
        ]

        return {
            "product":         product_name,
            "anomalies_found": len(anomalies) > 0,
            "anomalies":       anomalies,
            "total_checked":   len(quantities),
            "anomaly_count":   len(anomalies)
        }

    except Exception as e:
        return {"error": str(e)}


# Model 3: K-Means Product Clustering 
def cluster_products(products_data):
    try:
        if len(products_data) < 2:
            return {"error": "Need at least 2 products to cluster"}

        # Extract features
        features = []
        for p in products_data:
            demand_velocity = p.get('avg_weekly_sales', 0)
            stock_ratio     = p.get('quantity', 0) / max(p.get('reorder_level', 1), 1)
            price           = p.get('price', 0)
            features.append([demand_velocity, stock_ratio, price])

        X = StandardScaler().fit_transform(features)

        # 4 clusters: Critical, Watch, Stable, Dead
        n_clusters = min(4, len(products_data))
        kmeans = KMeans(n_clusters=n_clusters, random_state=42, n_init=10)
        labels = kmeans.fit_predict(X)

        # Assign meaningful names to clusters
        cluster_names = {0: "Critical", 1: "Watch", 2: "Stable", 3: "Dead Stock"}
        cluster_colors = {
            "Critical":   "RED",
            "Watch":      "YELLOW",
            "Stable":     "GREEN",
            "Dead Stock": "GREY"
        }

        results = []
        for i, p in enumerate(products_data):
            cluster_id   = int(labels[i])
            cluster_name = cluster_names.get(cluster_id % 4, "Stable")
            results.append({
                "product_id":    p.get('id'),
                "product_name":  p.get('name'),
                "cluster":       cluster_name,
                "color":         cluster_colors[cluster_name],
                "action":        {
                    "Critical":   "Reorder immediately",
                    "Watch":      "Monitor stock closely",
                    "Stable":     "No action needed",
                    "Dead Stock": "Consider discount or removal"
                }[cluster_name]
            })

        return {
            "total_products": len(products_data),
            "clusters":       results
        }

    except Exception as e:
        return {"error": str(e)}