package com.example.weatherapp;

import android.annotation.SuppressLint;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.weatherapp.adapters.HourlyAdapter;
import com.example.weatherapp.models.HourlyWeather;

import org.json.JSONArray;
import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import android.os.Handler;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private RecyclerView recyclerHourly;
    private TextView tvCurrentTemp, tvCurrentTime, tvCurrentDetails, tvWeatherDesc;
    private Button btnWeek;
    private ImageView imgWeatherIcon;
    private Interpreter tfliteInterpreter;

    private static final double FIXED_LAT = 6.9271;
    private static final double FIXED_LON = 79.8612;

    @SuppressLint({"NewApi", "MissingInflatedId"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerHourly = findViewById(R.id.recyclerHourly);
        tvCurrentTemp = findViewById(R.id.tvCurrentTemp);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvCurrentDetails = findViewById(R.id.tvCurrentDetails);
        tvWeatherDesc = findViewById(R.id.tvWeatherDesc); // New TextView for weather description
        btnWeek = findViewById(R.id.btnWeek);
        imgWeatherIcon = findViewById(R.id.imgWeatherIcon);

        timeHandler.post(timeRunnable);

        try {
            Interpreter.Options options = new Interpreter.Options();
            tfliteInterpreter = new Interpreter(loadModelFile("best_weather_model.tflite"), options);
            Log.d(TAG, "✅ TFLite model loaded successfully.");
        } catch (Exception e) {
            Log.e(TAG, "❌ Failed to load TFLite model: " + e.getMessage());
            Toast.makeText(this, "Model load failed", Toast.LENGTH_LONG).show();
        }

        new Thread(() -> fetchAndDisplayWeather(FIXED_LAT, FIXED_LON)).start();

        btnWeek.setOnClickListener(v ->
                startActivity(new android.content.Intent(MainActivity.this, WeekForecastActivity.class)));
    }

    @SuppressLint("DefaultLocale")
    @RequiresApi(api = Build.VERSION_CODES.O)
    private void fetchAndDisplayWeather(double lat, double lon) {
        try {
            String today = LocalDate.now().toString();
            String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat +
                    "&longitude=" + lon +
                    "&hourly=temperature_2m,dewpoint_2m,relativehumidity_2m,cloudcover" +
                    "&current_weather=true" +
                    "&start_date=" + today +
                    "&end_date=" + today +
                    "&timezone=Asia/Colombo";

            OkHttpClient client = new OkHttpClient();
            Request request = new Request.Builder().url(url).build();
            Response response = client.newCall(request).execute();
            if (!response.isSuccessful()) throw new IOException("HTTP error: " + response);

            JSONObject json = new JSONObject(response.body().string());

            // --- CURRENT WEATHER ---
            JSONObject current = json.getJSONObject("current_weather");
            final float currentTemp = (float) current.getDouble("temperature");
            String currentTimeStr = current.getString("time");
            int currentHour = LocalDateTime.parse(currentTimeStr).getHour();

            JSONObject hourly = json.getJSONObject("hourly");
            JSONArray tempArray = hourly.getJSONArray("temperature_2m");
            JSONArray dewArray = hourly.getJSONArray("dewpoint_2m");
            JSONArray humArray = hourly.getJSONArray("relativehumidity_2m");
            JSONArray cloudArray = hourly.getJSONArray("cloudcover");

            final float currentDew = (float) dewArray.getDouble(currentHour);
            final float currentHum = (float) humArray.getDouble(currentHour);
            final float currentCloud = (float) cloudArray.getDouble(currentHour);

            // --- PREPARE MODEL INPUT ---
            float[][][] input = new float[1][24][4];
            for (int i = 0; i < 24; i++) {
                input[0][i][0] = (float) tempArray.getDouble(i);
                input[0][i][1] = (float) dewArray.getDouble(i);
                input[0][i][2] = (float) humArray.getDouble(i);
                input[0][i][3] = (float) cloudArray.getDouble(i);
            }

            float[] minVals = {4f, -4.5f, 27.66f, 0f};
            float[] maxVals = {90.5f, 82.5f, 100f, 100f};

            for (int t = 0; t < 24; t++)
                for (int f = 0; f < 4; f++)
                    input[0][t][f] = (input[0][t][f] - minVals[f]) / (maxVals[f] - minVals[f]);

            // --- RUN MODEL PREDICTIONS ---
            List<HourlyWeather> hourlyList = new ArrayList<>();
            for (int i = currentHour; i < 24; i++) {
                ByteBuffer buffer = ByteBuffer.allocateDirect(1 * 24 * 4 * 4);
                buffer.order(ByteOrder.nativeOrder());
                for (int t = 0; t < 24; t++)
                    for (int f = 0; f < 4; f++)
                        buffer.putFloat(input[0][t][f]);

                float[][] output = new float[1][4];
                tfliteInterpreter.run(buffer, output);

                float tempPred = output[0][0] * (maxVals[0] - minVals[0]) + minVals[0];
                float dewPred = output[0][1] * (maxVals[1] - minVals[1]) + minVals[1];
                float humPred = output[0][2] * (maxVals[2] - minVals[2]) + minVals[2];
                float cloudPred = output[0][3] * (maxVals[3] - minVals[3]) + minVals[3];

                hourlyList.add(new HourlyWeather(
                        i + ":00",
                        String.format("%.1f°C", tempPred),
                        String.format("%.0f%%", humPred),
                        String.format("%.1f°C", dewPred),
                        String.format("%.0f%%", cloudPred),
                        cloudPred,
                        humPred,
                        getWeatherIcon(cloudPred, humPred, i)
                ));

                input[0][i][0] = (tempPred - minVals[0]) / (maxVals[0] - minVals[0]);
                input[0][i][1] = (dewPred - minVals[1]) / (maxVals[1] - minVals[1]);
                input[0][i][2] = (humPred - minVals[2]) / (maxVals[2] - minVals[2]);
                input[0][i][3] = (cloudPred - minVals[3]) / (maxVals[3] - minVals[3]);
            }

            runOnUiThread(() -> {
                tvCurrentTime.setText("Now");
                tvCurrentTemp.setText(String.format("%.1f°C", currentTemp));
                tvCurrentDetails.setText(String.format("%.0f%% | %.1f°C | %.0f%%", currentHum, currentDew, currentCloud));

                int iconRes = getWeatherIcon(currentCloud, currentHum, currentHour);
                imgWeatherIcon.setImageResource(iconRes);

                // Set description according to icon logic
                tvWeatherDesc.setText(getWeatherDescription(currentCloud, currentHum, currentHour));

                recyclerHourly.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
                recyclerHourly.setAdapter(new HourlyAdapter(hourlyList, false));
            });

        } catch (Exception e) {
            Log.e(TAG, "❌ Error fetching or predicting weather: " + e.getMessage(), e);
            runOnUiThread(() ->
                    Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    // --- WEATHER ICON LOGIC ---
    private int getWeatherIcon(float cloud, float humidity, int hour) {
        boolean isNight = (hour >= 18 || hour < 5);

        if (cloud < 20 && humidity < 50) {
            return isNight ? R.drawable.night : R.drawable.sunny;
        } else if (cloud >= 20 && cloud < 60) {
            return isNight ? R.drawable.night : R.drawable.partlycloudy;
        } else if (cloud >= 60 && cloud < 85) {
            return R.drawable.cloudy;
        } else if (cloud >= 85 && humidity > 70) {
            return R.drawable.rainy;
        } else if (cloud >= 90 && humidity > 80) {
            return R.drawable.thunderstorm;
        } else {
            return R.drawable.partlycloudy;
        }
    }

    // --- WEATHER DESCRIPTION LOGIC ---
    private String getWeatherDescription(float cloud, float humidity, int hour) {
        boolean isNight = (hour >= 18 || hour < 5);

        if (cloud < 20 && humidity < 50) {
            return isNight ? "Clear Night" : "Sunny";
        } else if (cloud >= 20 && cloud < 60) {
            return isNight ? "Partly Cloudy Night" : "Partly Cloudy";
        } else if (cloud >= 60 && cloud < 85) {
            return "Cloudy";
        } else if (cloud >= 85 && humidity > 70) {
            return "Rainy";
        } else if (cloud >= 90 && humidity > 80) {
            return "Thunderstorm";
        } else {
            return "Partly Cloudy";
        }
    }

    private Handler timeHandler = new Handler();
    private Runnable timeRunnable = new Runnable() {
        @Override
        public void run() {
            String currentDateTime = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss", Locale.getDefault())
                    .format(new Date());
            tvCurrentTime.setText(currentDateTime);
            timeHandler.postDelayed(this, 1000);
        }
    };

    private MappedByteBuffer loadModelFile(String modelPath) throws IOException {
        FileInputStream fis = new FileInputStream(getAssets().openFd(modelPath).getFileDescriptor());
        FileChannel fileChannel = fis.getChannel();
        long startOffset = getAssets().openFd(modelPath).getStartOffset();
        long declaredLength = getAssets().openFd(modelPath).getLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }
}
