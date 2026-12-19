package com.example.data

/**
 * 10 Major Survival Horror Episodes for NIGHTMARE PARTY: BLACKWOOD COAST (USA Campaign).
 * Mapped to levelNumber 18..27 (with episodeNumber 1..10) so all original Chapters 1..17 remain
 * completely intact alongside the new 10-episode US survival horror campaign.
 */
object MasterEpisodesCatalog {

    val episodes: List<LevelConfig> = listOf(
        // =========================================================================
        // EPISODE 1: MICHAEL MYERS — THE SILENT STALKER
        // =========================================================================
        LevelConfig(
            levelNumber = 18,
            episodeNumber = 1,
            nextEpisodeNumber = 2,
            title = "EPISODE 1: THE SILENT STALKER",
            subtitle = "Blackwood Suburban Night • Watch & Stalk",
            locationBanner = "ELM RIDGE • BLACKWOOD SUBURBS, USA",
            theme = CorridorTheme.SUBURBAN_HADDONFIELD,
            primaryKiller = KillerType.HOLLOW_MASK,
            killers = listOf(KillerType.HOLLOW_MASK),
            objectiveItemName = "PORCH KEY",
            difficultyLabel = "EP. 1 • 2 FLOORS",
            briefing = "A pale-masked figure stands beneath the suburban porch lights. The Pale Shape freezes and watches from afar—until you turn your back. Collect 4 Porch Keys across both floors and unbolt the front storm gate.",
            endingSummary = "You slammed the iron porch gate shut as The Pale Shape vanished back behind the autumn hedges.",
            nextEpisodeTeaser = "NEXT — EPISODE 2: Deep pine mist rolls off Blackwood Lake... and heavy footsteps echo outside Camp Cabins.",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L....G#.#",
                "#L...##D#D##...L#",
                "#.#^#..#N#..#^#.#",
                "#H...L..U..L...I#",
                "#D######D######D#",
                "#L..M...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#I.H#",
                "#...L.......L...#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("1F FOYER & LIVING ROOM", 1, 7, 1, 4),
                RoomZone("1F KITCHEN WING", 8, 15, 1, 4),
                RoomZone("1F STAIRWELL HALL", 1, 15, 5, 7),
                RoomZone("1F PORCH & FRONT YARD", 1, 15, 8, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep1_1",
                    chapterNumber = 18,
                    title = "Babysitter's Torn Note",
                    location = "1F Stairwell Hall",
                    body = "He stood across the street under the lamppost for twenty minutes without moving a muscle. When the porch bulb flickered back on, he was already inside the hallway."
                ),
                LoreDocument(
                    id = "doc_ep1_2",
                    chapterNumber = 18,
                    title = "Suburban Patrol Dispatch",
                    location = "2F Master Bedroom",
                    body = "Officer Brackett reporting break-in on Lampkin Lane. Lock interior bedroom doors and hide inside wardrobes if breathing stops right outside."
                )
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = 0,
                    label = "1F SUBURBAN HOUSE",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L....G#.#",
                        "#L...##D#D##...L#",
                        "#.#^#..#N#..#^#.#",
                        "#H...L..U..L...I#",
                        "#D######D######D#",
                        "#L..M...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..C#...E...#I.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F FOYER & LIVING ROOM", 1, 7, 1, 4),
                        RoomZone("1F KITCHEN WING", 8, 15, 1, 4),
                        RoomZone("1F STAIRWELL HALL", 1, 15, 5, 7),
                        RoomZone("1F PORCH & FRONT YARD", 1, 15, 8, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 1,
                    label = "2F BEDROOM & ATTIC",
                    baseY = 3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..C#H.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..U..L..M.C#.#",
                        "#L...##D#D##...L#",
                        "#.#v#..###..#v#.#",
                        "#H...L.....L...U#",
                        "#D######D######D#",
                        "#L..I...L...C..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..M#...N...#..H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("2F NURSERY", 1, 7, 1, 4),
                        RoomZone("2F MASTER BEDROOM", 8, 15, 1, 4),
                        RoomZone("2F LANDING", 1, 15, 5, 8),
                        RoomZone("2F ATTIC STORAGE", 1, 15, 9, 11)
                    )
                )
            )
        ),

        // =========================================================================
        // EPISODE 2: JASON VOORHEES — SUDDEN AMBUSH
        // =========================================================================
        LevelConfig(
            levelNumber = 19,
            episodeNumber = 2,
            nextEpisodeNumber = 3,
            title = "EPISODE 2: SUDDEN AMBUSH",
            subtitle = "Blackwood Summer Camp • Pine Storm",
            locationBanner = "CAMP CRYSTAL COVE • BLACKWOOD LAKE, USA",
            theme = CorridorTheme.LAKESIDE_CAMP,
            primaryKiller = KillerType.JASON_VOORHEES,
            killers = listOf(KillerType.JASON_VOORHEES),
            objectiveItemName = "CABIN IGNITION KEY",
            difficultyLabel = "EP. 2 • CAMP STORM",
            briefing = "Thunder cracks across Blackwood Lake. Lake Reaper cuts cabin floodlights and erupts from the fog in sudden explosive bursts. Recover 4 Cabin Ignition Keys and reach the lake dock gate.",
            endingSummary = "You kicked open the boathouse gate and escaped into the freezing rain as lightning lit Lake Reaper's mask behind the pines.",
            nextEpisodeTeaser = "NEXT — EPISODE 3: Your eyelids feel impossibly heavy... somewhere inside an abandoned high school, steel claws scrape a furnace pipe.",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#.#.#..#N#..#.#.#",
                "#H...L..I..L...U#",
                "#D######D######D#",
                "#L..I...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..M#...E...#I.H#",
                "#...L..C....L..N#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("COUNSELOR CABIN A", 1, 7, 1, 4),
                RoomZone("MESS HALL", 8, 15, 1, 4),
                RoomZone("MISTY PINE TRAIL", 1, 15, 5, 8),
                RoomZone("BOATHOUSE PIER", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep2_1",
                    chapterNumber = 19,
                    title = "Camp Counselor Incident Log",
                    location = "Misty Pine Trail",
                    body = "He never runs until the floodlights blow out. When the rain turns pitch-black and breathing slows to a rattle, sprint into a cabin and lock the bolt."
                ),
                LoreDocument(
                    id = "doc_ep2_2",
                    chapterNumber = 19,
                    title = "Drowned Dock Warning",
                    location = "Boathouse Pier",
                    body = "All four spare ignition keys were scattered across Cabins A through D after last summer's blackout."
                )
            )
        ),

        // =========================================================================
        // EPISODE 3: FREDDY KRUEGER — SLOW PURSUIT
        // =========================================================================
        LevelConfig(
            levelNumber = 20,
            episodeNumber = 3,
            nextEpisodeNumber = 4,
            title = "EPISODE 3: SLOW PURSUIT",
            subtitle = "Abandoned School & Boiler Tunnel • Nightmare Shifts",
            locationBanner = "ELM ST. HIGH & BOILER B1 • USA",
            theme = CorridorTheme.NIGHTMARE_BOILER_SCHOOL,
            primaryKiller = KillerType.FURNACE_CLAW,
            killers = listOf(KillerType.FURNACE_CLAW),
            objectiveItemName = "DREAM SEAL",
            difficultyLabel = "EP. 3 • 2 FLOORS",
            briefing = "Fluorescent hallways bleed crimson and violet as Cinder Claw stalks closer with unhurried dread. Survive hallucination whispers and boiler-room ambushes across 2 floors to shatter the nightmare seal.",
            endingSummary = "The boiler furnace roared shut behind you, snapping you awake on the cracked linoleum stairs.",
            nextEpisodeTeaser = "NEXT — EPISODE 4: Plastic laughter echoes from the dark shelves of Good Guys Toy Warehouse...",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L....G#.#",
                "#L...##D#D##...L#",
                "#.#^#..#N#..#^#.#",
                "#H...L..U..L...I#",
                "#D######D######D#",
                "#L..C...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..M#...E...#I.H#",
                "#...L.......L...#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("1F DETENTION HALL", 1, 7, 1, 4),
                RoomZone("1F SCIENCE LAB", 8, 15, 1, 4),
                RoomZone("1F LOCKER CORRIDOR", 1, 15, 5, 8),
                RoomZone("1F COURTYARD EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep3_1",
                    chapterNumber = 20,
                    title = "Night Janitor Sleep Journal",
                    location = "1F Locker Corridor",
                    body = "When the walls pulse blood-red and violet strobe smoke fills the school corridor, those footsteps behind you aren't always real—watch your dread meter."
                ),
                LoreDocument(
                    id = "doc_ep3_2",
                    chapterNumber = 20,
                    title = "Boiler Room Valve Diagram",
                    location = "B1 Boiler Tunnel",
                    body = "Four tarnished Dream Seals keep the basement furnace pressurized. Stay awake and stun him with a flare if cornered beside the pipes."
                )
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = 0,
                    label = "1F ABANDONED SCHOOL",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L....G#.#",
                        "#L...##D#D##...L#",
                        "#.#^#..#N#..#^#.#",
                        "#H...L..U..L...I#",
                        "#D######D######D#",
                        "#L..C...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..M#...E...#I.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F DETENTION HALL", 1, 7, 1, 4),
                        RoomZone("1F SCIENCE LAB", 8, 15, 1, 4),
                        RoomZone("1F LOCKER CORRIDOR", 1, 15, 5, 8),
                        RoomZone("1F COURTYARD EXIT", 1, 15, 9, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 1,
                    label = "2F BOILER LOFT",
                    baseY = 3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..M#H.L...C#",
                        "#.#.###D#D###.#.#",
                        "#.#..U..L..I.C#.#",
                        "#L...##D#D##...L#",
                        "#.#v#..###..#v#.#",
                        "#H...L.....L...U#",
                        "#D######D######D#",
                        "#L..C...L...M..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..M#...N...#..H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("STEAM DUCT A", 1, 7, 1, 4),
                        RoomZone("FURNACE CATWALK", 8, 15, 1, 4),
                        RoomZone("UPPER VALVES", 1, 15, 5, 8),
                        RoomZone("SEAL VAULT", 1, 15, 9, 11)
                    )
                )
            )
        ),

        // =========================================================================
        // EPISODE 4: CHUCKY — UNEXPECTED APPEARANCE
        // =========================================================================
        LevelConfig(
            levelNumber = 21,
            episodeNumber = 4,
            nextEpisodeNumber = 5,
            title = "EPISODE 4: UNEXPECTED APPEARANCE",
            subtitle = "Toy Store & Home • Ankle-Height Ambushes",
            locationBanner = "PLAY PAL TOYS & BARCLAY HOME • CHICAGO, USA",
            theme = CorridorTheme.TOY_STORE_HOUSE,
            primaryKiller = KillerType.STITCHED_DOLL,
            killers = listOf(KillerType.STITCHED_DOLL),
            objectiveItemName = "VOODOO BOX KEY",
            difficultyLabel = "EP. 4 • DOLL AMBUSH",
            briefing = "Check beneath shelves and behind beds! Stitched Poppet is small, viciously fast, and springs from unexpected blind corners the instant you look away. Grab 4 Box Keys to escape the locked apartment.",
            endingSummary = "You tossed a lit flare behind the toy display and bolted through the service door while stitched footsteps screeched inside.",
            nextEpisodeTeaser = "NEXT — EPISODE 5: A sputtering two-stroke chainsaw echoes down the neon strip of a Texas highway motel...",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#.#.#..#N#..#.#.#",
                "#H...L..U..L...I#",
                "#D######D######D#",
                "#L..I...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#I.H#",
                "#...L..M....L..N#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("TOY AISLE 1", 1, 7, 1, 4),
                RoomZone("PLUSH DISPLAY", 8, 15, 1, 4),
                RoomZone("KIDS BEDROOM", 1, 15, 5, 8),
                RoomZone("FRONT HALL EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep4_1",
                    chapterNumber = 21,
                    title = "Store Clerk Warranty Card",
                    location = "Toys & Display Hall",
                    body = "Batteries weren't even inside the box, yet the Good Guy doll ran across the shelf beneath eye level whenever I turned around."
                ),
                LoreDocument(
                    id = "doc_ep4_2",
                    chapterNumber = 21,
                    title = "Apartment Spare Bolt Note",
                    location = "Front Hall Exit",
                    body = "Keep low-level furniture in your flashlight beam when rounding tight corners—he loves crouching near beds and display tables."
                )
            )
        ),

        // =========================================================================
        // EPISODE 5: LEATHERFACE — DOOR BREAK ATTACK
        // =========================================================================
        LevelConfig(
            levelNumber = 22,
            episodeNumber = 5,
            nextEpisodeNumber = 6,
            title = "EPISODE 5: DOOR BREAK ATTACK",
            subtitle = "Texas Highway Motel • Alternate Escape Corridors",
            locationBanner = "LONE STAR MOTEL • ROUTE 17, USA",
            theme = CorridorTheme.SILENT_NIGHT_MOTEL,
            primaryKiller = KillerType.LEATHERFACE,
            killers = listOf(KillerType.LEATHERFACE),
            objectiveItemName = "MOTEL MASTER KEY",
            difficultyLabel = "EP. 5 • DOOR SIEGE",
            briefing = "Butcher Saw's roaring chainsaw tears straight through locked motel doors! Listen for heavy door-knocks, watch wood crack under pressure, and slip through parallel side corridors while he breaches.",
            endingSummary = "Splinters exploded across Room 9 as you dove out through the alternate alley corridor and bolted the roadside fence.",
            nextEpisodeTeaser = "NEXT — EPISODE 6: Unholy whispers hiss over the hospital CCTV intercom... an apparition watches from 2F.",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#D#.#..#N#..#.#D#",
                "#H...L..I..L...U#",
                "#D######D######D#",
                "#L..I...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#I.H#",
                "#...L..M....L..N#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("MOTEL OFFICE", 1, 7, 1, 4),
                RoomZone("ROOM 4 & 5", 8, 15, 1, 4),
                RoomZone("PARALLEL SERVICE ALLEY", 1, 15, 5, 8),
                RoomZone("HIGHWAY COURTYARD", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep5_1",
                    chapterNumber = 22,
                    title = "Motel Night Manager Log",
                    location = "Service Corridor",
                    body = "Barricading Room 6 buys only precious seconds against a gas chainsaw. Always keep the parallel east and west side doors unlocked as an escape loop!"
                ),
                LoreDocument(
                    id = "doc_ep5_2",
                    chapterNumber = 22,
                    title = "Highway Tow Receipt",
                    location = "Highway Courtyard",
                    body = "Four tarnished Master Keys unlock the steel motel courtyard gate."
                )
            )
        ),

        // =========================================================================
        // EPISODE 6: THE NUN (VALAK) — THE HAUNTED PRESENCE
        // =========================================================================
        LevelConfig(
            levelNumber = 23,
            episodeNumber = 6,
            nextEpisodeNumber = 7,
            title = "EPISODE 6: THE HAUNTED PRESENCE",
            subtitle = "Sanctuary Wing & CCTV • Apparition & Static",
            locationBanner = "ABBEY HOSPITAL ARCHIVE • BLACKWOOD, USA",
            theme = CorridorTheme.NIGHT_SHIFT_HOSPITAL,
            primaryKiller = KillerType.VALAK,
            killers = listOf(KillerType.VALAK),
            objectiveItemName = "RELIC CROSS",
            difficultyLabel = "EP. 6 • 2 FLOORS",
            briefing = "Your bodycam distorts with violet static whenever Veiled Sister draws near. Use the 1F CCTV monitor to track shifting anomalies, endure flickering bulbs, and survive her vanishing hallway apparitions.",
            endingSummary = "You sealed the 4th Relic Cross inside the lower sanctuary gate, silencing the choir of whispers across the red-strobe wing.",
            nextEpisodeTeaser = "NEXT — EPISODE 7: Heavy rain floods the curb grates in Blackwood... and a red balloon drifts out of the storm drain.",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#.#^#..#T#..#^#.#",
                "#H...L.....L...I#",
                "#D######D######D#",
                "#L..Q...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#N.H#",
                "#...L.......L...#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("1F RELIQUARY", 1, 7, 1, 4),
                RoomZone("1F ARCHIVE HALL", 8, 15, 1, 4),
                RoomZone("1F CCTV CONSOLE", 1, 15, 5, 7),
                RoomZone("1F SANCTUARY EXIT", 1, 15, 8, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep6_1",
                    chapterNumber = 23,
                    title = "Sister Irene Testimony",
                    location = "1F Sanctuary Exit",
                    body = "If she floats straight into your flashlight beam and vanishes in static, turn immediately—she re-forms down an intersecting corridor."
                ),
                LoreDocument(
                    id = "doc_ep6_2",
                    chapterNumber = 23,
                    title = "2F Confessional Seal",
                    location = "2F Choir Gallery",
                    body = "Check the CCTV monitor on 1F to verify which surgical mannequins moved on the upper balcony."
                )
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = 0,
                    label = "1F ARCHIVE & CCTV",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L..U.G#.#",
                        "#L...##D#D##...L#",
                        "#.#^#..#T#..#^#.#",
                        "#H...L.....L...I#",
                        "#D######D######D#",
                        "#L..Q...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..C#...E...#N.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F RELIQUARY", 1, 7, 1, 4),
                        RoomZone("1F ARCHIVE HALL", 8, 15, 1, 4),
                        RoomZone("1F CCTV CONSOLE", 1, 15, 5, 7),
                        RoomZone("1F SANCTUARY EXIT", 1, 15, 8, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 1,
                    label = "2F SANCTUARY WING",
                    baseY = 3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..M#H.L...I#",
                        "#.#.###D#D###.#.#",
                        "#.#..Q..L..C.U#.#",
                        "#L...##D#D##...L#",
                        "#.#v#..###..#v#.#",
                        "#H...L..Q..L...U#",
                        "#D######D######D#",
                        "#L..M...L...Q..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..C#...N...#..H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("2F VESTIBULE", 1, 7, 1, 4),
                        RoomZone("2F CHAPEL ALTAR", 8, 15, 1, 4),
                        RoomZone("2F CHOIR GALLERY", 1, 15, 5, 8),
                        RoomZone("2F NORTH ARCHIVE", 1, 15, 9, 11)
                    )
                )
            )
        ),

        // =========================================================================
        // EPISODE 7: PENNYWISE — PSYCHOLOGICAL TERROR
        // =========================================================================
        LevelConfig(
            levelNumber = 24,
            episodeNumber = 7,
            nextEpisodeNumber = 8,
            title = "EPISODE 7: PSYCHOLOGICAL TERROR",
            subtitle = "Blackwood Sewer & Flooded Street • Illusions & Whispers",
            locationBanner = "HOLLOW ST. DRAIN • BLACKWOOD, USA",
            theme = CorridorTheme.SEWER_NEIGHBORHOOD,
            primaryKiller = KillerType.RED_CLOWN,
            killers = listOf(KillerType.RED_CLOWN),
            objectiveItemName = "PAPER BOAT",
            difficultyLabel = "EP. 7 • STORM SEWER",
            briefing = "Gutter Jester weaponizes fear itself: red balloons block hallways, storm drains whisper your name, and fake footsteps lure you into dead ends. Recover 4 Paper Boats and escape the flooded cul-de-sac!",
            endingSummary = "You climbed out of the roaring storm culvert holding all 4 folded boats while crimson balloons popped beneath the grate.",
            nextEpisodeTeaser = "NEXT — EPISODE 8: Your phone starts buzzing in the dark... someone smart is tracking every door you leave ajar.",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L.W..G#.#",
                "#L...##D#D##...L#",
                "#.#.#..#B#..#.#.#",
                "#H...L..U..L...I#",
                "#D######D######D#",
                "#L..W...L..K...L#",
                "#.##.#D#.#D#.##.#",
                "#I.N#...E...#I.H#",
                "#...L..B....L..N#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("FLOODED CURB", 1, 7, 1, 4),
                RoomZone("STORM CULVERT", 8, 15, 1, 4),
                RoomZone("BALLOON GALLERY", 1, 15, 5, 8),
                RoomZone("BLACKWOOD OVERPASS", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep7_1",
                    chapterNumber = 24,
                    title = "Hollow Street Paper Boat",
                    location = "Blackwood Overpass",
                    body = "A soaked yellow raincoat was never recovered—only whispers floating up out of the rainwater grates whenever lightning struck."
                ),
                LoreDocument(
                    id = "doc_ep7_2",
                    chapterNumber = 24,
                    title = "Town Drain Map (1988)",
                    location = "Flooded Culvert",
                    body = "All four storm tunnels converge beneath the overpass. Do not linger beside open grates when voices call from below."
                )
            )
        ),

        // =========================================================================
        // EPISODE 8: GHOSTFACE — THE INTELLIGENT HUNTER
        // =========================================================================
        LevelConfig(
            levelNumber = 25,
            episodeNumber = 8,
            nextEpisodeNumber = 9,
            title = "EPISODE 8: THE INTELLIGENT HUNTER",
            subtitle = "Ridgeview Residence • Clue Tracking & Locker Sweeps",
            locationBanner = "261 TURNER LANE • RIDGEVIEW, USA",
            theme = CorridorTheme.SUBURBAN_HADDONFIELD,
            primaryKiller = KillerType.THE_SHROUD,
            killers = listOf(KillerType.THE_SHROUD),
            objectiveItemName = "CALLER TRACE KEY",
            difficultyLabel = "EP. 8 • SMART HUNTER",
            briefing = "Caller Shroud listens for ringing phones, inspects doors you left open, checks hiding closets, and circles behind barricades to flank you. Grab 4 Caller Trace Keys and outsmart his ambush.",
            endingSummary = "You unbolted the patio slider and severed the landline as Caller Shroud's hunting knife sparked against the brass frame.",
            nextEpisodeTeaser = "NEXT — EPISODE 9: Calliope music blares off-key from an abandoned carnival midway where a silent white clown waits...",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#.#.#..#N#..#.#.#",
                "#H...L..I..L...U#",
                "#D######D######D#",
                "#L..I...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#I.H#",
                "#...L..M....L..N#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("DEN & KITCHEN", 1, 7, 1, 4),
                RoomZone("GARAGE ENTRY", 8, 15, 1, 4),
                RoomZone("DARK LIVING HALL", 1, 15, 5, 8),
                RoomZone("PATIO & BACKYARD", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep8_1",
                    chapterNumber = 25,
                    title = "Caller ID Trace Log",
                    location = "Dark Living Hall",
                    body = "He's calling from inside the house. Close interior doors behind you—if you leave one swung wide open, Caller Shroud tracks the trail straight to your locker."
                ),
                LoreDocument(
                    id = "doc_ep8_2",
                    chapterNumber = 25,
                    title = "Ridgeview Survivor Checklist",
                    location = "Patio & Backyard",
                    body = "Never hide inside the exact same closet you dove into while he still had line-of-sight."
                )
            )
        ),

        // =========================================================================
        // EPISODE 9: ART THE CLOWN — THE UNPREDICTABLE KILLER
        // =========================================================================
        LevelConfig(
            levelNumber = 26,
            episodeNumber = 9,
            nextEpisodeNumber = 10,
            title = "EPISODE 9: THE UNPREDICTABLE KILLER",
            subtitle = "Abandoned American Carnival • Stairwells & Fake Retreats",
            locationBanner = "MILES COUNTY CARNIVAL • BLACKWOOD, USA",
            theme = CorridorTheme.ABANDONED_CIRCUS,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(KillerType.SAW_MIME),
            objectiveItemName = "CARNIVAL TOKEN",
            difficultyLabel = "EP. 9 • 2 FLOORS",
            briefing = "Dead-silent yet ferociously erratic. Silent Harlequin freezes on staircases tilting his head, fakes retreats only to ambush from new angles, and honks his mocking horn in total darkness across 2 funhouse tiers.",
            endingSummary = "You shattered the carnival padlock as Silent Harlequin stood silently at the top of the funhouse steps wiping his rusted hacksaw.",
            nextEpisodeTeaser = "FINALE — EPISODE 10: Every Blackwood nightmare converges inside the Underground Research Facility & Final Mansion.",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#.#^#..#N#..#^#.#",
                "#H...L.....L...I#",
                "#D######D######D#",
                "#L..C...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..M#...E...#I.H#",
                "#...L.......L...#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("1F TICKET BOOTH", 1, 7, 1, 4),
                RoomZone("1F PRIZE ARCADE", 8, 15, 1, 4),
                RoomZone("1F MIRROR STAIRWELL", 1, 15, 5, 8),
                RoomZone("1F CARNIVAL EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep9_1",
                    chapterNumber = 26,
                    title = "Carnival Night Guard Tape",
                    location = "1F Mirror Stairwell",
                    body = "He never screams—not even while swinging a hacksaw. Watch when he pretends to back away down a hall; he loops straight back toward the stairs."
                ),
                LoreDocument(
                    id = "doc_ep9_2",
                    chapterNumber = 26,
                    title = "Funhouse Master Key Notice",
                    location = "2F Catwalk Gallery",
                    body = "Four brass Carnival Tokens override the rusted turnstile lock on 1F."
                )
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = 0,
                    label = "1F MIDWAY & BIG TOP",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L..U.G#.#",
                        "#L...##D#D##...L#",
                        "#.#^#..#N#..#^#.#",
                        "#H...L.....L...I#",
                        "#D######D######D#",
                        "#L..C...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..M#...E...#I.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F TICKET BOOTH", 1, 7, 1, 4),
                        RoomZone("1F PRIZE ARCADE", 8, 15, 1, 4),
                        RoomZone("1F MIRROR STAIRWELL", 1, 15, 5, 8),
                        RoomZone("1F CARNIVAL EXIT", 1, 15, 9, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 1,
                    label = "2F FUNHOUSE CATWALK",
                    baseY = 3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..C#H.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..U..L..I.C#.#",
                        "#L...##D#D##...L#",
                        "#.#v#..###..#v#.#",
                        "#H...L.....L...U#",
                        "#D######D######D#",
                        "#L..M...L...C..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..M#...N...#..H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("2F CLOWN GALLERY", 1, 7, 1, 4),
                        RoomZone("2F RIGGING LOFT", 8, 15, 1, 4),
                        RoomZone("2F CATWALK", 1, 15, 5, 8),
                        RoomZone("2F PRIZE VAULT", 1, 15, 9, 11)
                    )
                )
            )
        ),

        // =========================================================================
        // EPISODE 10: BLACKWOOD NIGHTMARE — FINAL MULTI-KILLER CONVERGENCE
        // =========================================================================
        LevelConfig(
            levelNumber = 27,
            episodeNumber = 10,
            nextEpisodeNumber = null,
            title = "EPISODE 10: BLACKWOOD NIGHTMARE",
            subtitle = "Research Facility & Final Mansion • Coordinated Siege",
            locationBanner = "SECTOR ZERO • BLACKWOOD COAST, USA",
            theme = CorridorTheme.BLACKWOOD_FACILITY_MANSION,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(
                KillerType.SAW_MIME,
                KillerType.HOLLOW_MASK,
                KillerType.THE_SHROUD,
                KillerType.VALAK,
                KillerType.FURNACE_CLAW
            ),
            objectiveItemName = "CONTAINMENT KEY",
            difficultyLabel = "EP. 10 • FINALE",
            briefing = "The final confrontation. Silent Harlequin, The Pale Shape, Caller Shroud, Veiled Sister, and Cinder Claw coordinate across two connected floors of the Blackwood Underground Facility and Estate Mansion. Secure 5 Containment Keys and break out before dawn!",
            endingSummary = "CAMPAIGN COMPLETE! You survived all 10 American Horror Episodes and exposed Blackwood's deepest secrets to dawn's light.",
            nextEpisodeTeaser = "ALL 10 EPISODES CLEARED — Try Custom Nightmare (1–5 Killers) or Nightmare Mode for ultimate replayability!",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..U.G#.#",
                "#L...##D#D##...L#",
                "#.#v#..#T#..#v#.#",
                "#H...L..N..L...I#",
                "#D######D######D#",
                "#L..C...L..K...L#",
                "#.##.#D#.#D#.##.#",
                "#K.M#...E...#I.H#",
                "#...L..K....L...#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("1F MANSION FOYER", 1, 7, 1, 4),
                RoomZone("1F CONTAINMENT LOCK", 8, 15, 1, 4),
                RoomZone("1F SURVEILLANCE DESK", 1, 15, 5, 8),
                RoomZone("1F FINAL EXTRACTION GATE", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ep10_1",
                    chapterNumber = 27,
                    title = "Project Blackwood Oversight File",
                    location = "1F Surveillance Desk",
                    body = "Subject entities from Blackwood, Ridgeview, and Miles County were contained beneath the coastal estate until tonight's blackout."
                ),
                LoreDocument(
                    id = "doc_ep10_2",
                    chapterNumber = 27,
                    title = "Final Extraction Protocol",
                    location = "B1 Research Lab",
                    body = "Do not let two hunters corner you in one corridor. Use flare bolts, side doors, and staircases to break their formation while collecting all 5 Containment Keys."
                ),
                LoreDocument(
                    id = "doc_ep10_3",
                    chapterNumber = 27,
                    title = "Vance Bodycam Final Upload",
                    location = "B1 Reactor Vault",
                    body = "Transmission synced to Coast Guard frequency. Survive the final mansion extraction and the truth goes live at sunrise."
                )
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = 0,
                    label = "1F FINAL MANSION",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L..U.G#.#",
                        "#L...##D#D##...L#",
                        "#.#v#..#T#..#v#.#",
                        "#H...L..N..L...I#",
                        "#D######D######D#",
                        "#L..C...L..K...L#",
                        "#.##.#D#.#D#.##.#",
                        "#K.M#...E...#I.H#",
                        "#...L..K....L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F MANSION FOYER", 1, 7, 1, 4),
                        RoomZone("1F CONTAINMENT LOCK", 8, 15, 1, 4),
                        RoomZone("1F SURVEILLANCE DESK", 1, 15, 5, 8),
                        RoomZone("1F FINAL EXTRACTION GATE", 1, 15, 9, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = -1,
                    label = "B1 RESEARCH FACILITY",
                    baseY = -3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..M#H.L...I#",
                        "#.#.###D#D###.#.#",
                        "#.#..U..L..C.C#.#",
                        "#L...##D#D##...L#",
                        "#.#^#..###..#^#.#",
                        "#H...L..Q..L...U#",
                        "#D######D######D#",
                        "#L..I...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..N#...N...#K.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("B1 CRYO CHAMBER", 1, 7, 1, 4),
                        RoomZone("B1 RESEARCH LAB", 8, 15, 1, 4),
                        RoomZone("B1 SPECIMEN CORRIDOR", 1, 15, 5, 8),
                        RoomZone("B1 REACTOR VAULT", 1, 15, 9, 11)
                    )
                )
            )
        )
    )
}
