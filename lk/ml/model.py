import sys
import pandas as pd
from sklearn.linear_model import LinearRegression

def train_model():
    data = pd.read_csv("dataset.csv")
    X = data[["budget", "reach", "engagement_rate", "duration"]]
    y = data["impact_score"]

    model = LinearRegression()
    model.fit(X, y)
    return model

def get_category(score):
    if score < 35:
        return "Low"
    elif score < 60:
        return "Medium"
    else:
        return "High"

def main():
    if len(sys.argv) != 5:
        print("ERROR:Expected 4 arguments: budget reach engagement_rate duration")
        sys.exit(1)

    try:
        budget = float(sys.argv[1])
        reach = float(sys.argv[2])
        engagement_rate = float(sys.argv[3])
        duration = float(sys.argv[4])
    except ValueError:
        print("ERROR:Invalid number format in inputs")
        sys.exit(1)

    model = train_model()
    input_data = pd.DataFrame(
        [[budget, reach, engagement_rate, duration]],
        columns=["budget", "reach", "engagement_rate", "duration"]
    )
    prediction = model.predict(input_data)[0]
    prediction = round(float(prediction), 2)
    category = get_category(prediction)

    # Simple parseable output line for Java to read
    print(f"PREDICTION:{prediction}|CATEGORY:{category}")

if __name__ == "__main__":
    main()