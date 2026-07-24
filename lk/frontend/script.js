document.getElementById("predictForm").addEventListener("submit", async function (e) {
    e.preventDefault();

    const budget = document.getElementById("budget").value;
    const reach = document.getElementById("reach").value;
    const engagement = document.getElementById("engagement").value;
    const duration = document.getElementById("duration").value;

    const resultBox = document.getElementById("resultBox");
    const errorBox = document.getElementById("errorBox");
    resultBox.classList.add("hidden");
    errorBox.classList.add("hidden");

    try {
        const response = await fetch("http://localhost:8080/predict", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ budget, reach, engagement, duration })
        });

        const data = await response.json();

        if (data.error) {
            errorBox.textContent = "Error: " + data.error;
            errorBox.classList.remove("hidden");
            return;
        }

        document.getElementById("scoreOutput").textContent = data.prediction;
        document.getElementById("categoryOutput").textContent = data.category;
        resultBox.classList.remove("hidden");

    } catch (err) {
        errorBox.textContent = "Could not connect to backend. Is Main.java running?";
        errorBox.classList.remove("hidden");
    }
});