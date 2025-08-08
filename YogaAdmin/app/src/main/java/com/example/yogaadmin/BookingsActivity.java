package com.example.yogaadmin;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class BookingsActivity extends AppCompatActivity {
    private static final String TAG = "BookingsActivity";
    
    private RecyclerView recyclerViewBookings;
    private ProgressBar progressBar;
    private TextView tvEmptyState;
    private TextView tvErrorState;
    private ImageView btnBack;
    
    private BookingsManager bookingsManager;
    private BookingsManager.BookingAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bookings);

        initViews();
        setupRecyclerView();
        loadBookings();
    }

    private void initViews() {
        recyclerViewBookings = findViewById(R.id.recyclerViewBookings);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        tvErrorState = findViewById(R.id.tvErrorState);
        btnBack = findViewById(R.id.btnBack);
        
        btnBack.setOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        recyclerViewBookings.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookingsManager.BookingAdapter(null);
        recyclerViewBookings.setAdapter(adapter);
    }

    private void loadBookings() {
        showLoading();
        
        bookingsManager = new BookingsManager();
        bookingsManager.getAllBookings(new BookingsManager.OnBookingsLoadedListener() {
            @Override
            public void onBookingsLoaded(List<BookingsManager.Booking> bookings) {
                hideLoading();
                
                if (bookings != null && !bookings.isEmpty()) {
                    adapter.updateBookings(bookings);
                    showBookings();
                    Log.d(TAG, "Loaded " + bookings.size() + " bookings");
                } else {
                    showEmptyState();
                    Log.d(TAG, "No bookings found");
                }
            }

            @Override
            public void onError(String error) {
                hideLoading();
                showErrorState();
                Log.e(TAG, "Error loading bookings: " + error);
            }
        });
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        recyclerViewBookings.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.GONE);
        tvErrorState.setVisibility(View.GONE);
    }

    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
    }

    private void showBookings() {
        recyclerViewBookings.setVisibility(View.VISIBLE);
        tvEmptyState.setVisibility(View.GONE);
        tvErrorState.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        recyclerViewBookings.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.VISIBLE);
        tvErrorState.setVisibility(View.GONE);
    }

    private void showErrorState() {
        recyclerViewBookings.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.GONE);
        tvErrorState.setVisibility(View.VISIBLE);
    }
}
