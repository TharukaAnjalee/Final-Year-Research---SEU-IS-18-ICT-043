package com.example.weatherapp.models;

public class HourlyWeather {
    private String time;
    private String temperature;
    private String humidity;
    private String dewPoint;
    private String cloud;
    private int iconRes;

    // Added float values for logic
    private float cloudValue;
    private float humidityValue;

    public HourlyWeather(String time, String temperature, String humidity,
                         String dewPoint, String cloud, float cloudValue, float humidityValue, int iconRes) {
        this.time = time;
        this.temperature = temperature;
        this.humidity = humidity;
        this.dewPoint = dewPoint;
        this.cloud = cloud;
        this.cloudValue = cloudValue;
        this.humidityValue = humidityValue;
        this.iconRes = iconRes;
    }

    // Getters for display
    public String getTime() { return time; }
    public String getTemperature() { return temperature; }
    public String getHumidity() { return humidity; }
    public String getDewPoint() { return dewPoint; }
    public String getCloud() { return cloud; }

    // Getters for logic
    public float getCloudValue() { return cloudValue; }
    public float getHumidityValue() { return humidityValue; }

    // Getter for icon
    public int getIconRes() { return iconRes; }

    // Setter for icon (optional if you want to set later)
    public void setIconRes(int iconRes) { this.iconRes = iconRes; }
}
