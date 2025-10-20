package com.example.weatherapp;

import android.annotation.SuppressLint;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.weatherapp.adapters.DayAdapter;
import com.example.weatherapp.models.DailyWeather;
import com.example.weatherapp.models.HourlyWeather;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WeekForecastActivity extends AppCompatActivity {

    private static final String TAG = "WeekForecastActivity";
    private RecyclerView recyclerDays, recyclerHourly;
    private Interpreter tfliteInterpreter;
    private TextView tvSelectedDay; // Bottom TextView to display selected day

    private final float[] minVals = {4.0f, -4.5f, 27.66f, 0.0f};
    private final float[] maxVals = {90.5f, 82.5f, 100.0f, 100.0f};

    @RequiresApi(api = Build.VERSION_CODES.O)
    @SuppressLint({"WrongViewCast", "MissingInflatedId"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_7forecast);

        recyclerDays = findViewById(R.id.recyclerDays);
        recyclerHourly = findViewById(R.id.recyclerHourly);
        tvSelectedDay = findViewById(R.id.tvSelectedDay); // initialize bottom TextView

        try {
            Interpreter.Options options = new Interpreter.Options();
            tfliteInterpreter = new Interpreter(loadModelFile("best_weather_model.tflite"), options);
            Log.d(TAG, "✅ TFLite model loaded successfully");
        } catch (Exception e) {
            Log.e(TAG, "❌ Failed to load TFLite model: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to load model", Toast.LENGTH_LONG).show();
            return;
        }

        new Thread(this::run7DayCascade).start();
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void run7DayCascade() {
        try {
            float[][][] input = new float[1][24][4];
            for (int i = 0; i < 24; i++) {
                input[0][i][0] = (30 - minVals[0]) / (maxVals[0] - minVals[0]);
                input[0][i][1] = (25 - minVals[1]) / (maxVals[1] - minVals[1]);
                input[0][i][2] = (80 - minVals[2]) / (maxVals[2] - minVals[2]);
                input[0][i][3] = (60 - minVals[3]) / (maxVals[3] - minVals[3]);
            }

            List<DailyWeather> dailyList = new ArrayList<>();

            for (int d = 0; d < 7; d++) {
                List<HourlyWeather> hourlyList = new ArrayList<>();
                float avgT = 0, avgH = 0, avgC = 0, avgD = 0;

                for (int h = 0; h < 24; h++) {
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

                    avgT += tempPred;
                    avgH += humPred;
                    avgC += cloudPred;
                    avgD += dewPred;

                    int iconRes = getWeatherIcon(cloudPred, humPred, h);

                    hourlyList.add(new HourlyWeather(
                            h + ":00",
                            String.format("%.1f°C", tempPred),
                            String.format("%.0f%%", humPred),
                            String.format("%.1f°C", dewPred),
                            String.format("%.0f%%", cloudPred),
                            cloudPred,
                            humPred,
                            iconRes
                    ));

                    // Shift input window
                    for (int i = 0; i < 23; i++)
                        System.arraycopy(input[0][i + 1], 0, input[0][i], 0, 4);

                    input[0][23][0] = (tempPred - minVals[0]) / (maxVals[0] - minVals[0]);
                    input[0][23][1] = (dewPred - minVals[1]) / (maxVals[1] - minVals[1]);
                    input[0][23][2] = (humPred - minVals[2]) / (maxVals[2] - minVals[2]);
                    input[0][23][3] = (cloudPred - minVals[3]) / (maxVals[3] - minVals[3]);
                }

                avgT /= 24;
                avgH /= 24;
                avgC /= 24;
                avgD /= 24;

                LocalDate date = LocalDate.now().plusDays(d);
                String dayAbbr = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toUpperCase();
                int iconRes = getWeatherIcon(avgC, avgH, 12);

                dailyList.add(new DailyWeather(
                        dayAbbr,
                        String.format("%.1f°C", avgT),
                        String.format("%.1f°C", avgD),
                        String.format("%.0f%%", avgH),
                        String.format("%.0f%%", avgC),
                        iconRes,
                        new ArrayList<>(hourlyList)
                ));
            }

            runOnUiThread(() -> {
                // Days RecyclerView - horizontal
                recyclerDays.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
                recyclerDays.setAdapter(new DayAdapter(dailyList,
                        dayData -> {
                            Toast.makeText(this, dayData.getDayName() + " selected", Toast.LENGTH_SHORT).show();

                            recyclerHourly.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
                            recyclerHourly.setAdapter(new com.example.weatherapp.adapters.HourlyAdapter(dayData.getHourlyList(), false));
                        },
                        tvSelectedDay // pass bottom TextView
                ));

                // Set default selected day
                if (!dailyList.isEmpty()) {
                    tvSelectedDay.setText(dailyList.get(0).getDayName());

                    recyclerHourly.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
                    recyclerHourly.setAdapter(new com.example.weatherapp.adapters.HourlyAdapter(dailyList.get(0).getHourlyList(), false));
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "❌ Error in 7-day forecast: " + e.getMessage(), e);
            runOnUiThread(() -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    private int getWeatherIcon(float cloud, float humidity, int hour) {
        boolean isNight = (hour >= 18 || hour < 5);
        if (cloud < 20 && humidity < 50) return isNight ? R.drawable.night : R.drawable.sunny;
        else if (cloud >= 20 && cloud < 60) return isNight ? R.drawable.night : R.drawable.partlycloudy;
        else if (cloud >= 60 && cloud < 85) return R.drawable.cloudy;
        else if (cloud >= 85 && humidity > 70) return R.drawable.rainy;
        else if (cloud >= 90 && humidity > 80) return R.drawable.thunderstorm;
        else return R.drawable.partlycloudy;
    }

    private MappedByteBuffer loadModelFile(String modelPath) throws IOException {
        FileInputStream fis = new FileInputStream(getAssets().openFd(modelPath).getFileDescriptor());
        FileChannel fileChannel = fis.getChannel();
        long startOffset = getAssets().openFd(modelPath).getStartOffset();
        long declaredLength = getAssets().openFd(modelPath).getLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }
}
