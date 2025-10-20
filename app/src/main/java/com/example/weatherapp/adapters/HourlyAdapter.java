package com.example.weatherapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.weatherapp.R;
import com.example.weatherapp.models.HourlyWeather;

import java.util.List;

public class HourlyAdapter extends RecyclerView.Adapter<HourlyAdapter.ViewHolder> {

    private List<HourlyWeather> hourlyList;
    private boolean isHorizontal; // true -> horizontal layout, false -> vertical layout

    public HourlyAdapter(List<HourlyWeather> hourlyList, boolean isHorizontal) {
        this.hourlyList = hourlyList;
        this.isHorizontal = isHorizontal;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        int layoutId = isHorizontal ? R.layout.item_hourly_card : R.layout.item_hourly;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        HourlyWeather data = hourlyList.get(position);

        holder.tvHour.setText(data.getTime());
        holder.tvTemp.setText(data.getTemperature());
        holder.tvHumidity.setText(data.getHumidity());
        holder.tvDew.setText(data.getDewPoint());
        holder.tvCloud.setText(data.getCloud());

        int hour = getHourFromTime(data.getTime()); // extract hour from "HH:mm"
        holder.imgIcon.setImageResource(getWeatherIcon(data.getCloudValue(), data.getHumidityValue(), hour));
    }

    @Override
    public int getItemCount() {
        return hourlyList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvHour, tvTemp, tvHumidity, tvDew, tvCloud;
        ImageView imgIcon;
        CardView card;

        public ViewHolder(View view) {
            super(view);
            tvHour = view.findViewById(R.id.tvHour);
            tvTemp = view.findViewById(R.id.tvTemp);
            tvHumidity = view.findViewById(R.id.tvHumidity);
            tvDew = view.findViewById(R.id.tvDew);
            tvCloud = view.findViewById(R.id.tvCloud);
            imgIcon = view.findViewById(R.id.imgHourIcon);
            card = (CardView) view;
        }
    }

    // Weather icon logic
    public static int getWeatherIcon(float cloud, float humidity, int hour) {
        boolean isNight = (hour >= 18 || hour < 5);
        if (cloud < 20 && humidity < 50) return isNight ? R.drawable.night : R.drawable.sunny;
        else if (cloud >= 20 && cloud < 60) return isNight ? R.drawable.night : R.drawable.partlycloudy;
        else if (cloud >= 60 && cloud < 85) return R.drawable.cloudy;
        else if (cloud >= 85 && humidity > 70) return R.drawable.rainy;
        else if (cloud >= 90 && humidity > 80) return R.drawable.thunderstorm;
        else return R.drawable.partlycloudy;
    }

    public static int getHourFromTime(String timeStr) {
        try {
            String[] parts = timeStr.split(":");
            return Integer.parseInt(parts[0]);
        } catch (Exception e) {
            return 12;
        }
    }
}
