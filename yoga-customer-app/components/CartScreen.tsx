import { Ionicons } from "@expo/vector-icons";
import AsyncStorage from "@react-native-async-storage/async-storage";
import { getAuth } from "firebase/auth";
import { addDoc, collection, serverTimestamp } from "firebase/firestore";
import React, { useEffect, useState } from "react";
import {
  Alert,
  FlatList,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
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

interface CartItem {
  class: YogaClass;
  course: YogaCourse;
}

interface CartScreenProps {
  onClose: () => void;
}

export default function CartScreen({ onClose }: CartScreenProps) {
  const [email, setEmail] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [cart, setCart] = useState<CartItem[]>([]);

  useEffect(() => {
    const fetchCart = async () => {
      const auth = getAuth();
      const currentUser = auth.currentUser;

      if (currentUser) {
        const cartKey = `cart_${currentUser.uid}`;
        const storedCart = await AsyncStorage.getItem(cartKey);
        if (storedCart) {
          setCart(JSON.parse(storedCart));
        }
      }
    };

    fetchCart();
  }, []);
  const getCartTotal = () => {
    return cart.reduce((total, item) => total + item.course.tPrice, 0);
  };

  const removeFromCart = async (itemToRemove: CartItem) => {
    Alert.alert(
      "Remove Item",
      "Are you sure you want to remove this item from your cart?",
      [
        { text: "Cancel", style: "cancel" },
        {
          text: "Remove",
          style: "destructive",
          onPress: async () => {
            const updatedCart = cart.filter(
              (item) =>
                !(
                  item.class.course_id === itemToRemove.class.course_id &&
                  item.class.date === itemToRemove.class.date &&
                  item.class.teacher === itemToRemove.class.teacher
                )
            );
            setCart(updatedCart);

            const auth = getAuth();
            const currentUser = auth.currentUser;
            if (currentUser) {
              const cartKey = `cart_${currentUser.uid}`;
              await AsyncStorage.setItem(cartKey, JSON.stringify(updatedCart));
            }
          },
        },
      ]
    );
  };

  const submitBooking = async () => {
    if (!email.trim()) {
      Alert.alert("Error", "Please enter your email address");
      return;
    }

    if (!email.includes("@")) {
      Alert.alert("Error", "Please enter a valid email address");
      return;
    }

    if (cart.length === 0) {
      Alert.alert("Error", "Your cart is empty");
      return;
    }

    setIsSubmitting(true);

    try {
      const auth = getAuth();
      const currentUser = auth.currentUser;

      // Create booking data
      const bookingData = {
        email: email.trim(),
        userId: currentUser?.uid || null,
        items: cart,
        total: getCartTotal(),
        bookingDate: serverTimestamp(),
        status: "confirmed",
        createdAt: serverTimestamp(),
      };

      // Save to Firestore
      const docRef = await addDoc(collection(db, "bookings"), bookingData);
      // console.log("Booking saved to Firestore with ID:", docRef.id);

      // Also save to local storage for offline access
      const localBookingData = {
        id: docRef.id,
        email: email.trim(),
        userId: currentUser?.uid || null,
        items: cart,
        total: getCartTotal(),
        bookingDate: new Date().toISOString(),
        status: "confirmed",
      };

      const existingBookings = await AsyncStorage.getItem("userBookings");
      const bookings = existingBookings ? JSON.parse(existingBookings) : [];
      bookings.push(localBookingData);
      await AsyncStorage.setItem("userBookings", JSON.stringify(bookings));

      Alert.alert(
        "🎉 Booking Confirmed!",
        `Your booking has been submitted successfully!\n\n📧 Email: ${email}\n💰 Total: $${getCartTotal().toFixed(
          2
        )}\n📅 ${
          cart.length
        } classes\n\nA confirmation email will be sent to your inbox.`,
        [
          {
            text: "OK",
            onPress: async () => {
              setCart([]); // Clear cart after successful booking
              const auth = getAuth();
              const currentUser = auth.currentUser;
              if (currentUser) {
                const cartKey = `cart_${currentUser.uid}`;
                await AsyncStorage.setItem(cartKey, JSON.stringify([]));
              }
              setEmail("");
              onClose();
            },
          },
        ]
      );
    } catch (error) {
      console.error("Error submitting booking:", error);
      Alert.alert("Error", "Failed to submit booking. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const renderCartItem = ({ item }: { item: CartItem }) => (
    <View style={styles.cartItem}>
      <View style={styles.itemHeader}>
        <Text style={styles.itemTitle}>{item.course.type}</Text>
        <TouchableOpacity
          style={styles.removeButton}
          onPress={() => removeFromCart(item)}
        >
          <Ionicons name="trash-outline" size={20} color="#dc3545" />
        </TouchableOpacity>
      </View>

      <Text style={styles.itemDetail}>Teacher: {item.class.teacher}</Text>
      <Text style={styles.itemDetail}>Date: {item.class.date}</Text>
      <Text style={styles.itemDetail}>Day: {item.course.dayofweek}</Text>
      <Text style={styles.itemDetail}>Time: {item.course.time}</Text>
      <Text style={styles.itemDetail}>Duration: {item.course.duration}</Text>

      <View style={styles.quantityContainer}>
        <Text style={styles.itemPrice}>${item.course.tPrice.toFixed(2)}</Text>
      </View>
    </View>
  );

  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.header}>
        <TouchableOpacity style={styles.backButton} onPress={onClose}>
          <Ionicons name="arrow-back" size={24} color="#333" />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Shopping Cart</Text>
      </View>

      {cart.length === 0 ? (
        <View style={styles.emptyContainer}>
          <Ionicons name="bag-outline" size={80} color="#ccc" />
          <Text style={styles.emptyText}>Your cart is empty</Text>
          <TouchableOpacity style={styles.continueButton} onPress={onClose}>
            <Text style={styles.continueButtonText}>Continue Shopping</Text>
          </TouchableOpacity>
        </View>
      ) : (
        <ScrollView style={styles.content}>
          <FlatList
            data={cart}
            renderItem={renderCartItem}
            keyExtractor={(item, index) =>
              `${item.class.course_id}-${item.class.date}-${index}`
            }
            scrollEnabled={false}
          />

          <View style={styles.totalContainer}>
            <Text style={styles.totalText}>
              Total: ${getCartTotal().toFixed(2)}
            </Text>
          </View>

          <View style={styles.checkoutContainer}>
            <Text style={styles.checkoutTitle}>Booking Information</Text>

            <Text style={styles.emailLabel}>Email Address *</Text>
            <TextInput
              style={styles.emailInput}
              placeholder="Enter your email address"
              value={email}
              onChangeText={setEmail}
              keyboardType="email-address"
              autoCapitalize="none"
              autoCorrect={false}
            />

            <TouchableOpacity
              style={[
                styles.submitButton,
                isSubmitting && styles.submitButtonDisabled,
              ]}
              onPress={submitBooking}
              disabled={isSubmitting}
            >
              <Text style={styles.submitButtonText}>
                {isSubmitting ? "Submitting..." : "Submit Booking"}
              </Text>
            </TouchableOpacity>

            <Text style={styles.noteText}>
              A confirmation email will be sent to the provided email address.
            </Text>
          </View>
        </ScrollView>
      )}
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: "#f7f7f7",
    marginTop: 20,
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
  headerTitle: {
    fontSize: 20,
    fontWeight: "bold",
    color: "#333",
  },
  content: {
    flex: 1,
    padding: 16,
  },
  cartItem: {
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
  itemHeader: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginBottom: 8,
  },
  itemTitle: {
    fontSize: 18,
    fontWeight: "bold",
    color: "#333",
    flex: 1,
  },
  removeButton: {
    padding: 4,
  },
  itemDetail: {
    fontSize: 14,
    color: "#666",
    marginBottom: 4,
  },
  quantityContainer: {
    flexDirection: "row",
    alignItems: "center",
    marginTop: 12,
    justifyContent: "flex-end",
  },
  itemPrice: {
    fontSize: 18,
    fontWeight: "bold",
    color: "#28a745",
  },
  totalContainer: {
    backgroundColor: "#fff",
    borderRadius: 12,
    padding: 20,
    marginBottom: 20,
    alignItems: "center",
  },
  totalText: {
    fontSize: 24,
    fontWeight: "bold",
    color: "#333",
  },
  checkoutContainer: {
    backgroundColor: "#fff",
    borderRadius: 12,
    padding: 20,
    marginBottom: 20,
  },
  checkoutTitle: {
    fontSize: 20,
    fontWeight: "bold",
    color: "#333",
    marginBottom: 16,
  },
  emailLabel: {
    fontSize: 16,
    fontWeight: "600",
    color: "#333",
    marginBottom: 8,
  },
  emailInput: {
    borderWidth: 1,
    borderColor: "#ddd",
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 12,
    fontSize: 16,
    backgroundColor: "#f9f9f9",
    marginBottom: 20,
  },
  submitButton: {
    backgroundColor: "#28a745",
    borderRadius: 8,
    paddingVertical: 16,
    alignItems: "center",
    marginBottom: 12,
  },
  submitButtonDisabled: {
    opacity: 0.6,
  },
  submitButtonText: {
    color: "#fff",
    fontSize: 18,
    fontWeight: "bold",
  },
  noteText: {
    fontSize: 14,
    color: "#666",
    textAlign: "center",
    fontStyle: "italic",
  },
  emptyContainer: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    padding: 40,
  },
  emptyText: {
    fontSize: 18,
    color: "#666",
    marginTop: 16,
    marginBottom: 24,
  },
  continueButton: {
    backgroundColor: "#3b5998",
    paddingHorizontal: 24,
    paddingVertical: 12,
    borderRadius: 8,
  },
  continueButtonText: {
    color: "#fff",
    fontSize: 16,
    fontWeight: "600",
  },
});
