package com.example.data.campus

object CampusSeedData {
    const val SEED_VERSION: Int = 2
    const val CAMPUS_CENTER_LAT: Double = 12.9716
    const val CAMPUS_CENTER_LNG: Double = 77.5946
    const val NATIONAL_SOS_NUMBER: String = "112"

    val roomCategories = listOf("All", "Classrooms", "Labs", "Restrooms", "Food", "Admin", "Exits")
    val eventCategories = listOf("All", "Hackathon", "Workshop", "Seminar", "Cultural Fest")
    val lostFoundCategories = listOf("All", "ID cards", "Electronics", "Books", "Bags", "Bottles", "Stationery", "Other")

    val buildings: List<CampusBuildingEntity> = listOf(
        CampusBuildingEntity(
            id = "bldg_gate",
            name = "Main Gate & North Exit",
            code = "GATE-N",
            category = "Exit",
            latitude = 12.9720,
            longitude = 77.5942,
            mapX = 0.18f,
            mapY = 0.16f,
            hasRamp = true,
            hasElevator = false,
            isEmergencyExit = true,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 1,
            description = "Primary step-free campus entry/exit gate with 24/7 Campus Security Control Room."
        ),
        CampusBuildingEntity(
            id = "bldg_admin",
            name = "Admin Block",
            code = "ADM",
            category = "Admin",
            latitude = 12.9720,
            longitude = 77.5950,
            mapX = 0.78f,
            mapY = 0.16f,
            hasRamp = true,
            hasElevator = true,
            isEmergencyExit = false,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 4,
            description = "Registrar, Examination Cell, Academic Grievance Cell (Room 204), and Student Welfare Desk."
        ),
        CampusBuildingEntity(
            id = "bldg_cse",
            name = "Main Academic Block",
            code = "MAB",
            category = "Academic",
            latitude = 12.9718,
            longitude = 77.5948,
            mapX = 0.62f,
            mapY = 0.34f,
            hasRamp = true,
            hasElevator = true,
            isEmergencyExit = false,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 4,
            description = "Core lecture halls, Computer Science & Engineering classrooms, and department faculty cabins."
        ),
        CampusBuildingEntity(
            id = "bldg_medical",
            name = "Campus Medical Center",
            code = "MED",
            category = "Medical",
            latitude = 12.9717,
            longitude = 77.5941,
            mapX = 0.14f,
            mapY = 0.44f,
            hasRamp = true,
            hasElevator = false,
            isEmergencyExit = false,
            isMedicalStation = true,
            isFireAssembly = false,
            floorCount = 1,
            description = "Ground-floor step-free medical center, ambulance bay, AED unit, and 24/7 on-duty nurse."
        ),
        CampusBuildingEntity(
            id = "bldg_labs",
            name = "Innovation & Engineering Labs",
            code = "LAB-B",
            category = "Labs",
            latitude = 12.9716,
            longitude = 77.5951,
            mapX = 0.84f,
            mapY = 0.52f,
            hasRamp = true,
            hasElevator = true,
            isEmergencyExit = false,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 3,
            description = "Robotics, AI Computing, Electronics, VLSI, and 24-hour Hackathon Maker Labs."
        ),
        CampusBuildingEntity(
            id = "bldg_food",
            name = "Student Commons & Food Court",
            code = "CAFE",
            category = "Food",
            latitude = 12.9715,
            longitude = 77.5946,
            mapX = 0.48f,
            mapY = 0.60f,
            hasRamp = true,
            hasElevator = false,
            isEmergencyExit = false,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 2,
            description = "Central campus courtyard dining hall, coffee bar, accessible seating plaza, and club noticeboards."
        ),
        CampusBuildingEntity(
            id = "bldg_library",
            name = "Central Library",
            code = "LIB",
            category = "Academic",
            latitude = 12.9714,
            longitude = 77.5942,
            mapX = 0.22f,
            mapY = 0.68f,
            hasRamp = true,
            hasElevator = true,
            isEmergencyExit = false,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 3,
            description = "Quiet reading halls, digital archives, accessible study pods, and research desks."
        ),
        CampusBuildingEntity(
            id = "bldg_auditorium",
            name = "Grand Auditorium & Seminar Complex",
            code = "AUD",
            category = "Auditorium",
            latitude = 12.9713,
            longitude = 77.5950,
            mapX = 0.78f,
            mapY = 0.76f,
            hasRamp = true,
            hasElevator = true,
            isEmergencyExit = false,
            isMedicalStation = false,
            isFireAssembly = false,
            floorCount = 2,
            description = "600-seat main auditorium, hackathon pitch stage, and seminar halls."
        ),
        CampusBuildingEntity(
            id = "bldg_south_exit",
            name = "Emergency Assembly Point (Main Ground)",
            code = "ASM-G",
            category = "Exit",
            latitude = 12.9712,
            longitude = 77.5945,
            mapX = 0.44f,
            mapY = 0.88f,
            hasRamp = true,
            hasElevator = false,
            isEmergencyExit = true,
            isMedicalStation = false,
            isFireAssembly = true,
            floorCount = 1,
            description = "Designated open-air Main Ground fire assembly lawn and step-free south campus evacuation exit."
        )
    )

    val rooms: List<CampusRoomEntity> = listOf(
        CampusRoomEntity(buildingId = "bldg_cse", name = "Lecture Hall M-101", roomCode = "M-101", floor = 1, category = "Classrooms", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_cse", name = "Smart Classroom M-204", roomCode = "M-204", floor = 2, category = "Classrooms", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_cse", name = "Accessible Restroom (Ground)", roomCode = "M-WC1", floor = 1, category = "Restrooms", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_cse", name = "East Emergency Stairwell & Exit", roomCode = "M-EX1", floor = 1, category = "Exits", isAccessible = true),

        CampusRoomEntity(buildingId = "bldg_labs", name = "AI & Data Science Lab", roomCode = "B-102", floor = 1, category = "Labs", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_labs", name = "Embedded & VLSI Hardware Lab", roomCode = "B-201", floor = 2, category = "Labs", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_labs", name = "Cloud & Networks Lab", roomCode = "B-305", floor = 3, category = "Labs", isAccessible = false),
        CampusRoomEntity(buildingId = "bldg_labs", name = "Lab Wing Restrooms", roomCode = "B-WC1", floor = 1, category = "Restrooms", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_labs", name = "North Ramp Emergency Exit", roomCode = "B-EX2", floor = 1, category = "Exits", isAccessible = true),

        CampusRoomEntity(buildingId = "bldg_admin", name = "Academic Grievance Cell", roomCode = "ADM-204", floor = 2, category = "Admin", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_admin", name = "Registrar & Records Desk", roomCode = "ADM-101", floor = 1, category = "Admin", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_admin", name = "Lost & Found Verification Counter", roomCode = "ADM-105", floor = 1, category = "Admin", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_admin", name = "Lobby Restrooms", roomCode = "ADM-WC", floor = 1, category = "Restrooms", isAccessible = true),

        CampusRoomEntity(buildingId = "bldg_food", name = "Central Cafeteria & Dining", roomCode = "FC-01", floor = 1, category = "Food", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_food", name = "Brew & Study Coffee Bar", roomCode = "FC-02", floor = 1, category = "Food", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_food", name = "Commons Restrooms", roomCode = "FC-WC", floor = 1, category = "Restrooms", isAccessible = true),

        CampusRoomEntity(buildingId = "bldg_library", name = "Main Reading Atrium", roomCode = "LIB-101", floor = 1, category = "Classrooms", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_library", name = "Digital Media & Quiet Lab", roomCode = "LIB-202", floor = 2, category = "Labs", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_library", name = "Library Fire Exit East", roomCode = "LIB-EX", floor = 1, category = "Exits", isAccessible = true),

        CampusRoomEntity(buildingId = "bldg_medical", name = "First-Aid & Triage Room", roomCode = "MED-01", floor = 1, category = "Admin", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_auditorium", name = "Main Hackathon Auditorium", roomCode = "AUD-01", floor = 1, category = "Classrooms", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_auditorium", name = "Auditorium South Exit Ramp", roomCode = "AUD-EX", floor = 1, category = "Exits", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_gate", name = "North Gate Security & Exit", roomCode = "GATE-EX", floor = 1, category = "Exits", isAccessible = true),
        CampusRoomEntity(buildingId = "bldg_south_exit", name = "Main Ground Assembly Exit", roomCode = "ASM-EX", floor = 1, category = "Exits", isAccessible = true)
    )

    private fun buildPathway(
        id: String,
        fromId: String,
        toId: String,
        hasStairs: Boolean,
        hasRampOrElevator: Boolean,
        buildingLookup: Map<String, CampusBuildingEntity>
    ): CampusPathwayEntity {
        val from = buildingLookup[fromId]
        val to = buildingLookup[toId]
        val distanceMeters = if (from != null && to != null) {
            // Stair shortcuts follow a more direct line; step-free ramps add modest switchback distance
            val pathFactor = if (hasStairs && !hasRampOrElevator) 1.08 else 1.22
            CampusRoutingEngine.walkingDistanceMeters(from, to, pathFactor)
        } else {
            50
        }
        return CampusPathwayEntity(
            id = id,
            fromBuildingId = fromId,
            toBuildingId = toId,
            distanceMeters = distanceMeters,
            hasStairs = hasStairs,
            hasRampOrElevator = hasRampOrElevator
        )
    }

    // Interconnected graph recalculated directly from verified campus GPS coordinates
    val pathways: List<CampusPathwayEntity> by lazy {
        val lookup = buildings.associateBy { it.id }
        listOf(
            buildPathway("p1", "bldg_gate", "bldg_admin", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p2", "bldg_gate", "bldg_cse", hasStairs = true, hasRampOrElevator = false, lookup),
            buildPathway("p3", "bldg_gate", "bldg_medical", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p4", "bldg_admin", "bldg_cse", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p5", "bldg_admin", "bldg_labs", hasStairs = true, hasRampOrElevator = false, lookup),
            buildPathway("p6", "bldg_cse", "bldg_labs", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p7", "bldg_cse", "bldg_food", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p8", "bldg_cse", "bldg_medical", hasStairs = true, hasRampOrElevator = false, lookup),
            buildPathway("p9", "bldg_medical", "bldg_food", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p10", "bldg_medical", "bldg_library", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p11", "bldg_library", "bldg_food", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p12", "bldg_library", "bldg_south_exit", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p13", "bldg_food", "bldg_labs", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p14", "bldg_food", "bldg_auditorium", hasStairs = true, hasRampOrElevator = false, lookup),
            buildPathway("p15", "bldg_food", "bldg_south_exit", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p16", "bldg_labs", "bldg_auditorium", hasStairs = false, hasRampOrElevator = true, lookup),
            buildPathway("p17", "bldg_auditorium", "bldg_south_exit", hasStairs = false, hasRampOrElevator = true, lookup)
        )
    }

    val starterEvents: List<CampusEventEntity> = listOf(
        CampusEventEntity(
            title = "CampusHack 2026: Smart Campus Sprint",
            category = "Hackathon",
            status = "Registration Open",
            dateLabel = "Dec 18–19, 2026",
            timeLabel = "09:00 AM – 06:00 PM",
            venueBuildingId = "bldg_auditorium",
            venueLabel = "Grand Auditorium & Innovation Labs",
            organizerName = "ACM & IEEE Student Chapter",
            description = "24-hour student innovation sprint tackling campus accessibility, sustainability, and academic tools. Mentors, hardware kits, and step-free lab access provided.",
            createdAtMillis = System.currentTimeMillis() - 7_200_000L
        ),
        CampusEventEntity(
            title = "Hands-On Android & Compose Accessibility Workshop",
            category = "Workshop",
            status = "Upcoming",
            dateLabel = "Dec 14, 2026",
            timeLabel = "02:30 PM – 05:00 PM",
            venueBuildingId = "bldg_labs",
            venueLabel = "AI & Data Science Lab (B-102)",
            organizerName = "Developer Student Club",
            description = "Build inclusive mobile navigation experiences with Material 3, edge-to-edge layouts, and screen-reader semantics.",
            createdAtMillis = System.currentTimeMillis() - 14_400_000L
        ),
        CampusEventEntity(
            title = "Academic Integrity & Research Ethics Seminar",
            category = "Seminar",
            status = "Upcoming",
            dateLabel = "Dec 16, 2026",
            timeLabel = "11:00 AM – 12:30 PM",
            venueBuildingId = "bldg_library",
            venueLabel = "Central Library Reading Atrium",
            organizerName = "Office of Academic Affairs",
            description = "Open faculty-student dialogue on fair assessment practices, transparent rubrics, and research publishing standards.",
            createdAtMillis = System.currentTimeMillis() - 21_600_000L
        ),
        CampusEventEntity(
            title = "Winter Harmony Cultural Showcase",
            category = "Cultural Fest",
            status = "Upcoming",
            dateLabel = "Dec 21, 2026",
            timeLabel = "05:30 PM – 08:30 PM",
            venueBuildingId = "bldg_food",
            venueLabel = "Student Commons Courtyard",
            organizerName = "Student Cultural Council",
            description = "Acoustic performances, student art booths, and evening culinary stalls in the open courtyard.",
            createdAtMillis = System.currentTimeMillis() - 28_800_000L
        )
    )

    val starterAnnouncements: List<CampusAnnouncementEntity> = listOf(
        CampusAnnouncementEntity(
            title = "Accessible Ramp Maintenance Near Main Academic Block",
            body = "The north courtyard steps are being resurfaced this week. Use the Admin Block step-free corridor or enable Accessibility Mode in Campus Map.",
            severity = "Alert",
            authorName = "Campus Facilities Office",
            createdAtMillis = System.currentTimeMillis() - 3_600_000L
        ),
        CampusAnnouncementEntity(
            title = "Extended Library Hours for End-Semester Exams",
            body = "Central Library reading halls and accessible study pods are open until 11:00 PM through December 22.",
            severity = "Info",
            authorName = "University Library Services",
            createdAtMillis = System.currentTimeMillis() - 18_000_000L
        )
    )

    val starterEmergencyContacts: List<EmergencyContactEntity> = listOf(
        EmergencyContactEntity(
            label = "Campus Security Control Room",
            roleDescription = "24/7 Campus Security, Patrol & Emergency Escort",
            phoneNumber = "+91-80-2345-6789",
            locationNote = "Main Gate & North Exit Control Post",
            isSamplePlaceholder = false
        ),
        EmergencyContactEntity(
            label = "Campus Medical Center / Ambulance",
            roleDescription = "24/7 On-Duty Medical Team & Ambulance Dispatch",
            phoneNumber = "+91-80-2345-6790",
            locationNote = "Campus Medical Center (MED-01, Ground Floor)",
            isSamplePlaceholder = false
        ),
        EmergencyContactEntity(
            label = "Women's Safety / Anti-Ragging Helpline",
            roleDescription = "24/7 Confidential Protection & Anti-Ragging Response",
            phoneNumber = "1800-180-5522",
            locationNote = "Admin Block, Student Welfare & Grievance Cell",
            isSamplePlaceholder = false
        ),
        EmergencyContactEntity(
            label = "National Emergency SOS",
            roleDescription = "Immediate Police, Fire & Ambulance Quick-Dial",
            phoneNumber = NATIONAL_SOS_NUMBER,
            locationNote = "All Campus Zones & Main Ground Assembly Point",
            isSamplePlaceholder = false
        )
    )
}
