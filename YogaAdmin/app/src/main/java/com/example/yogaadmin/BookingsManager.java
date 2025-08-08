package com.example.yogaadmin;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.Timestamp;
import java.util.List;
import java.util.ArrayList;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class BookingsManager {
    private static final String TAG = "BookingsManager";
    private FirebaseFirestore db;

    public BookingsManager() {
        this.db = FirebaseFirestore.getInstance();
    }

    // Interface for booking data retrieval
    public interface OnBookingsLoadedListener {
        void onBookingsLoaded(List<Booking> bookings);
        void onError(String error);
    }

    // Method to read all bookings from Firestore
    public void getAllBookings(OnBookingsLoadedListener listener) {
        db.collection("bookings")
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Booking> bookings = new ArrayList<>();
                    QuerySnapshot snapshot = task.getResult();
                    
                    for (QueryDocumentSnapshot document : snapshot) {
                        try {
                            Log.d(TAG, "Document data: " + document.getData());
                            Booking booking = document.toObject(Booking.class);
                            Log.d(TAG, "Parsed booking email: " + booking.getEmail());
                            Log.d(TAG, "Parsed booking items count: " + (booking.getItems() != null ? booking.getItems().size() : "null"));
                            bookings.add(booking);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing booking document: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                    
                    if (listener != null) {
                        listener.onBookingsLoaded(bookings);
                    }
                } else {
                    Log.e(TAG, "Error getting bookings: " + task.getException());
                    if (listener != null) {
                        listener.onError("Error loading bookings: " + task.getException().getMessage());
                    }
                }
            });
    }
    
    // Booking model class
    public static class Booking {
        private String email;
        private String status;
        private double total;
        private Object bookingDate;
        private Object createdAt;
        private List<BookingItem> items;

        public Booking() {
            // Required empty constructor for Firestore
        }

        public Booking(String email, String status, double total, 
                      Object bookingDate, Object createdAt, List<BookingItem> items) {
            this.email = email;
            this.status = status;
            this.total = total;
            this.bookingDate = bookingDate;
            this.createdAt = createdAt;
            this.items = items;
        }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }


        public double getTotal() { return total; }
        public void setTotal(double total) { this.total = total; }

        public Object getBookingDate() { return bookingDate; }
        public void setBookingDate(Object bookingDate) { this.bookingDate = bookingDate; }

        public Object getCreatedAt() { return createdAt; }
        public void setCreatedAt(Object createdAt) { this.createdAt = createdAt; }

        public List<BookingItem> getItems() { return items; }
        public void setItems(List<BookingItem> items) { this.items = items; }
    }

    // BookingItem model class
    public static class BookingItem {
        private BookingCourse course;
        @PropertyName("class")
        private BookingClass bookingClass;

        public BookingItem() {
            // Required empty constructor for Firestore
        }

        public BookingItem(BookingCourse course, BookingClass bookingClass) {
            this.course = course;
            this.bookingClass = bookingClass;
        }

        public BookingCourse getCourse() { return course; }
        public void setCourse(BookingCourse course) { this.course = course; }

        @PropertyName("class")
        public BookingClass getBookingClass() { return bookingClass; }
        @PropertyName("class")
        public void setBookingClass(BookingClass bookingClass) { this.bookingClass = bookingClass; }
    }

    // BookingCourse model class
    public static class BookingCourse {
        private String id;
        private String dayofweek;
        private String time;
        private int capacity;
        private String duration;
        private float tPrice;
        private String type;
        private String description;

        public BookingCourse() {
            // Required empty constructor for Firestore
        }

        public BookingCourse(String id, String dayofweek, String time, int capacity, String duration, 
                           float tPrice, String type, String description) {
            this.id = id;
            this.dayofweek = dayofweek;
            this.time = time;
            this.capacity = capacity;
            this.duration = duration;
            this.tPrice = tPrice;
            this.type = type;
            this.description = description;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getDayofweek() { return dayofweek; }
        public void setDayofweek(String dayofweek) { this.dayofweek = dayofweek; }

        public String getTime() { return time; }
        public void setTime(String time) { this.time = time; }

        public int getCapacity() { return capacity; }
        public void setCapacity(int capacity) { this.capacity = capacity; }

        public String getDuration() { return duration; }
        public void setDuration(String duration) { this.duration = duration; }

        public float gettPrice() { return tPrice; }
        public void settPrice(float tPrice) { this.tPrice = tPrice; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    // BookingClass model class
    public static class BookingClass {
        private String date;
        private String teacher;
        private String comments;
        private String course_id;

        public BookingClass() {
            // Required empty constructor for Firestore
        }

        public BookingClass(String date, String teacher, String comments, String course_id) {
            this.date = date;
            this.teacher = teacher;
            this.comments = comments;
            this.course_id = course_id;
        }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public String getTeacher() { return teacher; }
        public void setTeacher(String teacher) { this.teacher = teacher; }

        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }

        public String getCourse_id() { return course_id; }
        public void setCourse_id(String course_id) { this.course_id = course_id; }
    }

    // RecyclerView Adapter for Bookings
    public static class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BookingViewHolder> {
        private List<Booking> bookings;

        public BookingAdapter(List<Booking> bookings) {
            this.bookings = bookings != null ? bookings : new ArrayList<>();
        }

        @NonNull
        @Override
        public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.booking_item, parent, false);
            return new BookingViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
            Booking booking = bookings.get(position);
            holder.bind(booking);
        }

        @Override
        public int getItemCount() {
            return bookings.size();
        }

        public void updateBookings(List<Booking> newBookings) {
            this.bookings = newBookings != null ? newBookings : new ArrayList<>();
            notifyDataSetChanged();
        }

        public static class BookingViewHolder extends RecyclerView.ViewHolder {
            private TextView tvEmail, tvStatus, tvTotal, tvBookingDate, tvItemsCount;
            private TextView tvCourseType, tvCourseDay, tvCourseTime, tvCourseDuration, tvCoursePrice, tvCourseCapacity;
            private TextView tvClassDate, tvClassTeacher, tvClassComments;

            public BookingViewHolder(@NonNull View itemView) {
                super(itemView);
                tvEmail = itemView.findViewById(R.id.tvEmail);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                tvTotal = itemView.findViewById(R.id.tvTotal);
                tvBookingDate = itemView.findViewById(R.id.tvBookingDate);
                tvItemsCount = itemView.findViewById(R.id.tvItemsCount);
                
                // Course details
                tvCourseType = itemView.findViewById(R.id.tvCourseType);
                tvCourseDay = itemView.findViewById(R.id.tvCourseDay);
                tvCourseTime = itemView.findViewById(R.id.tvCourseTime);
                tvCourseDuration = itemView.findViewById(R.id.tvCourseDuration);
                tvCoursePrice = itemView.findViewById(R.id.tvCoursePrice);
                tvCourseCapacity = itemView.findViewById(R.id.tvCourseCapacity);
                
                // Class details
                tvClassDate = itemView.findViewById(R.id.tvClassDate);
                tvClassTeacher = itemView.findViewById(R.id.tvClassTeacher);
                tvClassComments = itemView.findViewById(R.id.tvClassComments);
            }

            public void bind(Booking booking) {
                // Basic booking info
                tvEmail.setText("Email: " + (booking.getEmail() != null ? booking.getEmail() : "N/A"));
                tvStatus.setText("Status: " + (booking.getStatus() != null ? booking.getStatus() : "N/A"));
                tvTotal.setText("Total: $" + String.format("%.2f", booking.getTotal()));
                
                // Format booking date
                String formattedDate = "N/A";
                if (booking.getBookingDate() != null) {
                    try {
                        Date date = null;
                        if (booking.getBookingDate() instanceof Timestamp) {
                            date = ((Timestamp) booking.getBookingDate()).toDate();
                        } else if (booking.getBookingDate() instanceof Date) {
                            date = (Date) booking.getBookingDate();
                        }
                        
                        if (date != null) {
                            SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy 'at' HH:mm", Locale.ENGLISH);
                            formattedDate = sdf.format(date);
                        }
                    } catch (Exception e) {
                        Log.e("BookingViewHolder", "Error formatting date: " + e.getMessage());
                        formattedDate = booking.getBookingDate().toString();
                    }
                }
                tvBookingDate.setText("Booking Date: " + formattedDate);
                
                int itemCount = booking.getItems() != null ? booking.getItems().size() : 0;
                tvItemsCount.setText("Items: " + itemCount);
                
                // Show first item details if available
                if (booking.getItems() != null && !booking.getItems().isEmpty()) {
                    BookingItem firstItem = booking.getItems().get(0);
                    
                    // Course details
                    if (firstItem.getCourse() != null) {
                        BookingCourse course = firstItem.getCourse();
                        tvCourseType.setText("Type: " + (course.getType() != null ? course.getType() : "N/A"));
                        tvCourseDay.setText("Day: " + (course.getDayofweek() != null ? course.getDayofweek() : "N/A"));
                        tvCourseTime.setText("Time: " + (course.getTime() != null ? course.getTime() : "N/A"));
                        tvCourseDuration.setText("Duration: " + (course.getDuration() != null ? course.getDuration() + " min" : "N/A"));
                        tvCoursePrice.setText("Price: $" + course.gettPrice());
                        tvCourseCapacity.setText("Capacity: " + course.getCapacity());
                    } else {
                        tvCourseType.setText("Type: N/A");
                        tvCourseDay.setText("Day: N/A");
                        tvCourseTime.setText("Time: N/A");
                        tvCourseDuration.setText("Duration: N/A");
                        tvCoursePrice.setText("Price: N/A");
                        tvCourseCapacity.setText("Capacity: N/A");
                    }
                    
                    // Class details
                    if (firstItem.getBookingClass() != null) {
                        BookingClass bookingClass = firstItem.getBookingClass();
                        tvClassDate.setText("Class Date: " + (bookingClass.getDate() != null ? bookingClass.getDate() : "N/A"));
                        tvClassTeacher.setText("Teacher: " + (bookingClass.getTeacher() != null ? bookingClass.getTeacher() : "N/A"));
                        tvClassComments.setText("Comments: " + (bookingClass.getComments() != null ? bookingClass.getComments() : "N/A"));
                    } else {
                        tvClassDate.setText("Class Date: N/A");
                        tvClassTeacher.setText("Teacher: N/A");
                        tvClassComments.setText("Comments: N/A");
                    }
                } else {
                    // No items available
                    tvCourseType.setText("Type: N/A");
                    tvCourseDay.setText("Day: N/A");
                    tvCourseTime.setText("Time: N/A");
                    tvCourseDuration.setText("Duration: N/A");
                    tvCoursePrice.setText("Price: N/A");
                    tvCourseCapacity.setText("Capacity: N/A");
                    tvClassDate.setText("Class Date: N/A");
                    tvClassTeacher.setText("Teacher: N/A");
                    tvClassComments.setText("Comments: N/A");
                }
            }
        }
    }
}
