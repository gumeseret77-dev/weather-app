package com.example.hossanaweather;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;
import org.json.JSONArray;

import java.net.URL;
import java.net.HttpURLConnection;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    TextView tempText, conditionText;
    TextView humidityText, windText, dateText;
    LinearLayout forecastContainer;
    Button refreshButton;

    ExecutorService executor = Executors.newSingleThreadExecutor();
    Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tempText = findViewById(R.id.tempText);
        conditionText = findViewById(R.id.conditionText);
        humidityText = findViewById(R.id.humidityText);
        windText = findViewById(R.id.windText);
        dateText = findViewById(R.id.dateText);

        forecastContainer = findViewById(R.id.forecastContainer);
        refreshButton = findViewById(R.id.refreshButton);

        getWeather();

        refreshButton.setOnClickListener(v -> getWeather());
    }

    private void getWeather() {

        conditionText.setText("Loading weather...");

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        "https://api.open-meteo.com/v1/forecast"
                                + "?latitude=7.55"
                                + "&longitude=37.85"
                                + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
                                + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                                + "&forecast_days=7"
                                + "&timezone=Africa%2FAddis_Ababa"
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }

                reader.close();

                JSONObject json = new JSONObject(result.toString());

                JSONObject current = json.getJSONObject("current");
                JSONObject daily = json.getJSONObject("daily");

                double temperature =
                        current.getDouble("temperature_2m");

                int humidity =
                        current.getInt("relative_humidity_2m");

                double wind =
                        current.getDouble("wind_speed_10m");

                int code =
                        current.getInt("weather_code");

                JSONArray dates = daily.getJSONArray("time");
                JSONArray maxTemps =
                        daily.getJSONArray("temperature_2m_max");
                JSONArray minTemps =
                        daily.getJSONArray("temperature_2m_min");
                JSONArray codes =
                        daily.getJSONArray("weather_code");

                String updatedTime = current.optString("time", "");

                handler.post(() -> {

                    tempText.setText(
                            String.format("%.1f°C", temperature)
                    );

                    conditionText.setText(getCondition(code));

                    humidityText.setText(
                            "💧 Humidity\n" + humidity + "%"
                    );

                    windText.setText(
                            String.format("💨 Wind\n%.1f km/h", wind)
                    );

                    dateText.setText("Updated: " + updatedTime);

                    forecastContainer.removeAllViews();

                    for (int i = 0; i < dates.length(); i++) {

                        String day = dates.optString(i);
                        double maximum = maxTemps.optDouble(i);
                        double minimum = minTemps.optDouble(i);
                        int weatherCode = codes.optInt(i);

                        addForecast(
                                day,
                                maximum,
                                minimum,
                                weatherCode
                        );
                    }
                });

            } catch (Exception e) {

                handler.post(() ->
                        conditionText.setText(
                                "Weather loading failed. Check internet."
                        )
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void addForecast(
            String day,
            double maximum,
            double minimum,
            int code
    ) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(14, 18, 14, 18);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(20);

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 12);

        card.setLayoutParams(cardParams);

        TextView dateView = new TextView(this);
        dateView.setText(day);
        dateView.setTextColor(Color.rgb(20, 40, 63));
        dateView.setTextSize(14);
        dateView.setTypeface(null, Typeface.BOLD);

        TextView weatherView = new TextView(this);
        weatherView.setText(getCondition(code));
        weatherView.setTextColor(Color.rgb(82, 101, 121));
        weatherView.setTextSize(14);

        TextView temperatureView = new TextView(this);
        temperatureView.setText(
                String.format("%.0f° / %.0f°", maximum, minimum)
        );
        temperatureView.setTextColor(Color.rgb(20, 40, 63));
        temperatureView.setTextSize(15);
        temperatureView.setTypeface(null, Typeface.BOLD);

        card.addView(dateView,
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        card.addView(weatherView,
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 2));

        card.addView(temperatureView);

        forecastContainer.addView(card);
    }

    private String getCondition(int code) {

        if (code == 0) return "Clear Sky ☀️";
        if (code <= 3) return "Partly Cloudy 🌤️";
        if (code <= 48) return "Foggy 🌫️";
        if (code <= 57) return "Drizzle 🌦️";
        if (code <= 67) return "Rainy 🌧️";
        if (code <= 77) return "Snowy ❄️";
        if (code <= 82) return "Rain Showers 🌧️";
        if (code <= 86) return "Snow Showers ❄️";
        if (code <= 99) return "Thunderstorm ⛈️";

        return "Unknown";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}