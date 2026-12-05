package com.example.data

/**
 * Expands community mock data so RideCircle ships with 100 riders (u1..u100)
 * and 100 feed posts (15 core posts + p11..p95).
 */
object MockCommunityExpansion {

    private val firstNames = listOf(
        "Aarav", "Vivaan", "Aditya", "Vihaan", "Arnav", "Reyansh", "Sai", "Ishaan", "Shaurya", "Atharv",
        "Advait", "Kian", "Pranay", "Ritvik", "Dhruv", "Anirudh", "Nikhil", "Varun", "Karan", "Samarth",
        "Tushar", "Gaurav", "Akash", "Mayank", "Harsh", "Chetan", "Suresh", "Rajesh", "Deepak", "Manish",
        "Neha", "Riya", "Kavya", "Aanya", "Diya", "Tanvi", "Pooja", "Sneha", "Shruti", "Nandini",
        "Aishwarya", "Meghna", "Aditi", "Priya", "Sonal", "Ishita", "Niharika", "Radhika", "Kriti", "Swati",
        "Farhan", "Zaid", "Imran", "Armaan", "Rehan", "Danish", "Sameer", "Tariq", "Bilal", "Nabeel",
        "Vikramaditya", "Surya", "Karthikeyan", "Balaji", "Vignesh", "Praveen", "Aravind", "Dinesh", "Madhav", "Gokul",
        "Raghav", "Tejas", "Omkar", "Sanket", "Chinmay", "Amey", "Yash", "Saurabh", "Ashish", "Pankaj",
        "Sandeep", "Nitin", "Abhinav", "Kunal", "Vishal", "Hitesh", "Jatin", "Kushal"
    )

    private val lastNames = listOf(
        "Sharma", "Verma", "Kulkarni", "Patel", "Nair", "Pillai", "Iyer", "Rao", "Reddy", "Gowda",
        "Desai", "Joshi", "Bhat", "Hegde", "Kamath", "Menon", "Kurian", "Chatterjee", "Banerjee", "Sen",
        "Mukherjee", "Bose", "Dutta", "Mehta", "Shah", "Parekh", "Modi", "Chauhan", "Rathod", "Solanki",
        "Singh", "Gill", "Sandhu", "Bedi", "Malhotra", "Kapoor", "Khanna", "Bhatia", "Sethi", "Ahluwalia",
        "Khan", "Siddiqui", "Qureshi", "Ansari", "Mirza", "Sheikh", "D'Souza", "Fernandes", "Mascarenhas", "Pereira"
    )

    private val cityPool = listOf(
        "Bengaluru", "Pune", "Mumbai", "Chennai", "Hyderabad", "Kochi",
        "Jaipur", "Chandigarh", "New Delhi", "Gurugram", "Ahmedabad",
        "Kolkata", "Goa", "Coimbatore", "Mysuru", "Dehradun", "Udaipur", "Surat"
    )

    private val riderStyles = listOf(
        "ADV & Off-Road", "Sport Touring", "Track & Canyon", "Gravel & MTB Cycling",
        "Cruiser & Classic", "Enduro & Trail", "Road Peloton & Audax", "Bikepacking & Highway"
    )

    private val bikeAndBicyclePairs = listOf(
        "RE Himalayan 450 • Trek Checkpoint SL 6",
        "KTM 390 Adventure • Specialized Diverge Comp",
        "Triumph Speed 400 • Giant Revolt Advanced 2",
        "Kawasaki Versys 650 • Canyon Grizl CF SL 6",
        "BMW G 310 GS • Trek Domane AL 4",
        "RE Interceptor 650 • Brompton C Line Explore",
        "Ducati DesertX • Polygon Siskiu T8",
        "Hero XPulse 200 4V • Trek Fuel EX 8",
        "Triumph Street Triple 765 RS • Specialized Tarmac SL8",
        "Honda CB350 RS • Marin Four Corners",
        "Suzuki V-Strom SX 250 • Scott Speedster Gravel",
        "Yamaha MT-03 • Cannondale SuperSix EVO",
        "RE Super Meteor 650 • Bianchi Oltre Comp",
        "Kawasaki Ninja 650 • Van Rysel NCR CF",
        "KTM Duke 390 Gen 3 • Canyon Grail CF SL 7",
        "BMW F 850 GS • Trek Madone SL 7",
        "Triumph Scrambler 400 X • Triban RC 520 Gravel",
        "Aprilia RS 457 • Cannondale Topstone 3"
    )

    private val bioTemplates = listOf(
        "Weekend ghats rider chasing filter coffee, mist, and clean apexes.",
        "Long-distance tourer building memories across state highways and mountain passes.",
        "Gravel cyclist and trail mechanic keeping tubeless sealants, spares, and tools dialed for monsoon runs.",
        "Early morning highway cruiser & dawn peloton rider logging crisp sunrise runs with local clubs.",
        "Track-day learner working on smooth braking markers and clean corner exits.",
        "Classic twin & steel touring bicycle enthusiast who prefers two-lane backroads over expressways.",
        "Photography + two-wheel nomad documenting India's coastal and Himalayan routes.",
        "Daily bicycle commuter by week, dirt-track and gravel explorer every Sunday morning."
    )

    /** 88 additional riders (u13..u100), making MockData.riders total = 100 */
    val extraRiders: List<Rider> = (13..100).map { num ->
        val idx = num - 13
        val first = firstNames[idx % firstNames.size]
        val last = lastNames[(idx * 7 + idx / 5) % lastNames.size]
        val fullName = "$first $last"
        val initials = "${first.first()}${last.first()}".uppercase()
        val city = cityPool[(idx * 3 + idx / 4) % cityPool.size]
        val style = riderStyles[idx % riderStyles.size]
        val garage = bikeAndBicyclePairs[idx % bikeAndBicyclePairs.size]
        val bio = bioTemplates[idx % bioTemplates.size]
        val totalKm = 3800 + (idx * 347) % 31000
        val ridesCount = 9 + (idx * 5) % 68
        val ridesLed = if (idx % 4 == 0) 2 + (idx % 16) else (idx % 5)
        val statesCovered = 2 + (idx * 3) % 17
        val longestRideKm = 320 + (idx * 173) % 2300
        val streak = if (idx % 3 == 0) 1 + (idx % 11) else (idx % 4)
        Rider(
            id = "u$num",
            name = fullName,
            city = city,
            avatarInitials = initials,
            avatarUrl = "rc://rider_u$num",
            bio = bio,
            vehicleSummary = garage,
            riderStyle = style,
            followersCount = 65 + (idx * 29) % 880,
            followingCount = 48 + (idx * 17) % 340,
            isFollowed = idx % 6 == 0,
            totalKm = totalKm,
            ridesCount = ridesCount,
            ridesLed = ridesLed,
            statesCovered = statesCovered,
            longestRideKm = longestRideKm,
            currentStreakWeeks = streak
        )
    }

    private val postLocations = listOf(
        "Nandi Hills, Karnataka",
        "Tamhini Ghat, Maharashtra",
        "ECR Mahabalipuram, Tamil Nadu",
        "Munnar Gap Road, Kerala",
        "Bisle Ghat, Karnataka",
        "Lavasa Curves, Pune",
        "Sambhar Salt Flats, Rajasthan",
        "Kaza Valley, Himachal Pradesh",
        "Atal Setu, Mumbai",
        "MMRT Circuit, Chennai",
        "Kari Motor Speedway, Coimbatore",
        "Chikmagalur Estate Trail, Karnataka",
        "Rann of Kutch, Gujarat",
        "Cherrapunji Ridge, Meghalaya",
        "Chorla Ghat, Goa",
        "Ananthagiri Hills, Telangana",
        "Mussoorie Dhanaulti Rd, Uttarakhand",
        "Coorg Mandalpatti, Karnataka",
        "Lonavala Tiger Point, Maharashtra",
        "Vagamon Pine Valley, Kerala",
        "Udaipur Bahubali Hills, Rajasthan",
        "Mandarmani Coast, West Bengal"
    )

    private val postCaptions = listOf(
        "6:00 AM roll-out beat the city traffic completely. Crisp mountain air and masala dosa stop with the crew!",
        "Fresh Motul 7100 oil + chain slack check done before Sunday's 320 km ghat loop.",
        "Picked up a new ECE 22.06 helmet and dialed in the Sena intercom flush inside the liner—zero wind noise at 100 km/h.",
        "Dropped tubeless gravel pressure to 28 PSI at the trailhead; Shimano GRX clutch climbed cleanly up the wet rock shelf.",
        "Dialed in two clicks of rear preload before loading the panniers for this weekend's 500 km highway run.",
        "Nothing beats empty coastal tarmac right after sunrise. Smooth cadence, crisp shifting, and zero rush.",
        "Fresh tubeless gravel rubber seated and sealed—steering feels razor sharp on broken estate patches now.",
        "Track briefing done, tyre pressures set cold, and ready for three back-to-back 20-minute sessions.",
        "Stopped at an estate shack for black pepper coffee while monsoon clouds rolled across the ridge.",
        "Pre-ride 12-point bolt and brake pad check paid off—zero rattles after 160 km of rough gravel.",
        "Showroom delivery day! Dialed in saddle height and cleat position on the ring road loop back home.",
        "Added a Garmin Varia radar tail light and handlebar beam—pre-dawn highway visibility is night-and-day better.",
        "Tested the new waterproof cycling panniers and boots through two stream crossings; kit stayed bone dry.",
        "Golden hour peloton lineup after clearing the highest climb of our winter century ride.",
        "Quick wash, hot-waxed chain, and frame ceramic spray after 650 km across three states this weekend."
    )

    private val postImageUris = listOf(
        "rc://post_nandi",
        "rc://post_tamhini",
        "rc://post_bicycle_trail",
        "rc://post_spiti",
        "rc://post_track",
        "rc://post_atal",
        "rc://post_classic",
        "rc://post_vstrom",
        "rc://post_sambhar",
        "rc://ride_chikmagalur",
        "rc://ride_coorg",
        "rc://ride_kolli",
        "rc://veh_him1",
        "rc://veh_tiger900",
        "rc://veh_bicycle_trek",
        "rc://veh_zx4r",
        "rc://veh_scrambler",
        "rc://gear_helmet_carbon",
        "rc://gar_highlander",
        "rc://gar_bicycle_studio"
    )

    private val commentTexts = listOf(
        "Clean shot! How were the road conditions after the last toll?",
        "That morning light hits different—count me in for the next run.",
        "What tyre pressure did you run on that stretch?",
        "Setup looks super tidy! Which store did you pick those up from?",
        "Respect the early 5:30 AM discipline. Safe miles!",
        "Adding this route pin to our club's December ride calendar."
    )

    private val groupIds = listOf("g1", "g2", "g3", "g4", "g5", "g6", null)

    /** 85 additional feed posts (p11..p95), making MockData.feedPosts total = 100 */
    val extraFeedPosts: List<FeedPost> = (11..95).map { num ->
        val idx = num - 11
        val authorNum = ((idx * 3) % 100) + 1 // spreads across u1..u100
        val groupId = groupIds[idx % groupIds.size]
        val location = postLocations[(idx * 5) % postLocations.size]
        val caption = postCaptions[idx % postCaptions.size]
        val imageUrl = postImageUris[(idx * 7) % postImageUris.size]
        val createdAt = when {
            idx < 10 -> "${5 + idx}d ago"
            idx < 35 -> "${1 + (idx - 10) / 5}w ago"
            else -> "${2 + (idx - 35) / 10}m ago"
        }
        val comments = if (idx % 3 == 0) {
            val commenterA = ((authorNum + 7) % 100) + 1
            val commenterB = ((authorNum + 23) % 100) + 1
            listOf(
                PostComment(
                    id = "pc_exp_${num}_1",
                    userId = "u$commenterA",
                    text = commentTexts[idx % commentTexts.size],
                    timestamp = "2h ago"
                ),
                PostComment(
                    id = "pc_exp_${num}_2",
                    userId = "u$commenterB",
                    text = commentTexts[(idx + 2) % commentTexts.size],
                    timestamp = "1h ago"
                )
            )
        } else {
            emptyList()
        }
        FeedPost(
            id = "p$num",
            userId = "u$authorNum",
            groupId = groupId,
            caption = caption,
            location = location,
            imageUrl = imageUrl,
            createdAt = createdAt,
            likesCount = 18 + (idx * 13) % 190,
            isLiked = idx % 7 == 0,
            isSaved = idx % 11 == 0,
            comments = comments
        )
    }
}
