import { Ionicons } from "@expo/vector-icons";
import { getAuth } from "firebase/auth";
import {
  collection,
  doc,
  getDocs,
  query,
  updateDoc,
  where,
} from "firebase/firestore";
import React, { useEffect, useState } from "react";
import {
  Alert,
  FlatList,
  SafeAreaView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from "react-native";
import { db } from "../firebase";

interface YogaClass {
  course_id: string;
  comments: string;
  date: string;
  teacher: string;
}

interface YogaCourse {
  id: string;
  type: string;
  dayofweek: string;
  time: string;
  duration: string;
  capacity: number;
  tPrice: number;
  description: string;
}

interface BookedClass {
  id: string;
  class: YogaClass;
  course: YogaCourse;
  email: string;
  bookingDate: string;
  status: "confirmed" | "cancelled";
}

interface BookedClassesScreenProps {
  onClose: () => void;
}

export default function BookedClassesScreen({
  onClose,
}: BookedClassesScreenProps) {
  const [bookedClasses, setBookedClasses] = useState<BookedClass[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    // Automatically load bookings for current user
    fetchUserBookings();
  }, []);

  const fetchUserBookings = async () => {
    setLoading(true);
    try {
      const auth = getAuth();
      const currentUser = auth.currentUser;

      if (!currentUser) {
        Alert.alert("Error", "Please login to view your bookings");
        setLoading(false);
        return;
      }

      // Query Firebase for bookings of current user (by userId or email)
      const bookingsQuery = query(
        collection(db, "bookings"),
        where("userId", "==", currentUser.uid)
      );
      const bookingsSnapshot = await getDocs(bookingsQuery);
      const bookings = bookingsSnapshot.docs.map((doc) => ({
        id: doc.id,
        ...doc.data(),
      }));
      console.log("Fetched bookings:", bookings);

      const bookedClasses = bookings.flatMap((booking: any) =>
        booking.items.map((item: any) => ({
          id: booking.id,
          class: item.class,
          course: item.course,
          email: booking.email,
          bookingDate:
            booking.bookingDate?.toDate?.()?.toISOString() ||
            booking.bookingDate,
          status: booking.status || "confirmed",
        }))
      );

      setBookedClasses(bookedClasses);
    } catch (error) {
      console.error("Error loading user bookings from Firebase:", error);
      Alert.alert("Error", "Failed to load your bookings");
    } finally {
      setLoading(false);
    }
  };

  const cancelBooking = (bookingId: string) => {
    Alert.alert(
      "Cancel Booking",
      "Are you sure you want to cancel this booking?",
      [
        { text: "No", style: "cancel" },
        {
          text: "Yes, Cancel",
          style: "destructive",
          onPress: async () => {
            try {
              // Update booking status in Firebase
              const bookingRef = doc(db, "bookings", bookingId);
              await updateDoc(bookingRef, {
                status: "cancelled",
              });

              // Update local state
              const updatedClasses = bookedClasses.map((booking) =>
                booking.id === bookingId
                  ? { ...booking, status: "cancelled" as const }
                  : booking
              );

              setBookedClasses(updatedClasses);
              Alert.alert("Success", "Booking cancelled successfully");
            } catch (error) {
              console.error("Error cancelling booking:", error);
              Alert.alert("Error", "Failed to cancel booking");
            }
          },
        },
      ]
    );
  };

  const renderBookedClass = ({ item }: { item: BookedClass }) => (
    <View
      style={[
        styles.bookingCard,
        item.status === "cancelled" && styles.cancelledCard,
      ]}
    >
      <View style={styles.cardHeader}>
        <Text style={styles.courseType}>{item.course.type}</Text>
        <View
          style={[
            styles.statusBadge,
            item.status === "confirmed"
              ? styles.confirmedBadge
              : styles.cancelledBadge,
          ]}
        >
          <Text
            style={[
              styles.statusText,
              item.status === "confirmed"
                ? styles.confirmedText
                : styles.cancelledText,
            ]}
          >
            {item.status === "confirmed" ? "CONFIRMED" : "CANCELLED"}
          </Text>
        </View>
      </View>

      <Text style={styles.teacher}>Teacher: {item.class.teacher}</Text>
      <Text style={styles.detail}>Date: {item.class.date}</Text>
      <Text style={styles.detail}>Day: {item.course.dayofweek}</Text>
      <Text style={styles.detail}>Time: {item.course.time}</Text>
      <Text style={styles.detail}>Duration: {item.course.duration}</Text>
      <Text style={styles.price}>Price: ${item.course.tPrice}</Text>

      {item.class.comments && (
        <Text style={styles.comments}>Comments: {item.class.comments}</Text>
      )}

      <Text style={styles.bookingInfo}>
        Booked: {new Date(item.bookingDate).toLocaleDateString()}
      </Text>

      {item.status === "confirmed" && (
        <TouchableOpacity
          style={styles.cancelButton}
          onPress={() => cancelBooking(item.id)}
        >
          <Text style={styles.cancelButtonText}>Cancel Booking</Text>
        </TouchableOpacity>
      )}
    </View>
  );

  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.header}>
        <TouchableOpacity style={styles.backButton} onPress={onClose}>
          <Ionicons name="arrow-back" size={24} color="#333" />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>My Bookings</Text>
        <TouchableOpacity
          style={styles.refreshButton}
          onPress={fetchUserBookings}
          disabled={loading}
        >
          <Ionicons
            name="refresh"
            size={24}
            color={loading ? "#ccc" : "#3b5998"}
          />
        </TouchableOpacity>
      </View>

      {loading ? (
        <View style={styles.loadingContainer}>
          <Text style={styles.loadingText}>Loading bookings...</Text>
        </View>
      ) : bookedClasses.length === 0 ? (
        <View style={styles.emptyContainer}>
          <Ionicons name="calendar-outline" size={80} color="#ccc" />
          <Text style={styles.emptyText}>
            No bookings found for your account
          </Text>
        </View>
      ) : (
        <FlatList
          data={bookedClasses}
          renderItem={renderBookedClass}
          keyExtractor={(item) => item.id}
          contentContainerStyle={styles.listContainer}
        />
      )}
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    marginTop: 20,
    backgroundColor: "#f7f7f7",
  },
  header: {
    flexDirection: "row",
    alignItems: "center",
    padding: 16,
    backgroundColor: "#fff",
    borderBottomWidth: 1,
    borderBottomColor: "#e0e0e0",
  },
  backButton: {
    marginRight: 16,
  },
  refreshButton: {
    marginLeft: "auto",
    padding: 8,
  },
  headerTitle: {
    fontSize: 20,
    fontWeight: "bold",
    color: "#333",
    flex: 1,
  },
  listContainer: {
    padding: 16,
  },
  bookingCard: {
    backgroundColor: "#fff",
    borderRadius: 12,
    padding: 16,
    marginBottom: 16,
    shadowColor: "#000",
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.08,
    shadowRadius: 4,
    elevation: 2,
  },
  cancelledCard: {
    opacity: 0.7,
    backgroundColor: "#f8f9fa",
  },
  cardHeader: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginBottom: 8,
  },
  courseType: {
    fontSize: 18,
    fontWeight: "bold",
    color: "#333",
    flex: 1,
  },
  statusBadge: {
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: 12,
  },
  confirmedBadge: {
    backgroundColor: "#d4edda",
  },
  cancelledBadge: {
    backgroundColor: "#f8d7da",
  },
  statusText: {
    fontSize: 12,
    fontWeight: "bold",
  },
  confirmedText: {
    color: "#155724",
  },
  cancelledText: {
    color: "#721c24",
  },
  teacher: {
    fontSize: 16,
    fontWeight: "600",
    color: "#3b5998",
    marginBottom: 4,
  },
  detail: {
    fontSize: 14,
    color: "#666",
    marginBottom: 2,
  },
  price: {
    fontSize: 16,
    fontWeight: "bold",
    color: "#28a745",
    marginTop: 4,
  },
  comments: {
    fontSize: 14,
    color: "#666",
    fontStyle: "italic",
    marginTop: 4,
  },
  bookingInfo: {
    fontSize: 12,
    color: "#999",
    marginTop: 8,
  },
  cancelButton: {
    backgroundColor: "#dc3545",
    borderRadius: 8,
    paddingVertical: 8,
    paddingHorizontal: 16,
    alignSelf: "flex-start",
    marginTop: 12,
  },
  cancelButtonText: {
    color: "#fff",
    fontSize: 14,
    fontWeight: "600",
  },
  loadingContainer: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
  },
  loadingText: {
    fontSize: 16,
    color: "#666",
  },
  emptyContainer: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    padding: 40,
  },
  emptyText: {
    fontSize: 16,
    color: "#666",
    textAlign: "center",
    marginTop: 16,
  },
});
