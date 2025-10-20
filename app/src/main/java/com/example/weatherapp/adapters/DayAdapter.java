package com.example.weatherapp.adapters;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.weatherapp.R;
import com.example.weatherapp.models.DailyWeather;

import java.util.List;

public class DayAdapter extends RecyclerView.Adapter<DayAdapter.ViewHolder> {

    public interface OnDayClickListener {
        void onDaySelected(DailyWeather dayData);
    }

    private final List<DailyWeather> dayList;
    private final OnDayClickListener listener;
    private final TextView tvSelectedDay; // NEW: bottom TextView reference
    private int selectedPos = RecyclerView.NO_POSITION;

    public DayAdapter(List<DailyWeather> dayList, OnDayClickListener listener, TextView tvSelectedDay) {
        this.dayList = dayList;
        this.listener = listener;
        this.tvSelectedDay = tvSelectedDay;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_daily, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, @SuppressLint("RecyclerView") int position) {
        DailyWeather day = dayList.get(position);

        // 📅 Date
        holder.tvDayName.setText(day.getDayName());

        // 🌤️ Averages
        holder.tvAvgTemp.setText(day.getAvgTemp());
        holder.tvAvgDew.setText(day.getAvgDew());
        holder.tvAvgHumidity.setText(day.getAvgHumidity());
        holder.tvAvgCloud.setText(day.getAvgCloud());

        // --- Parse percentages safely ---
        float avgCloud = parsePercentage(day.getAvgCloud());
        float avgHumidity = parsePercentage(day.getAvgHumidity());
        int hour = 12;
        boolean isNight = (hour >= 18 || hour < 5);

        // --- Set icon for Temp based on logic ---
        int tempIconRes;
        if (avgCloud < 20 && avgHumidity < 50) tempIconRes = isNight ? R.drawable.night : R.drawable.sunny;
        else if (avgCloud >= 20 && avgCloud < 60) tempIconRes = isNight ? R.drawable.night : R.drawable.partlycloudy;
        else if (avgCloud >= 60 && avgCloud < 85) tempIconRes = R.drawable.cloudy;
        else if (avgCloud >= 85 && avgHumidity > 70) tempIconRes = R.drawable.rainy;
        else if (avgCloud >= 90 && avgHumidity > 80) tempIconRes = R.drawable.thunderstorm;
        else tempIconRes = R.drawable.partlycloudy;

        holder.iconTemp.setImageResource(tempIconRes);

        // --- Use selector for background and set selected state ---
        holder.card.setSelected(position == selectedPos);
        holder.card.setCardElevation(position == selectedPos ? 10f : 4f);
        holder.card.setAlpha(position == selectedPos ? 1.0f : 0.8f);

        holder.itemView.setOnClickListener(v -> {
            int prevPos = selectedPos;
            selectedPos = position;
            notifyItemChanged(prevPos);
            notifyItemChanged(selectedPos);

            // Update bottom TextView
            if (tvSelectedDay != null) {
                tvSelectedDay.setText(day.getDayName());
            }

            if (listener != null) listener.onDaySelected(day);
        });
    }

    @Override
    public int getItemCount() {
        return dayList.size();
    }

    private float parsePercentage(String value) {
        if (value == null) return 0f;
        value = value.replace("%", "").trim();
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return 0f;
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDayName, tvAvgTemp, tvAvgDew, tvAvgHumidity, tvAvgCloud;
        ImageView iconTemp, iconDew, iconHumidity, iconCloud;
        CardView card;

        public ViewHolder(View view) {
            super(view);
            card = view.findViewById(R.id.cardAverages);
            tvDayName = view.findViewById(R.id.cardDay);
            tvAvgTemp = view.findViewById(R.id.tvAvgTemp);
            tvAvgDew = view.findViewById(R.id.tvAvgDew);
            tvAvgHumidity = view.findViewById(R.id.tvAvgHumidity);
            tvAvgCloud = view.findViewById(R.id.tvAvgCloud);

            iconTemp = view.findViewById(R.id.iconTemp);
            iconDew = view.findViewById(R.id.iconDew);
            iconHumidity = view.findViewById(R.id.iconHumidity);
            iconCloud = view.findViewById(R.id.iconCloud);
        }
    }
}
