package com.example.weatherapp.models;

import java.util.List;

public class DailyWeather {
    private String dayName;
    private String avgTemp;
    private String avgDew;
    private String avgHumidity;
    private String avgCloud;
    private int iconRes;
    private List<HourlyWeather> hourlyList;

    public DailyWeather(String dayName, String avgTemp, String avgDew,
                        String avgHumidity, String avgCloud,
                        int iconRes, List<HourlyWeather> hourlyList) {
        this.dayName = dayName;
        this.avgTemp = avgTemp;
        this.avgDew = avgDew;
        this.avgHumidity = avgHumidity;
        this.avgCloud = avgCloud;
        this.iconRes = iconRes;
        this.hourlyList = hourlyList;
    }

    public String getDayName() { return dayName; }
    public String getAvgTemp() { return avgTemp; }
    public String getAvgDew() { return avgDew; }
    public String getAvgHumidity() { return avgHumidity; }
    public String getAvgCloud() { return avgCloud; }
    public int getIconRes() { return iconRes; }
    public List<HourlyWeather> getHourlyList() { return hourlyList; }

    public void setIconRes(int iconRes) { this.iconRes = iconRes; }
}
