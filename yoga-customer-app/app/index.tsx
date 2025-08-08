import { Ionicons } from "@expo/vector-icons";
import AsyncStorage from "@react-native-async-storage/async-storage";
import { onAuthStateChanged, signOut } from "firebase/auth";
import { collection, doc, getDoc, getDocs } from "firebase/firestore";
import { useEffect, useState } from "react";
import {
  ActivityIndicator,
  Alert,
  FlatList,
  LayoutAnimation,
  Modal,
  Platform,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  UIManager,
  View,
} from "react-native";
import BookedClassesScreen from "../components/BookedClassesScreen";
import CartScreen from "../components/CartScreen";
import LoginScreen from "../components/LoginScreen";
import SignupScreen from "../components/SignupScreen";
import { auth, db } from "../firebase";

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

if (
  Platform.OS === "android" &&
  UIManager.setLayoutAnimationEnabledExperimental
) {
  UIManager.setLayoutAnimationEnabledExperimental(true);
}

export default function Index() {
  const [classes, setClasses] = useState<YogaClass[]>([]);
  const [courses, setCourses] = useState<YogaCourse[]>([]);
  const [filteredClasses, setFilteredClasses] = useState<YogaClass[]>([]);
  const [loading, setLoading] = useState(true);
  const [expandedIndex, setExpandedIndex] = useState<number | null>(null);
  const [cart, setCart] = useState<CartItem[]>([]);
  const [showCart, setShowCart] = useState(false);
  const [showBookedClasses, setShowBookedClasses] = useState(false);
  const [showLogin, setShowLogin] = useState(false);
  const [showSignup, setShowSignup] = useState(false);
  const [currentUser, setCurrentUser] = useState<any>(null);

  const [searchDay, setSearchDay] = useState("");
  const [searchTime, setSearchTime] = useState("");
  const [showSearch, setShowSearch] = useState(false);
  const [showMenu, setShowMenu] = useState(false);

  useEffect(() => {
    // Listen for authentication state changes
    const unsubscribe = onAuthStateChanged(auth, async (user) => {
      if (user) {
        // console.log("User is signed in:", user);
        // Fetch fresh user data from Firestore every time
        try {
          const userDocRef = doc(db, "users", user.uid);
          const userDoc = await getDoc(userDocRef);

          if (userDoc.exists()) {
            const userData = userDoc.data();
            const userInfo = {
              uid: user.uid,
              email: user.email,
              name: userData.name || "User",
              ...userData,
            };
            // console.log("Fetched fresh user data from Firestore:", userInfo);
            setCurrentUser(userInfo);
          } else {
            console.log("No user document found in Firestore");
            setCurrentUser({
              uid: user.uid,
              email: user.email,
              name: "User",
            });
          }
        } catch (error) {
          console.log("Error fetching user data from Firestore:", error);
          setCurrentUser({
            uid: user.uid,
            email: user.email,
            name: "User",
          });
        }
      } else {
        // User is signed out
        setCurrentUser(null);
        setCart([]); // Clear cart when user logs out
      }
    });

    fetchData();

    // Cleanup subscription on unmount
    return () => unsubscribe();
  }, []);

  // Load cart when currentUser changes
  useEffect(() => {
    if (currentUser) {
      loadCart();
    }
  }, [currentUser]);

  // Load cart count from storage for display
  const loadCart = async () => {
    try {
      if (currentUser) {
        const cartKey = `cart_${currentUser.uid}`;
        const savedCart = await AsyncStorage.getItem(cartKey); // key-value
        if (savedCart) {
          const cartItems = JSON.parse(savedCart);
          setCart(cartItems);
        } else {
          setCart([]);
        }
      } else {
        setCart([]);
      }
    } catch (error) {
      console.log("Error loading cart:", error);
    }
  };

  const fetchData = async () => {
    setLoading(true);
    try {
      // Fetch courses
      const coursesSnapshot = await getDocs(collection(db, "courses"));
      const coursesList = coursesSnapshot.docs.map((doc) => ({
        id: doc.id,
        type: doc.data().type,
        dayofweek: doc.data().dayofweek,
        time: doc.data().time,
        duration: doc.data().duration,
        capacity: doc.data().capacity,
        tPrice: doc.data().tPrice,
        description: doc.data().description,
      }));
      setCourses(coursesList);

      // Fetch classes
      const classesSnapshot = await getDocs(collection(db, "classes"));
      const classesList = classesSnapshot.docs.map((doc) => {
        const data = doc.data();
        return {
          course_id: data.course_id,
          comments: data.comments,
          date: data.date,
          teacher: data.teacher,
        };
      });
      setClasses(classesList);
      setFilteredClasses(classesList);
    } catch (err) {
      console.error("Error fetching data:", err);
    } finally {
      setLoading(false);
    }
  };

  // Filter classes based on search criteria
  useEffect(() => {
    if (!searchDay && !searchTime) {
      setFilteredClasses(classes);
      return;
    }

    const filtered = classes.filter((classItem) => {
      const course = getCourse(classItem.course_id);
      if (!course) return false;

      const dayMatch = course.dayofweek
        .toLowerCase()
        .includes(searchDay.toLowerCase());

      const timeMatch = course.time
        .toLowerCase()
        .includes(searchTime.toLowerCase());

      return dayMatch && timeMatch;
    });

    setFilteredClasses(filtered);
    setExpandedIndex(null); // Reset expanded state when filtering
  }, [searchDay, searchTime, classes, courses]);

  // Map course_id to course data
  const getCourse = (course_id: string) =>
    courses.find((c) => c.id === course_id);

  const handleToggle = (idx: number) => {
    LayoutAnimation.configureNext(LayoutAnimation.Presets.easeInEaseOut);
    setExpandedIndex(expandedIndex === idx ? null : idx);
  };

  const toggleSearch = () => {
    LayoutAnimation.configureNext(LayoutAnimation.Presets.easeInEaseOut);
    setShowSearch(!showSearch);
    if (showSearch) {
      // Clear search when hiding
      setSearchDay("");
      setSearchTime("");
    }
  };

  const clearSearch = () => {
    setSearchDay("");
    setSearchTime("");
  };

  // Cart functions
  const addToCart = async (yogaClass: YogaClass) => {
    console.log("Adding to cart:", yogaClass);
    if (!currentUser) {
      Alert.alert(
        "Login Required",
        "Please login to add classes to your cart",
        [
          { text: "Cancel", style: "cancel" },
          { text: "Login", onPress: () => setShowLogin(true) },
        ]
      );
      return;
    }

    const course = getCourse(yogaClass.course_id);
    if (!course) {
      Alert.alert("Error", "Course information not found");
      return;
    }

    const existingItem = cart.find(
      (item) =>
        item.class.course_id === yogaClass.course_id &&
        item.class.date === yogaClass.date &&
        item.class.teacher === yogaClass.teacher
    );

    if (existingItem) {
      Alert.alert("Already in Cart", "This class is already in your cart");
      return;
    }

    const newItem: CartItem = {
      class: yogaClass,
      course: course,
    };

    const updatedCart = [...cart, newItem];
    setCart(updatedCart);

    const cartKey = `cart_${currentUser.uid}`;
    await AsyncStorage.setItem(cartKey, JSON.stringify(updatedCart));

    Alert.alert(
      "Added to Cart",
      `${course.type} class on ${yogaClass.date} has been added to your cart`,
      [{ text: "OK" }]
    );
  };

  // const getCartTotal = () => {
  //   return cart.reduce(
  //     (total, item) => total + item.course.tPrice * item.quantity,
  //     0
  //   );
  // };

  const getCartItemCount = () => {
    return cart.length;
  };

  const handleLoginSuccess = () => {
    setShowLogin(false);
    setShowSignup(false);
    // User state will be updated automatically by onAuthStateChanged
  };

  const handleLogout = () => {
    Alert.alert("Logout", "Are you sure you want to logout?", [
      { text: "Cancel", style: "cancel" },
      {
        text: "Logout",
        style: "destructive",
        onPress: async () => {
          try {
            await signOut(auth);
            setCart([]); // Clear cart on logout
            Alert.alert("Success", "Logged out successfully");
          } catch (error) {
            console.error("Logout error:", error);
            Alert.alert("Error", "Failed to logout. Please try again.");
          }
        },
      },
    ]);
  };

  if (loading) {
    return (
      <View style={styles.container}>
        <ActivityIndicator size="large" color="#3b5998" />
      </View>
    );
  }

  if (showLogin) {
    return (
      <LoginScreen
        onClose={() => setShowLogin(false)}
        onLoginSuccess={handleLoginSuccess}
        onSwitchToSignup={() => {
          setShowLogin(false);
          setShowSignup(true);
        }}
      />
    );
  }

  if (showSignup) {
    return (
      <SignupScreen
        onClose={() => setShowSignup(false)}
        onSignupSuccess={handleLoginSuccess}
        onSwitchToLogin={() => {
          setShowSignup(false);
          setShowLogin(true);
        }}
      />
    );
  }

  if (showCart) {
    return (
      <CartScreen
        onClose={() => {
          setShowCart(false);
          loadCart();
        }}
      />
    );
  }

  if (showBookedClasses) {
    return <BookedClassesScreen onClose={() => setShowBookedClasses(false)} />;
  }

  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.header}>
        <Text style={styles.title}>Classes</Text>
        <View style={styles.headerButtons}>
          {currentUser && (
            <TouchableOpacity
              style={styles.cartButton}
              onPress={() => setShowCart(true)}
            >
              <Text style={styles.cartButtonText}>
                Cart ({getCartItemCount()})
              </Text>
            </TouchableOpacity>
          )}
          <TouchableOpacity
            style={styles.menuButton}
            onPress={() => setShowMenu(true)}
          >
            <Ionicons name="menu" size={24} color="#fff" />
          </TouchableOpacity>
        </View>
      </View>

      {/* Hamburger Menu Modal */}
      <Modal
        visible={showMenu}
        transparent={true}
        animationType="fade"
        onRequestClose={() => setShowMenu(false)}
      >
        <TouchableOpacity
          style={styles.menuOverlay}
          activeOpacity={1}
          onPress={() => setShowMenu(false)}
        >
          <View style={styles.menuContainer}>
            <View style={styles.menuHeader}>
              <Text style={styles.menuTitle}>Menu</Text>
              <TouchableOpacity onPress={() => setShowMenu(false)}>
                <Ionicons name="close" size={24} color="#333" />
              </TouchableOpacity>
            </View>

            {currentUser ? (
              <>
                <TouchableOpacity
                  style={styles.menuItem}
                  onPress={() => {
                    setShowMenu(false);
                    setShowBookedClasses(true);
                  }}
                >
                  <Ionicons name="calendar-outline" size={20} color="#6f42c1" />
                  <Text style={styles.menuItemText}>My Bookings</Text>
                </TouchableOpacity>

                <TouchableOpacity
                  style={styles.menuItem}
                  onPress={() => {
                    setShowMenu(false);
                    toggleSearch();
                  }}
                >
                  <Ionicons name="search-outline" size={20} color="#3b5998" />
                  <Text style={styles.menuItemText}>
                    {showSearch ? "Hide Search" : "Search Classes"}
                  </Text>
                </TouchableOpacity>

                <View style={styles.menuDivider} />

                <TouchableOpacity
                  style={styles.menuItem}
                  onPress={() => {
                    setShowMenu(false);
                    handleLogout();
                  }}
                >
                  <Ionicons name="log-out-outline" size={20} color="#dc3545" />
                  <Text style={[styles.menuItemText, { color: "#dc3545" }]}>
                    Logout
                  </Text>
                </TouchableOpacity>
              </>
            ) : (
              <>
                <TouchableOpacity
                  style={styles.menuItem}
                  onPress={() => {
                    setShowMenu(false);
                    setShowLogin(true);
                  }}
                >
                  <Ionicons name="log-in-outline" size={20} color="#007bff" />
                  <Text style={styles.menuItemText}>Login</Text>
                </TouchableOpacity>

                <TouchableOpacity
                  style={styles.menuItem}
                  onPress={() => {
                    setShowMenu(false);
                    toggleSearch();
                  }}
                >
                  <Ionicons name="search-outline" size={20} color="#3b5998" />
                  <Text style={styles.menuItemText}>
                    {showSearch ? "Hide Search" : "Search Classes"}
                  </Text>
                </TouchableOpacity>
              </>
            )}
          </View>
        </TouchableOpacity>
      </Modal>

      {currentUser && (
        <View style={styles.welcomeContainer}>
          <Text style={styles.welcomeText}>
            Welcome back, {currentUser.name}!
          </Text>
        </View>
      )}

      {showSearch && (
        <View style={styles.searchContainer}>
          <View style={styles.searchRow}>
            <View style={styles.searchField}>
              <Text style={styles.searchLabel}>Day of Week:</Text>
              <TextInput
                style={styles.searchInput}
                placeholder="e.g., Monday, Tuesday..."
                value={searchDay}
                onChangeText={setSearchDay}
                placeholderTextColor="#999"
              />
            </View>
            <View style={styles.searchField}>
              <Text style={styles.searchLabel}>Time:</Text>
              <TextInput
                style={styles.searchInput}
                placeholder="e.g., 9:00, morning..."
                value={searchTime}
                onChangeText={setSearchTime}
                placeholderTextColor="#999"
              />
            </View>
          </View>

          {(searchDay || searchTime) && (
            <TouchableOpacity style={styles.clearButton} onPress={clearSearch}>
              <Text style={styles.clearButtonText}>Clear Search</Text>
            </TouchableOpacity>
          )}

          <Text style={styles.resultsText}>
            {filteredClasses.length} class
            {filteredClasses.length !== 1 ? "es" : ""} found
          </Text>
        </View>
      )}

      <FlatList
        data={filteredClasses}
        keyExtractor={(_, idx) => idx.toString()}
        renderItem={({ item, index }) => {
          const expanded = expandedIndex === index;
          const course = getCourse(item.course_id);
          return (
            <ScrollView style={styles.card}>
              <TouchableOpacity onPress={() => handleToggle(index)}>
                <Text style={styles.classTeacher}>{item.teacher}</Text>
                <Text style={styles.classDate}>Date: {item.date}</Text>
                {course && (
                  <View style={styles.coursePreview}>
                    <Text style={styles.coursePreviewText}>
                      {course.type} • {course.dayofweek} • {course.time}
                    </Text>
                  </View>
                )}
                {item.comments ? (
                  <Text style={styles.classComments}>
                    Comments: {item.comments}
                  </Text>
                ) : null}
                <Text style={styles.classCourse}>
                  (Tap to {expanded ? "hide" : "show"} course details)
                </Text>
              </TouchableOpacity>
              {expanded && course && (
                <View style={styles.dropdown}>
                  <Text style={styles.courseType}>Type: {course.type}</Text>
                  <Text style={styles.courseDetail}>
                    Day: {course.dayofweek}
                  </Text>
                  <Text style={styles.courseDetail}>Time: {course.time}</Text>
                  <Text style={styles.courseDetail}>
                    Duration: {course.duration}
                  </Text>
                  <Text style={styles.courseDetail}>
                    Capacity: {course.capacity} students
                  </Text>
                  <Text style={styles.courseDetail}>
                    Price: ${course.tPrice}
                  </Text>
                  {course.description ? (
                    <Text style={styles.courseDetail}>
                      Description: {course.description}
                    </Text>
                  ) : null}
                  <TouchableOpacity
                    style={styles.addToCartButton}
                    onPress={() => addToCart(item)}
                  >
                    <Text style={styles.addToCartButtonText}>
                      Add to Cart - ${course.tPrice}
                    </Text>
                  </TouchableOpacity>
                </View>
              )}
            </ScrollView>
          );
        }}
        contentContainerStyle={{ paddingBottom: 24 }}
        ListEmptyComponent={
          <View style={styles.emptyContainer}>
            <Text style={styles.emptyText}>
              No classes found matching your search criteria
            </Text>
          </View>
        }
      />
    </SafeAreaView>
  );
}

export const options = {
  headerShown: false,
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: "#f7f7f7",
    padding: 16,
    marginTop: 20,
  },
  header: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginBottom: 20,
  },
  title: {
    fontSize: 20,
    fontWeight: "bold",
    color: "#222",
    flex: 1,
  },
  searchButton: {
    backgroundColor: "#3b5998",
    paddingHorizontal: 16,
    paddingVertical: 8,
    borderRadius: 8,
  },
  searchButtonText: {
    color: "#fff",
    fontSize: 14,
    fontWeight: "600",
  },
  searchContainer: {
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
  searchRow: {
    flexDirection: "row",
    gap: 12,
  },
  searchField: {
    flex: 1,
  },
  searchLabel: {
    fontSize: 14,
    fontWeight: "600",
    color: "#333",
    marginBottom: 6,
  },
  searchInput: {
    borderWidth: 1,
    borderColor: "#ddd",
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 16,
    backgroundColor: "#f9f9f9",
  },
  clearButton: {
    alignSelf: "center",
    marginTop: 12,
    paddingHorizontal: 16,
    paddingVertical: 6,
    backgroundColor: "#f0f0f0",
    borderRadius: 6,
  },
  clearButtonText: {
    color: "#666",
    fontSize: 14,
  },
  resultsText: {
    textAlign: "center",
    marginTop: 12,
    fontSize: 14,
    color: "#666",
    fontStyle: "italic",
  },
  card: {
    backgroundColor: "#fff",
    borderRadius: 12,
    padding: 20,
    marginBottom: 16,
    shadowColor: "#000",
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.08,
    shadowRadius: 4,
    elevation: 2,
  },
  classTeacher: {
    fontSize: 20,
    fontWeight: "bold",
    color: "#3b5998",
    marginBottom: 6,
  },
  classDate: {
    fontSize: 16,
    color: "#555",
    marginBottom: 8,
  },
  coursePreview: {
    backgroundColor: "#f0f4ff",
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 6,
    marginBottom: 8,
  },
  coursePreviewText: {
    fontSize: 14,
    color: "#2a4d8f",
    fontWeight: "500",
  },
  classCourse: {
    fontSize: 15,
    color: "#888",
    marginBottom: 4,
    fontStyle: "italic",
  },
  classComments: {
    fontSize: 15,
    color: "#444",
    marginTop: 6,
    fontStyle: "italic",
  },
  dropdown: {
    marginTop: 12,
    backgroundColor: "#f0f4ff",
    borderRadius: 8,
    padding: 12,
  },
  courseType: {
    fontSize: 17,
    fontWeight: "bold",
    color: "#2a4d8f",
    marginBottom: 6,
  },
  courseDetail: {
    fontSize: 15,
    color: "#333",
    marginBottom: 4,
  },
  emptyContainer: {
    alignItems: "center",
    justifyContent: "center",
    paddingVertical: 40,
  },
  emptyText: {
    fontSize: 16,
    color: "#666",
    textAlign: "center",
  },
  headerButtons: {
    flexDirection: "row",
    gap: 8,
    alignItems: "center",
  },
  cartButton: {
    backgroundColor: "#28a745",
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
  },
  cartButtonText: {
    color: "#fff",
    fontSize: 14,
    fontWeight: "600",
  },
  addToCartButton: {
    backgroundColor: "#007bff",
    paddingVertical: 12,
    paddingHorizontal: 16,
    borderRadius: 8,
    alignItems: "center",
    marginTop: 12,
  },
  addToCartButtonText: {
    color: "#fff",
    fontSize: 16,
    fontWeight: "600",
  },
  welcomeContainer: {
    backgroundColor: "#fff",
    padding: 12,
    marginBottom: 8,
    borderRadius: 8,
    alignItems: "center",
  },
  welcomeText: {
    fontSize: 16,
    color: "#333",
    fontWeight: "500",
  },
  menuButton: {
    backgroundColor: "#3b5998",
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
    marginLeft: 8,
  },
  menuOverlay: {
    flex: 1,
    backgroundColor: "rgba(0, 0, 0, 0.5)",
    justifyContent: "flex-start",
    alignItems: "flex-end",
    paddingTop: 60,
    paddingRight: 16,
  },
  menuContainer: {
    backgroundColor: "#fff",
    borderRadius: 12,
    paddingVertical: 16,
    minWidth: 200,
    shadowColor: "#000",
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.15,
    shadowRadius: 8,
    elevation: 8,
  },
  menuHeader: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    paddingHorizontal: 16,
    paddingBottom: 12,
    borderBottomWidth: 1,
    borderBottomColor: "#eee",
    marginBottom: 8,
  },
  menuTitle: {
    fontSize: 18,
    fontWeight: "bold",
    color: "#333",
  },
  menuItem: {
    flexDirection: "row",
    alignItems: "center",
    paddingHorizontal: 12,
    paddingVertical: 12,
    gap: 12,
  },
  menuItemText: {
    fontSize: 16,
    color: "#333",
    fontWeight: "500",
  },
  menuDivider: {
    height: 1,
    backgroundColor: "#eee",
    marginVertical: 4,
    marginHorizontal: 16,
  },
});
