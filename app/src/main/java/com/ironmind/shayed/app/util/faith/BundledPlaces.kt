package com.ironmind.shayed.app.util.faith

data class GeoPlace(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val countryEn: String,
    val countryBn: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

object BundledPlaces {

    val DEFAULT_PLACE = GeoPlace(
        id = "bd_dhaka",
        nameEn = "Dhaka",
        nameBn = "ঢাকা",
        countryEn = "Bangladesh",
        countryBn = "বাংলাদেশ",
        latitude = 23.8103,
        longitude = 90.4125,
        timeZoneId = "Asia/Dhaka"
    )

    // All 64 Districts of Bangladesh
    val BANGLADESH_DISTRICTS = listOf(
        DEFAULT_PLACE,
        GeoPlace("bd_faridpur", "Faridpur", "ফরিদপুর", "Bangladesh", "বাংলাদেশ", 23.6071, 89.8429, "Asia/Dhaka"),
        GeoPlace("bd_gazipur", "Gazipur", "গাজীপুর", "Bangladesh", "বাংলাদেশ", 23.9999, 90.4203, "Asia/Dhaka"),
        GeoPlace("bd_gopalganj", "Gopalganj", "গোপালগঞ্জ", "Bangladesh", "বাংলাদেশ", 23.0051, 89.8266, "Asia/Dhaka"),
        GeoPlace("bd_kishoreganj", "Kishoreganj", "কিশোরগঞ্জ", "Bangladesh", "বাংলাদেশ", 24.4449, 90.7766, "Asia/Dhaka"),
        GeoPlace("bd_madaripur", "Madaripur", "মাদারীপুর", "Bangladesh", "বাংলাদেশ", 23.1641, 90.1897, "Asia/Dhaka"),
        GeoPlace("bd_manikganj", "Manikganj", "মানিকগঞ্জ", "Bangladesh", "বাংলাদেশ", 23.8644, 90.0047, "Asia/Dhaka"),
        GeoPlace("bd_munshiganj", "Munshiganj", "মুন্সীগঞ্জ", "Bangladesh", "বাংলাদেশ", 23.5422, 90.5305, "Asia/Dhaka"),
        GeoPlace("bd_narayanganj", "Narayanganj", "নারায়ণগঞ্জ", "Bangladesh", "বাংলাদেশ", 23.6238, 90.5000, "Asia/Dhaka"),
        GeoPlace("bd_narsingdi", "Narsingdi", "নরসিংদী", "Bangladesh", "বাংলাদেশ", 23.9322, 90.7154, "Asia/Dhaka"),
        GeoPlace("bd_rajbari", "Rajbari", "রাজবাড়ী", "Bangladesh", "বাংলাদেশ", 23.7574, 89.6445, "Asia/Dhaka"),
        GeoPlace("bd_shariatpur", "Shariatpur", "শরীয়তপুর", "Bangladesh", "বাংলাদেশ", 23.2423, 90.4348, "Asia/Dhaka"),
        GeoPlace("bd_tangail", "Tangail", "টাঙ্গাইল", "Bangladesh", "বাংলাদেশ", 24.2513, 89.9167, "Asia/Dhaka"),

        // Chattogram Division
        GeoPlace("bd_chattogram", "Chattogram", "চট্টগ্রাম", "Bangladesh", "বাংলাদেশ", 22.3569, 91.7832, "Asia/Dhaka"),
        GeoPlace("bd_coxsbazar", "Cox's Bazar", "কক্সবাজার", "Bangladesh", "বাংলাদেশ", 21.4272, 92.0058, "Asia/Dhaka"),
        GeoPlace("bd_cumilla", "Cumilla", "কুমিল্লা", "Bangladesh", "বাংলাদেশ", 23.4607, 91.1809, "Asia/Dhaka"),
        GeoPlace("bd_feni", "Feni", "ফেনী", "Bangladesh", "বাংলাদেশ", 23.0187, 91.3966, "Asia/Dhaka"),
        GeoPlace("bd_brahmanbaria", "Brahmanbaria", "ব্রাহ্মণবাড়িয়া", "Bangladesh", "বাংলাদেশ", 23.9571, 91.1119, "Asia/Dhaka"),
        GeoPlace("bd_chandpur", "Chandpur", "চাঁদপুর", "Bangladesh", "বাংলাদেশ", 23.2333, 90.6667, "Asia/Dhaka"),
        GeoPlace("bd_lakshmipur", "Lakshmipur", "লক্ষ্মীপুর", "Bangladesh", "বাংলাদেশ", 22.9425, 90.8412, "Asia/Dhaka"),
        GeoPlace("bd_noakhali", "Noakhali", "নোয়াখালী", "Bangladesh", "বাংলাদেশ", 22.8696, 91.0994, "Asia/Dhaka"),
        GeoPlace("bd_bandarban", "Bandarban", "বান্দরবান", "Bangladesh", "বাংলাদেশ", 22.1953, 92.2184, "Asia/Dhaka"),
        GeoPlace("bd_khagrachhari", "Khagrachhari", "খাগড়াছড়ি", "Bangladesh", "বাংলাদেশ", 23.1193, 91.9847, "Asia/Dhaka"),
        GeoPlace("bd_rangamati", "Rangamati", "রাঙ্গামাটি", "Bangladesh", "বাংলাদেশ", 22.6533, 92.1753, "Asia/Dhaka"),

        // Sylhet Division
        GeoPlace("bd_sylhet", "Sylhet", "সিলেট", "Bangladesh", "বাংলাদেশ", 24.8949, 91.8687, "Asia/Dhaka"),
        GeoPlace("bd_moulvibazar", "Moulvibazar", "মৌলভীবাজার", "Bangladesh", "বাংলাদেশ", 24.4829, 91.7774, "Asia/Dhaka"),
        GeoPlace("bd_habiganj", "Habiganj", "হবিগঞ্জ", "Bangladesh", "বাংলাদেশ", 24.3749, 91.4155, "Asia/Dhaka"),
        GeoPlace("bd_sunamganj", "Sunamganj", "সুনামগঞ্জ", "Bangladesh", "বাংলাদেশ", 25.0658, 91.3950, "Asia/Dhaka"),

        // Rajshahi Division
        GeoPlace("bd_rajshahi", "Rajshahi", "রাজশাহী", "Bangladesh", "বাংলাদেশ", 24.3745, 88.6042, "Asia/Dhaka"),
        GeoPlace("bd_bogura", "Bogura", "বগুড়া", "Bangladesh", "বাংলাদেশ", 24.8465, 89.3777, "Asia/Dhaka"),
        GeoPlace("bd_joypurhat", "Joypurhat", "জয়পুরহাট", "Bangladesh", "বাংলাদেশ", 25.0968, 89.0227, "Asia/Dhaka"),
        GeoPlace("bd_naogaon", "Naogaon", "নওগাঁ", "Bangladesh", "বাংলাদেশ", 24.7936, 88.9318, "Asia/Dhaka"),
        GeoPlace("bd_natore", "Natore", "নাটোর", "Bangladesh", "বাংলাদেশ", 24.4206, 88.9324, "Asia/Dhaka"),
        GeoPlace("bd_chapai", "Chapainawabganj", "চাঁপাইনবাবগঞ্জ", "Bangladesh", "বাংলাদেশ", 24.5965, 88.2775, "Asia/Dhaka"),
        GeoPlace("bd_pabna", "Pabna", "পাবনা", "Bangladesh", "বাংলাদেশ", 24.0064, 89.2372, "Asia/Dhaka"),
        GeoPlace("bd_sirajganj", "Sirajganj", "সিরাজগঞ্জ", "Bangladesh", "বাংলাদেশ", 24.4534, 89.7008, "Asia/Dhaka"),

        // Khulna Division
        GeoPlace("bd_khulna", "Khulna", "খুলনা", "Bangladesh", "বাংলাদেশ", 22.8456, 89.5403, "Asia/Dhaka"),
        GeoPlace("bd_bagerhat", "Bagerhat", "বাগেরহাট", "Bangladesh", "বাংলাদেশ", 22.6516, 89.7859, "Asia/Dhaka"),
        GeoPlace("bd_chuadanga", "Chuadanga", "চুয়াডাঙ্গা", "Bangladesh", "বাংলাদেশ", 23.6402, 88.8418, "Asia/Dhaka"),
        GeoPlace("bd_jashore", "Jashore", "যশোর", "Bangladesh", "বাংলাদেশ", 23.1664, 89.2081, "Asia/Dhaka"),
        GeoPlace("bd_jhenaidah", "Jhenaidah", "ঝিনাইদহ", "Bangladesh", "বাংলাদেশ", 23.5450, 89.1726, "Asia/Dhaka"),
        GeoPlace("bd_kushtia", "Kushtia", "কুষ্টিয়া", "Bangladesh", "বাংলাদেশ", 23.9013, 89.1205, "Asia/Dhaka"),
        GeoPlace("bd_magura", "Magura", "মাগুরা", "Bangladesh", "বাংলাদেশ", 23.4873, 89.4198, "Asia/Dhaka"),
        GeoPlace("bd_meherpur", "Meherpur", "মেহেরপুর", "Bangladesh", "বাংলাদেশ", 23.7622, 88.6318, "Asia/Dhaka"),
        GeoPlace("bd_narail", "Narail", "নড়াইল", "Bangladesh", "বাংলাদেশ", 23.1725, 89.5127, "Asia/Dhaka"),
        GeoPlace("bd_satkhira", "Satkhira", "সাতক্ষীরা", "Bangladesh", "বাংলাদেশ", 22.7185, 89.0705, "Asia/Dhaka"),

        // Barishal Division
        GeoPlace("bd_barishal", "Barishal", "বরিশাল", "Bangladesh", "বাংলাদেশ", 22.7010, 90.3535, "Asia/Dhaka"),
        GeoPlace("bd_barguna", "Barguna", "বরগুনা", "Bangladesh", "বাংলাদেশ", 22.0953, 90.1121, "Asia/Dhaka"),
        GeoPlace("bd_bhola", "Bhola", "ভোলা", "Bangladesh", "বাংলাদেশ", 22.6859, 90.6481, "Asia/Dhaka"),
        GeoPlace("bd_jhalokati", "Jhalokati", "ঝালকাঠি", "Bangladesh", "বাংলাদেশ", 22.6406, 90.1987, "Asia/Dhaka"),
        GeoPlace("bd_patuakhali", "Patuakhali", "পটুয়াখালী", "Bangladesh", "বাংলাদেশ", 22.3596, 90.3299, "Asia/Dhaka"),
        GeoPlace("bd_pirojpur", "Pirojpur", "পিরোজপুর", "Bangladesh", "বাংলাদেশ", 22.5841, 89.9720, "Asia/Dhaka"),

        // Rangpur Division
        GeoPlace("bd_rangpur", "Rangpur", "রংপুর", "Bangladesh", "বাংলাদেশ", 25.7439, 89.2752, "Asia/Dhaka"),
        GeoPlace("bd_dinajpur", "Dinajpur", "দিনাজপুর", "Bangladesh", "বাংলাদেশ", 25.6217, 88.6355, "Asia/Dhaka"),
        GeoPlace("bd_gaibandha", "Gaibandha", "গাইবান্ধা", "Bangladesh", "বাংলাদেশ", 25.3288, 89.5408, "Asia/Dhaka"),
        GeoPlace("bd_kurigram", "Kurigram", "কুড়িগ্রাম", "Bangladesh", "বাংলাদেশ", 25.8054, 89.6362, "Asia/Dhaka"),
        GeoPlace("bd_lalmonirhat", "Lalmonirhat", "লালমনিরহাট", "Bangladesh", "বাংলাদেশ", 25.9923, 89.2847, "Asia/Dhaka"),
        GeoPlace("bd_nilphamari", "Nilphamari", "নীলফামারী", "Bangladesh", "বাংলাদেশ", 25.9318, 88.8560, "Asia/Dhaka"),
        GeoPlace("bd_panchagarh", "Panchagarh", "পঞ্চগড়", "Bangladesh", "বাংলাদেশ", 26.3411, 88.5542, "Asia/Dhaka"),
        GeoPlace("bd_thakurgaon", "Thakurgaon", "ঠাকুরগাঁও", "Bangladesh", "বাংলাদেশ", 26.0337, 88.4617, "Asia/Dhaka"),

        // Mymensingh Division
        GeoPlace("bd_mymensingh", "Mymensingh", "ময়মনসিংহ", "Bangladesh", "বাংলাদেশ", 24.7471, 90.4203, "Asia/Dhaka"),
        GeoPlace("bd_jamalpur", "Jamalpur", "জামালপুর", "Bangladesh", "বাংলাদেশ", 24.9375, 89.9378, "Asia/Dhaka"),
        GeoPlace("bd_netrokona", "Netrokona", "নেত্রকোণা", "Bangladesh", "বাংলাদেশ", 24.8709, 90.7279, "Asia/Dhaka"),
        GeoPlace("bd_sherpur", "Sherpur", "শেরপুর", "Bangladesh", "বাংলাদেশ", 25.0205, 90.0153, "Asia/Dhaka")
    )

    // Major World Cities
    val MAJOR_WORLD_CITIES = listOf(
        // Middle East & Islamic Capitals
        GeoPlace("world_makkah", "Makkah", "মক্কা", "Saudi Arabia", "সৌদি আরব", 21.4225, 39.8262, "Asia/Riyadh"),
        GeoPlace("world_madinah", "Madinah", "মদিনা", "Saudi Arabia", "সৌদি আরব", 24.5247, 39.5692, "Asia/Riyadh"),
        GeoPlace("world_riyadh", "Riyadh", "রিয়াদ", "Saudi Arabia", "সৌদি আরব", 24.7136, 46.6753, "Asia/Riyadh"),
        GeoPlace("world_jeddah", "Jeddah", "জেদ্দা", "Saudi Arabia", "সৌদি আরব", 21.4858, 39.1925, "Asia/Riyadh"),
        GeoPlace("world_dubai", "Dubai", "দুবাই", "UAE", "সংযুক্ত আরব আমিরাত", 25.2048, 55.2708, "Asia/Dubai"),
        GeoPlace("world_abudhabi", "Abu Dhabi", "আবুধাবি", "UAE", "সংযুক্ত আরব আমিরাত", 24.4539, 54.3773, "Asia/Dubai"),
        GeoPlace("world_doha", "Doha", "দোহা", "Qatar", "কাতার", 25.2854, 51.5310, "Asia/Qatar"),
        GeoPlace("world_kuwait", "Kuwait City", "কুয়েত সিটি", "Kuwait", "কুয়েত", 29.3759, 47.9774, "Asia/Kuwait"),
        GeoPlace("world_muscat", "Muscat", "মাস্কাট", "Oman", "ওমান", 23.5880, 58.3829, "Asia/Muscat"),
        GeoPlace("world_manama", "Manama", "মানামা", "Bahrain", "বাহরাইন", 26.2285, 50.5860, "Asia/Bahrain"),
        GeoPlace("world_cairo", "Cairo", "কায়রো", "Egypt", "মিশর", 30.0444, 31.2357, "Africa/Cairo"),
        GeoPlace("world_istanbul", "Istanbul", "ইস্তাম্বুল", "Turkey", "তুরস্ক", 41.0082, 28.9784, "Europe/Istanbul"),
        GeoPlace("world_ankara", "Ankara", "আঙ্কারা", "Turkey", "তুরস্ক", 39.9334, 32.8597, "Europe/Istanbul"),
        GeoPlace("world_baghdad", "Baghdad", "বাগদাদ", "Iraq", "ইরাক", 33.3152, 44.3661, "Asia/Baghdad"),
        GeoPlace("world_tehran", "Tehran", "তেহরান", "Iran", "ইরান", 35.6892, 51.3890, "Asia/Tehran"),
        GeoPlace("world_jerusalem", "Jerusalem", "জেরুজালেম", "Palestine/Israel", "ফিলিস্তিন/ইসরায়েল", 31.7683, 35.2137, "Asia/Jerusalem"),
        GeoPlace("world_amman", "Amman", "আম্মান", "Jordan", "জর্ডান", 31.9454, 35.9284, "Asia/Amman"),
        GeoPlace("world_beirut", "Beirut", "বৈরুত", "Lebanon", "লেবানন", 33.8938, 35.5018, "Asia/Beirut"),

        // South & Southeast Asia
        GeoPlace("world_karachi", "Karachi", "করাচি", "Pakistan", "পাকিস্তান", 24.8607, 67.0011, "Asia/Karachi"),
        GeoPlace("world_lahore", "Lahore", "লাহোর", "Pakistan", "পাকিস্তান", 31.5204, 74.3587, "Asia/Karachi"),
        GeoPlace("world_islamabad", "Islamabad", "ইসলামাবাদ", "Pakistan", "পাকিস্তান", 33.6844, 73.0479, "Asia/Karachi"),
        GeoPlace("world_delhi", "New Delhi", "নয়াদিল্লি", "India", "ভারত", 28.6139, 77.2090, "Asia/Kolkata"),
        GeoPlace("world_mumbai", "Mumbai", "মুম্বাই", "India", "ভারত", 19.0760, 72.8777, "Asia/Kolkata"),
        GeoPlace("world_kolkata", "Kolkata", "কলকাতা", "India", "ভারত", 22.5726, 88.3639, "Asia/Kolkata"),
        GeoPlace("world_chennai", "Chennai", "চেন্নাই", "India", "ভারত", 13.0827, 80.2707, "Asia/Kolkata"),
        GeoPlace("world_bengaluru", "Bengaluru", "বেঙ্গালুরু", "India", "ভারত", 12.9716, 77.5946, "Asia/Kolkata"),
        GeoPlace("world_hyderabad", "Hyderabad", "হায়দরাবাদ", "India", "ভারত", 17.3850, 78.4867, "Asia/Kolkata"),
        GeoPlace("world_varanasi", "Varanasi", "বারাণসী", "India", "ভারত", 25.3176, 82.9739, "Asia/Kolkata"),
        GeoPlace("world_bodhgaya", "Bodh Gaya", "বোধগয়া", "India", "ভারত", 24.6961, 84.9869, "Asia/Kolkata"),
        GeoPlace("world_colombo", "Colombo", "কলম্বো", "Sri Lanka", "শ্রীলঙ্কা", 6.9271, 79.8612, "Asia/Colombo"),
        GeoPlace("world_kathmandu", "Kathmandu", "কাঠমান্ডু", "Nepal", "নেপাল", 27.7172, 85.3240, "Asia/Kathmandu"),
        GeoPlace("world_thimphu", "Thimphu", "থিম্পু", "Bhutan", "ভুটান", 27.4728, 89.6393, "Asia/Thimphu"),
        GeoPlace("world_kualalumpur", "Kuala Lumpur", "কুয়ালালামপুর", "Malaysia", "মালয়েশিয়া", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        GeoPlace("world_jakarta", "Jakarta", "জাকার্তা", "Indonesia", "ইন্দোনেশিয়া", -6.2088, 106.8456, "Asia/Jakarta"),
        GeoPlace("world_singapore", "Singapore", "সিঙ্গাপুর", "Singapore", "সিঙ্গাপুর", 1.3521, 103.8198, "Asia/Singapore"),
        GeoPlace("world_bangkok", "Bangkok", "ব্যাংকক", "Thailand", "থাইল্যান্ড", 13.7563, 100.5018, "Asia/Bangkok"),
        GeoPlace("world_yangon", "Yangon", "ইয়াঙ্গুন", "Myanmar", "মিয়ানমার", 16.8661, 96.1951, "Asia/Yangon"),
        GeoPlace("world_manila", "Manila", "ম্যানিলা", "Philippines", "ফিলিপাইন", 14.5995, 120.9842, "Asia/Manila"),

        // East Asia
        GeoPlace("world_tokyo", "Tokyo", "টোকিও", "Japan", "জাপান", 35.6762, 139.6503, "Asia/Tokyo"),
        GeoPlace("world_kyoto", "Kyoto", "কিয়োটো", "Japan", "জাপান", 35.0116, 135.7681, "Asia/Tokyo"),
        GeoPlace("world_seoul", "Seoul", "সিউল", "South Korea", "দক্ষিণ কোরিয়া", 37.5665, 126.9780, "Asia/Seoul"),
        GeoPlace("world_beijing", "Beijing", "বেইজিং", "China", "চীন", 39.9042, 116.4074, "Asia/Shanghai"),
        GeoPlace("world_shanghai", "Shanghai", "সাংহাই", "China", "চীন", 31.2304, 121.4737, "Asia/Shanghai"),
        GeoPlace("world_hongkong", "Hong Kong", "হংকং", "Hong Kong", "হংকং", 22.3193, 114.1694, "Asia/Hong_Kong"),

        // Europe
        GeoPlace("world_london", "London", "লন্ডন", "United Kingdom", "যুক্তরাজ্য", 51.5074, -0.1278, "Europe/London"),
        GeoPlace("world_manchester", "Manchester", "ম্যানচেস্টার", "United Kingdom", "যুক্তরাজ্য", 53.4808, -2.2426, "Europe/London"),
        GeoPlace("world_birmingham", "Birmingham", "বার্মিংহাম", "United Kingdom", "যুক্তরাজ্য", 52.4862, -1.8904, "Europe/London"),
        GeoPlace("world_paris", "Paris", "প্যারিস", "France", "ফ্রান্স", 48.8566, 2.3522, "Europe/Paris"),
        GeoPlace("world_berlin", "Berlin", "বার্লিন", "Germany", "জার্মানি", 52.5200, 13.4050, "Europe/Berlin"),
        GeoPlace("world_frankfurt", "Frankfurt", "ফ্রাঙ্কফুর্ট", "Germany", "জার্মানি", 50.1109, 8.6821, "Europe/Berlin"),
        GeoPlace("world_rome", "Rome", "রোম", "Italy", "ইতালি", 41.9028, 12.4964, "Europe/Rome"),
        GeoPlace("world_vatican", "Vatican City", "ভ্যাটিকান সিটি", "Vatican", "ভ্যাটিকান", 41.9029, 12.4534, "Europe/Vatican"),
        GeoPlace("world_madrid", "Madrid", "মাদ্রিদ", "Spain", "স্পেন", 40.4168, -3.7038, "Europe/Madrid"),
        GeoPlace("world_barcelona", "Barcelona", "বার্সেলোনা", "Spain", "স্পেন", 41.3879, 2.1699, "Europe/Madrid"),
        GeoPlace("world_amsterdam", "Amsterdam", "আমস্টারডাম", "Netherlands", "নেদারল্যান্ডস", 52.3676, 4.9041, "Europe/Amsterdam"),
        GeoPlace("world_brussels", "Brussels", "ব্রাসেলস", "Belgium", "বেলজিয়াম", 50.8503, 4.3517, "Europe/Brussels"),
        GeoPlace("world_vienna", "Vienna", "ভিয়েনা", "Austria", "অস্ট্রিয়া", 48.2082, 16.3738, "Europe/Vienna"),
        GeoPlace("world_zurich", "Zurich", "জুরিখ", "Switzerland", "সুইজারল্যান্ড", 47.3769, 8.5417, "Europe/Zurich"),
        GeoPlace("world_geneva", "Geneva", "জেনেভা", "Switzerland", "সুইজারল্যান্ড", 46.2044, 6.1432, "Europe/Zurich"),
        GeoPlace("world_stockholm", "Stockholm", "স্টকহোম", "Sweden", "সুইডেন", 59.3293, 18.0686, "Europe/Stockholm"),
        GeoPlace("world_oslo", "Oslo", "ওসলো", "Norway", "নরওয়ে", 59.9139, 10.7522, "Europe/Oslo"),
        GeoPlace("world_moscow", "Moscow", "মস্কো", "Russia", "রাশিয়া", 55.7558, 37.6173, "Europe/Moscow"),
        GeoPlace("world_athens", "Athens", "অ্যাথেন্স", "Greece", "গ্রিস", 37.9838, 23.7275, "Europe/Athens"),

        // North America
        GeoPlace("world_nyc", "New York", "নিউ ইয়র্ক", "United States", "যুক্তরাষ্ট্র", 40.7128, -74.0060, "America/New_York"),
        GeoPlace("world_dc", "Washington, D.C.", "ওয়াশিংটন ডিসি", "United States", "যুক্তরাষ্ট্র", 38.9072, -77.0369, "America/New_York"),
        GeoPlace("world_chicago", "Chicago", "শিকাগো", "United States", "যুক্তরাষ্ট্র", 41.8781, -87.6298, "America/Chicago"),
        GeoPlace("world_houston", "Houston", "হিউস্টন", "United States", "যুক্তরাষ্ট্র", 29.7604, -95.3698, "America/Chicago"),
        GeoPlace("world_dallas", "Dallas", "ডালাস", "United States", "যুক্তরাষ্ট্র", 32.7767, -96.7970, "America/Chicago"),
        GeoPlace("world_la", "Los Angeles", "লস অ্যাঞ্জেলেস", "United States", "যুক্তরাষ্ট্র", 34.0522, -118.2437, "America/Los_Angeles"),
        GeoPlace("world_sf", "San Francisco", "সান ফ্রান্সিসকো", "United States", "যুক্তরাষ্ট্র", 37.7749, -122.4194, "America/Los_Angeles"),
        GeoPlace("world_toronto", "Toronto", "টরন্টো", "Canada", "কানাডা", 43.6532, -79.3832, "America/Toronto"),
        GeoPlace("world_montreal", "Montreal", "মন্ট্রিল", "Canada", "কানাডা", 45.5017, -73.5673, "America/Toronto"),
        GeoPlace("world_vancouver", "Vancouver", "ভ্যাঙ্কুভার", "Canada", "কানাডা", 49.2827, -123.1207, "America/Vancouver"),
        GeoPlace("world_mexico", "Mexico City", "মেক্সিকো সিটি", "Mexico", "মেক্সিকো", 19.4326, -99.1332, "America/Mexico_City"),

        // Australia & Oceania
        GeoPlace("world_sydney", "Sydney", "সিডনি", "Australia", "অস্ট্রেলিয়া", -33.8688, 151.2093, "Australia/Sydney"),
        GeoPlace("world_melbourne", "Melbourne", "মেলবোর্ন", "Australia", "অস্ট্রেলিয়া", -37.8136, 144.9631, "Australia/Melbourne"),
        GeoPlace("world_auckland", "Auckland", "অকল্যান্ড", "New Zealand", "নিউজিল্যান্ড", -36.8485, 174.7633, "Pacific/Auckland"),

        // Africa
        GeoPlace("world_johannesburg", "Johannesburg", "জোহানেসবার্গ", "South Africa", "দক্ষিণ আফ্রিকা", -26.2041, 28.0473, "Africa/Johannesburg"),
        GeoPlace("world_capetown", "Cape Town", "কেপটাউন", "South Africa", "দক্ষিণ আফ্রিকা", -33.9249, 18.4241, "Africa/Johannesburg"),
        GeoPlace("world_nairobi", "Nairobi", "নাইরোবি", "Kenya", "কেনিয়া", -1.2921, 36.8219, "Africa/Nairobi"),
        GeoPlace("world_lagos", "Lagos", "লাগোস", "Nigeria", "নাইজেরিয়া", 6.5244, 3.3792, "Africa/Lagos"),
        GeoPlace("world_casablanca", "Casablanca", "কাসাব্লাঙ্কা", "Morocco", "মরক্কো", 33.5731, -7.5898, "Africa/Casablanca")
    )

    val ALL_PLACES = BANGLADESH_DISTRICTS + MAJOR_WORLD_CITIES

    fun searchPlaces(query: String): List<GeoPlace> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return ALL_PLACES.take(30)
        return ALL_PLACES.filter {
            it.nameEn.lowercase().contains(q) ||
            it.nameBn.contains(q) ||
            it.countryEn.lowercase().contains(q) ||
            it.countryBn.contains(q)
        }
    }

    /**
     * Resolves the nearest bundled place offline using the Haversine formula.
     * Zero network access and zero Geocoder calls.
     */
    fun findNearestPlace(lat: Double, lng: Double): GeoPlace {
        return ALL_PLACES.minByOrNull { place ->
            val dLat = Math.toRadians(place.latitude - lat)
            val dLng = Math.toRadians(place.longitude - lng)
            val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                    Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(place.latitude)) *
                    Math.sin(dLng / 2) * Math.sin(dLng / 2)
            2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        } ?: DEFAULT_PLACE
    }
}
