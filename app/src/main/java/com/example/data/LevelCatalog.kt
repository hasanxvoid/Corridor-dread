package com.example.data

/**
 * Handcrafted Blackwood, Ohio American Survival Horror Campaign!
 *
 * Map Legend:
 *  '#' = Solid Wall / Fence / Tree Line
 *  '.' = Walkable Hallway / Room Floor / Path
 *  'P' = Player Spawn
 *  'K' = Stalker Spawn
 *  'I' = Escape Key / Fuse / Relic Objective
 *  'N' = Collectible Investigative Lore Document / Clue (find all in chapter for Secret Truth Ending!)
 *  'D' = Physical 3D Interactive Hinged Door (Open, Close, Lock, Barricade — Monsters knock & smash!)
 *  'H' = Steel Hiding Locker
 *  'U' = Hideable Desk / Bed / Sanctuary Table (Duck underneath to hide!)
 *  'G' = Wall Power Breaker / Light Switch
 *  'E' = Heavy Iron Exit Gate
 *  'L' = Hanging Lamp / Street Lantern / Candle Fixture
 *  'B' = Eerie Floating Red Balloon / Omen
 *  'M' = First-Aid Medkit Pickup (+1 HP)
 *  'C' = Battery Cell Pickup (+55% Battery)
 *  'F' = Solid Room Prop (Classroom Desk / Tombstone / Church Pew / Pine Tree / Mansion Cabinet)
 *  '^' = 3D Staircase UP to upper FloorLayer
 *  'v' = 3D Staircase DOWN to lower FloorLayer
 */
object LevelCatalog {

    val levels: List<LevelConfig> = listOf(
        // CHAPTER 1: BLACKWOOD HIGH SCHOOL — The Saw Mime
        LevelConfig(
            levelNumber = 1,
            title = "CH. 1 • BLACKWOOD HIGH SCHOOL",
            subtitle = "Abandoned Ohio High School",
            locationBanner = "BLACKWOOD, OHIO • 11:42 PM",
            theme = CorridorTheme.HIGH_SCHOOL,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(KillerType.SAW_MIME),
            objectiveItemName = "MASTER KEY",
            difficultyLabel = "MODERATE",
            briefing = "\"YOU SHOULD NEVER HAVE COME BACK.\" The main school entrance just bolted shut behind you. Search the Lockers, Security Room, and Secret Lab for 3 Master Keys, slam & barricade classroom doors if The Saw Mime chases you, and recover 2 Blackwood Case Files!",
            roomZones = listOf(
                RoomZone("MAIN ENTRANCE", 1, 5, 1, 3),
                RoomZone("NORTH LOCKER CORRIDOR", 6, 13, 1, 2),
                RoomZone("CLASSROOM 104", 1, 5, 4, 7),
                RoomZone("SECURITY CONTROL", 6, 10, 3, 7),
                RoomZone("SECRET LAB WING", 11, 13, 3, 7),
                RoomZone("GYM EXIT CORRIDOR", 1, 13, 8, 10)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch1_1",
                    chapterNumber = 1,
                    title = "EMERGENCY TRANSMISSION #01",
                    location = "Security Control Room",
                    body = "11:19 PM — Unknown frequency from Blackwood High School: 'If any reporter is listening, the basement lab is still open. The doors won't hold him for long. YOU SHOULD NEVER HAVE COME BACK.'"
                ),
                LoreDocument(
                    id = "doc_ch1_2",
                    chapterNumber = 1,
                    title = "PRINCIPAL HARLAN'S MEMO",
                    location = "Secret Lab Wing",
                    body = "Lock down Classroom 104 and weld the hallway lockers. Whoever wears the black-and-white greasepaint does not speak — you only hear the hacksaw scraping the door frame right before it breaks."
                )
            ),
            gridRows = listOf(
                "###############",
                "#P..L..G.H...I#",
                "#...#D##.##D..#",
                "#.#L..L...L#C.#",
                "#D#.##.#.##.#D#",
                "#L.U#..K..#N.L#",
                "#...#.###.#...#",
                "#H..L..M..L..H#",
                "#.##D#####D##.#",
                "#N#....L....#.#",
                "#I..###.###I.E#",
                "###############"
            )
        ),
        // CHAPTER 2: BLACKWOOD CEMETERY — The Red Clown
        LevelConfig(
            levelNumber = 2,
            title = "CH. 2 • BLACKWOOD CEMETERY",
            subtitle = "Foggy Graveyard & Funeral House",
            locationBanner = "BLACKWOOD CEMETERY • 12:15 AM",
            theme = CorridorTheme.CEMETERY,
            primaryKiller = KillerType.RED_CLOWN,
            killers = listOf(KillerType.RED_CLOWN),
            objectiveItemName = "CRYPT KEY",
            difficultyLabel = "TENSE",
            briefing = "Step into the moonlit fog of Blackwood Cemetery. Weave past broken tombstones and barricade the Funeral House doors when The Red Clown hunts you. Collect 3 Crypt Keys to unbolt the North Iron Gate!",
            roomZones = listOf(
                RoomZone("CEMETERY ENTRY", 1, 5, 1, 2),
                RoomZone("OLD GRAVE ROW", 6, 13, 1, 2),
                RoomZone("WEST TOMBSTONES", 1, 4, 3, 7),
                RoomZone("FUNERAL HOUSE", 5, 10, 3, 7),
                RoomZone("MAUSOLEUM PATH", 11, 13, 3, 7),
                RoomZone("NORTH IRON GATE", 1, 13, 8, 10)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch2_1",
                    chapterNumber = 2,
                    title = "GRAVEDIGGER'S LOGBOOK",
                    location = "Funeral House",
                    body = "Oct 29 — Found three red balloons tied to Plot 14 again. When I locked myself inside the Funeral House, something giggled outside and pounded on the oak door for twenty minutes."
                ),
                LoreDocument(
                    id = "doc_ch2_2",
                    chapterNumber = 2,
                    title = "MISSING SHERIFF REPORT",
                    location = "Mausoleum Path",
                    body = "Deputy Miller followed laughter into the cemetery fog. Only his flashlight and cracked radio were recovered near the old iron gate."
                )
            ),
            gridRows = listOf(
                "###############",
                "#P..L..B..H..I#",
                "###D##.#.##D###",
                "#H..#..L..#N.B#",
                "#.#.#.###.#.#.#",
                "#L.MBD.K.DLC.I#",
                "#.#.###.###.#.#",
                "#U#..L...B..#.#",
                "#.##D##.##D##.#",
                "#I..L..H.NL..E#",
                "###.#######.###",
                "###############"
            )
        ),
        // CHAPTER 3: ST. JUDE'S ABANDONED CHURCH — The Furnace Claw
        LevelConfig(
            levelNumber = 3,
            title = "CH. 3 • ABANDONED CHURCH",
            subtitle = "St. Jude's Nave, Bell Tower & Crypt",
            locationBanner = "ST. JUDE'S CHURCH • 01:04 AM",
            theme = CorridorTheme.ABANDONED_CHURCH,
            primaryKiller = KillerType.FURNACE_CLAW,
            killers = listOf(KillerType.FURNACE_CLAW),
            objectiveItemName = "BELL FUSE",
            difficultyLabel = "DANGEROUS",
            briefing = "The distant church bell tolls on its own. Explore the Sanctuary Pews, Confessional, Bell Tower, and Boiler Basement for 3 Bell Fuses. Restore wall Breakers when The Furnace Claw cuts the power!",
            roomZones = listOf(
                RoomZone("CHURCH VESTIBULE", 1, 5, 1, 3),
                RoomZone("NORTH NAVE PEWS", 6, 13, 1, 3),
                RoomZone("ALTAR SANCTUARY", 5, 10, 4, 7),
                RoomZone("WEST CONFESSIONAL", 1, 4, 4, 8),
                RoomZone("BELL TOWER BASE", 11, 13, 4, 8),
                RoomZone("BASEMENT EXIT", 1, 13, 9, 10)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch3_1",
                    chapterNumber = 3,
                    title = "FATHER MARCUS'S CONFESSION",
                    location = "West Confessional",
                    body = "In 1994 the basement boiler took four lives. Now the lights turn fiery amber and steel blades scrape the nave benches whenever someone enters after midnight."
                ),
                LoreDocument(
                    id = "doc_ch3_2",
                    chapterNumber = 3,
                    title = "BELL TOWER NOTE",
                    location = "Bell Tower Base",
                    body = "The church breaker panel resets the sanctuary lamps. If he hears you running, duck under the wooden altar table and cut your flashlight!"
                )
            ),
            gridRows = listOf(
                "###############",
                "#P..L..#..I..H#",
                "#.##D#.#.##D#.#",
                "#..G.L.C.L..N.#",
                "#.####.#.####.#",
                "#H..#D.K.D#..L#",
                "#U#.#.###.#.#.#",
                "#I..L..M..L..I#",
                "#.###D###D###.#",
                "#L..H..N..#..E#",
                "#.##..###..##.#",
                "###############"
            )
        ),
        // CHAPTER 4: BLACKWOOD GENERAL HOSPITAL — The Hollow Mask
        LevelConfig(
            levelNumber = 4,
            title = "CH. 4 • ABANDONED HOSPITAL",
            subtitle = "Patient Rooms, Morgue & Emergency Wing",
            locationBanner = "BLACKWOOD HOSPITAL • 01:48 AM",
            theme = CorridorTheme.ABANDONED_HOSPITAL,
            primaryKiller = KillerType.HOLLOW_MASK,
            killers = listOf(KillerType.HOLLOW_MASK),
            objectiveItemName = "WARD KEYCARD",
            difficultyLabel = "BRUTAL",
            briefing = "Quarantined Ward B smells of formaldehyde. Recover 3 Ward Keycards across the Reception, Isolation Rooms, and Morgue. The Hollow Mask ignores STROBE and smashes doors violently — barricade doors to escape!",
            roomZones = listOf(
                RoomZone("EMERGENCY RECEPTION", 1, 6, 1, 3),
                RoomZone("NORTH PATIENT WING", 7, 15, 1, 3),
                RoomZone("ISOLATION WARDS", 1, 5, 4, 8),
                RoomZone("NURSES STATION", 6, 11, 4, 8),
                RoomZone("HOSPITAL MORGUE", 12, 15, 4, 8),
                RoomZone("AMBULANCE BAY EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch4_1",
                    chapterNumber = 4,
                    title = "AUTOPSY FILE #409",
                    location = "Hospital Morgue",
                    body = "Subject escaped Ward B wearing mechanic coveralls and a pale mask. Flash photography had zero effect on his advance. Standard ward locks splintered in under six seconds."
                ),
                LoreDocument(
                    id = "doc_ch4_2",
                    chapterNumber = 4,
                    title = "NURSE ELLEN'S TAPE LOG",
                    location = "Isolation Wards",
                    body = "He doesn't talk. You only hear slow, heavy breathing behind the glass. If you barricade the room door, you have just enough time to slip out the opposite hallway."
                )
            ),
            gridRows = listOf(
                "#################",
                "#P..L..G#...L..I#",
                "#.##D##.#.##D##.#",
                "#H..C#..L..#M..H#",
                "####.#.###.#.####",
                "#I..LD..K..DL..I#",
                "#.##.###.###.##.#",
                "#U#N..L...L..N#.#",
                "#.#.####.####.#.#",
                "#L..H..DL..DH..E#",
                "#.#####.#.#####.#",
                "#.......L.......#",
                "#################"
            )
        ),
        // CHAPTER 5: HAUNTED BLACKWOOD MANSION — The Stitched Doll
        LevelConfig(
            levelNumber = 5,
            title = "CH. 5 • HAUNTED MANSION",
            subtitle = "Blackwood Estate, Library & Attic",
            locationBanner = "BLACKWOOD MANSION • 02:30 AM",
            theme = CorridorTheme.HAUNTED_MANSION,
            primaryKiller = KillerType.STITCHED_DOLL,
            killers = listOf(KillerType.STITCHED_DOLL),
            objectiveItemName = "ESTATE SEAL",
            difficultyLabel = "BRUTAL",
            briefing = "The Blackwood family estate hides a secret passage behind the Library. Collect 4 Estate Seals while watching low to the floorboards — The Stitched Doll ambushes around bedroom corners and under beds!",
            roomZones = listOf(
                RoomZone("GRAND FOYER", 1, 6, 1, 3),
                RoomZone("ESTATE LIBRARY", 7, 15, 1, 3),
                RoomZone("DINING PARLOR", 1, 5, 4, 8),
                RoomZone("PORTRAIT HALL", 6, 11, 4, 8),
                RoomZone("ATTIC BEDROOMS", 12, 15, 4, 8),
                RoomZone("SECRET PASSAGE EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch5_1",
                    chapterNumber = 5,
                    title = "ATTIC NURSERY DIARY",
                    location = "Attic Bedrooms",
                    body = "Every night the stitched doll moves to a new hallway. Last night I locked my bedroom door and hid under the wooden desk while it giggled right outside the keyhole."
                ),
                LoreDocument(
                    id = "doc_ch5_2",
                    chapterNumber = 5,
                    title = "BLACKWOOD ESTATE DEED",
                    location = "Estate Library",
                    body = "The mansion's hidden stairwell connects directly to Blackwood Forest and the old stone crypt beneath the town."
                )
            ),
            gridRows = listOf(
                "#################",
                "#P..L..#..I..L.H#",
                "#.##D#.#.###D#.##",
                "#.#..L.#.C.L.#N.#",
                "#.#.##.###.##.#.#",
                "#I..HD.K...#D.L.#",
                "###.##.###.##.###",
                "#L..#..ML...#..I#",
                "#U#.###.#.###.#.#",
                "#H..L..D#..DL..E#",
                "#.##.#######.##.#",
                "#I...N..L......H#",
                "#################"
            )
        ),
        // CHAPTER 6: BLACKWOOD FOREST & CABIN — The Shroud
        LevelConfig(
            levelNumber = 6,
            title = "CH. 6 • BLACKWOOD FOREST",
            subtitle = "Rainstorm Woods & Abandoned Cabin",
            locationBanner = "BLACKWOOD FOREST • 03:18 AM",
            theme = CorridorTheme.BLACKWOOD_FOREST,
            primaryKiller = KillerType.THE_SHROUD,
            killers = listOf(KillerType.THE_SHROUD),
            objectiveItemName = "CABIN FUSE",
            difficultyLabel = "NIGHTMARE",
            briefing = "Thunder cracks over Blackwood Forest in pouring rain. Search the Pine Trails, Abandoned Ranger Cabin, and Cave Mouth for 4 Cabin Fuses. Beware The Shroud — he fakes walking away from barricaded cabin doors!",
            roomZones = listOf(
                RoomZone("FOREST TRAILHEAD", 1, 6, 1, 3),
                RoomZone("NORTH PINE RIDGE", 7, 15, 1, 3),
                RoomZone("WEST RAVINE", 1, 5, 4, 8),
                RoomZone("ABANDONED CABIN", 6, 11, 4, 8),
                RoomZone("HOLLOW CAVE PATH", 12, 15, 4, 8),
                RoomZone("CRYPT ENTRANCE", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch6_1",
                    chapterNumber = 6,
                    title = "RANGER STATION REPORT",
                    location = "Abandoned Cabin",
                    body = "Storm knocked out the forest lanterns. A figure in a black hooded robe knocked twice on the cabin door, went dead silent for ten seconds, then burst straight through when I unbolted it."
                ),
                LoreDocument(
                    id = "doc_ch6_2",
                    chapterNumber = 6,
                    title = "TRANSMISSION ORIGIN TRACE",
                    location = "Hollow Cave Path",
                    body = "The distress call that lured you to Blackwood High School was broadcast from the Underground Crypt beneath this forest. Someone wanted a witness."
                )
            ),
            gridRows = listOf(
                "#################",
                "#P..L..GH...L..I#",
                "#.##D#######D##.#",
                "#.#..L.C#M.L..#.#",
                "#.#.###.#.###.#.#",
                "#I..#D..K..D#..H#",
                "###.#.#####.#.###",
                "#H..L..NL...L..I#",
                "#.##.###.###.##.#",
                "#U#...#...#..N#.#",
                "#I..LD#.H.#DL..E#",
                "#.##..#...#..##.#",
                "#################"
            )
        ),
        // CHAPTER 7: UNDERGROUND CRYPT GAUNTLET — Triple-Stalker Climax
        LevelConfig(
            levelNumber = 7,
            title = "CH. 7 • UNDERGROUND CRYPT",
            subtitle = "Blackwood Ritual Tunnels Finale",
            locationBanner = "UNDERGROUND CRYPT • 04:55 AM",
            theme = CorridorTheme.UNDERGROUND_CRYPT,
            primaryKiller = KillerType.THE_SHROUD,
            killers = listOf(KillerType.SAW_MIME, KillerType.HOLLOW_MASK, KillerType.THE_SHROUD),
            objectiveItemName = "SUNRISE SEAL",
            difficultyLabel = "EXTREME",
            briefing = "Sunrise is minutes away. Three Blackwood stalkers patrol the ancient underground tunnels together: The Saw Mime, The Hollow Mask, and The Shroud. Collect all 5 Sunrise Seals, survive door sieges, and escape Blackwood forever!",
            roomZones = listOf(
                RoomZone("CRYPT DESCENT", 1, 8, 1, 4),
                RoomZone("NORTH CATACOMBS", 9, 17, 1, 4),
                RoomZone("WEST OSSUARY", 1, 6, 5, 9),
                RoomZone("RITUAL CHAMBER", 7, 12, 5, 9),
                RoomZone("EAST TUNNELS", 13, 17, 5, 9),
                RoomZone("SUNRISE EXIT GATE", 1, 17, 10, 13)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch7_1",
                    chapterNumber = 7,
                    title = "THE BLACKWOOD ARCHIVE",
                    location = "Ritual Chamber",
                    body = "Six victims, six masks, one town buried in silence since 1994. Every journalist who entered Blackwood never made it to sunrise — until tonight."
                ),
                LoreDocument(
                    id = "doc_ch7_2",
                    chapterNumber = 7,
                    title = "FINAL RECORDING TAPE",
                    location = "East Tunnels",
                    body = "If you carry these files past the Sunrise Gate, the truth of Blackwood, Ohio finally leaves this crypt alive."
                )
            ),
            gridRows = listOf(
                "###################",
                "#P..L..GH.#.H..L.I#",
                "#.##D##.#.#.##D##.#",
                "#.#..CL.....LM..#.#",
                "#.#.####.#.####.#.#",
                "#I..#D.B.K.B.D#..L#",
                "###.#.###.###.#.###",
                "#H..L..N#.#N..L..H#",
                "#.##.##.#.#.##.##.#",
                "#I..L...K.K...L..I#",
                "#.####D#####D####.#",
                "#L.UM#...L...#C..H#",
                "#.##.###.#.###.##.#",
                "#I..L....H....L..E#",
                "###################"
            )
        ),
        // CHAPTER 8: NIGHTMARE HOLLOW FARMHOUSE & BASEMENT — 5 Brass Keys & Fuse Parts
        LevelConfig(
            levelNumber = 8,
            title = "CH. 8 • NIGHTMARE HOLLOW HOUSE",
            subtitle = "Blackwood Hollow Farmhouse & Concrete Basement",
            locationBanner = "USA-SECTOR 4 • BLACKWOOD HOLLOW • 02:00 AM",
            theme = CorridorTheme.NIGHTMARE_FARMHOUSE,
            primaryKiller = KillerType.LEATHERFACE,
            killers = listOf(KillerType.LEATHERFACE, KillerType.VALAK, KillerType.ANNABELLE),
            objectiveItemName = "BRASS KEY",
            difficultyLabel = "NIGHTMARE",
            briefing = "Trapped overnight inside the cursed Blackwood Hollow Farmhouse & Concrete Basement with only your bodycam and dying flashlight. Peek around dark doorways, grab all 5 Brass Keys & Fuse Parts, restore basement power, and unbolt the heavy steel Main Exit Door before 6:00 AM!",
            roomZones = listOf(
                RoomZone("FARMHOUSE FOYER", 1, 8, 1, 4),
                RoomZone("BREAKER & PANTRY", 9, 17, 1, 4),
                RoomZone("PARLOR & CLOSET HALL", 1, 17, 5, 8),
                RoomZone("CONCRETE BASEMENT", 1, 17, 9, 11),
                RoomZone("STEEL EXIT CORRIDOR", 1, 17, 12, 13)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch8_1",
                    chapterNumber = 8,
                    title = "USA-SECTOR 4 BODYCAM LOG",
                    location = "Parlor Hallway",
                    body = "02:14 AM — Do NOT turn your back on the porcelain doll in the parlor. If your bodycam lens fills with purple static, back away before the Veiled Sister teleports."
                ),
                LoreDocument(
                    id = "doc_ch8_2",
                    chapterNumber = 8,
                    title = "BASEMENT POWER MANUAL",
                    location = "Concrete Basement",
                    body = "Five Brass Keys & Fuse Parts unlock the heavy steel Main Exit Door. When you hear the gas chainsaw revving below, hide inside a wooden closet and HOLD YOUR BREATH."
                )
            ),
            gridRows = listOf(
                "###################",
                "#P..L..H#.#G..L..I#",
                "#.#.###D#.#D###.#.#",
                "#.#..C..L....M..#.#",
                "#.####D#####D####.#",
                "#L..U#..K.B..#..IL#",
                "#.##.#.#####.#.##.#",
                "#H..L...N#N...L..H#",
                "###D###.#.#.###D###",
                "#I..L..K...K..L..I#",
                "#.##D####.####D##.#",
                "#L.M#...L.C...#U.L#",
                "#.#.#.###.###.#.#.#",
                "#I..L..H...H..L..E#",
                "###################"
            )
        ),
        // CHAPTER 9 (NIGHTMARE PARTY LEVEL 1): THE CRASHED PARTY
        LevelConfig(
            levelNumber = 9,
            title = "LVL 1 • THE CRASHED PARTY",
            subtitle = "Blackwood Coast Estate • All 10 Killers",
            locationBanner = "BLACKWOOD COAST, USA • 11:58 PM",
            theme = CorridorTheme.COASTAL_ESTATE_PARTY,
            primaryKiller = KillerType.THE_SHROUD,
            killers = listOf(
                KillerType.SAW_MIME,
                KillerType.RED_CLOWN,
                KillerType.FURNACE_CLAW,
                KillerType.HOLLOW_MASK,
                KillerType.STITCHED_DOLL,
                KillerType.THE_SHROUD,
                KillerType.LEATHERFACE,
                KillerType.VALAK,
                KillerType.JASON_VOORHEES,
                KillerType.ANNABELLE
            ),
            objectiveItemName = "GATE BREAKER",
            difficultyLabel = "NIGHTMARE PARTY",
            briefing = "You stumbled onto a midnight horror party at an isolated Blackwood Coast estate — all 10 killers are gathered around the courtyard bonfire! Stay quiet until you're ready; the moment they notice you, the party music cuts dead and the hunt begins. Flip all 3 Perimeter Gate Breakers and sprint out the Iron Compound Gate!",
            roomZones = listOf(
                RoomZone("COASTAL ENTRY TRAIL", 1, 8, 1, 3),
                RoomZone("NORTH ESTATE BREAKER", 9, 17, 1, 3),
                RoomZone("BONFIRE PARTY COURTYARD", 5, 13, 4, 8),
                RoomZone("WEST PATIO SHED", 1, 4, 4, 9),
                RoomZone("EAST MANSION PORCH", 14, 17, 4, 9),
                RoomZone("SOUTH PERIMETER GATE", 1, 17, 10, 13)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch9_1",
                    chapterNumber = 9,
                    title = "BLACKWOOD COAST INVITATION",
                    location = "East Mansion Porch",
                    body = "MIDNIGHT GATHERING — No phones, no witnesses. If an outsider steps onto the coastal gravel, cut the speakers and lock all three Perimeter Gate Breakers."
                ),
                LoreDocument(
                    id = "doc_ch9_2",
                    chapterNumber = 9,
                    title = "SURVIVOR'S FLARE NOTE",
                    location = "South Perimeter Gate",
                    body = "Press TAB / WHEEL to switch between your Stun Flare Revolver, Binoculars, Medkit, and Noise Decoy Bottles. A flare bolt stuns even Lake Reaper or The Pale Shape long enough to break away!"
                )
            ),
            gridRows = listOf(
                "###################",
                "#P..L..H#.#G..L..I#",
                "#.#.###D#.#D###.#.#",
                "#.#..C..L....M..#.#",
                "#.###D#######D###.#",
                "#L.U#.K.B.K.K.#.N.#",
                "#.#.#...L.....#.#.#",
                "#H..L.K.K.K.K.L..H#",
                "#.#.#..K.K.K..#.#.#",
                "#.###D###.###D###.#",
                "#I..L..N#.#M..L..I#",
                "#.##.###.#.###.##.#",
                "#L..C..D.L.D..U..L#",
                "#H..L....H....L..E#",
                "###################"
            )
        ),
        // CHAPTER 10 (NIGHTMARE PARTY LEVEL 2): THE FOGGY LIGHTHOUSE
        LevelConfig(
            levelNumber = 10,
            title = "LVL 2 • THE FOGGY LIGHTHOUSE",
            subtitle = "Teal Spectral Mist & Beacon Climb",
            locationBanner = "BLACKWOOD LIGHTHOUSE • 01:12 AM",
            theme = CorridorTheme.FOGGY_LIGHTHOUSE,
            primaryKiller = KillerType.VALAK,
            killers = listOf(
                KillerType.VALAK,
                KillerType.RED_CLOWN,
                KillerType.FURNACE_CLAW,
                KillerType.ANNABELLE
            ),
            objectiveItemName = "BEACON & PIER KEY",
            difficultyLabel = "COASTAL DREAD",
            briefing = "Follow the foggy sand trail past wooden bollards toward the graffiti-scarred Blackwood Lighthouse. Eerie teal spectral mist coils around the haunted stairs. Use your Binoculars to scout Veiled Sister, Gutter Jester, Cinder Claw, and Porcelain Watcher, activate the Emergency Beacon Lever, grab the Pier Gate Key, and escape toward the dockyard!",
            roomZones = listOf(
                RoomZone("FOGGY SAND TRAIL", 1, 17, 1, 3),
                RoomZone("LIGHTHOUSE BASE", 5, 13, 4, 6),
                RoomZone("TEAL MIST SPIRAL STAIRS", 1, 17, 7, 8),
                RoomZone("UPPER LANTERN CATWALK", 5, 13, 9, 10),
                RoomZone("BEACON CONTROL DECK", 1, 17, 11, 11),
                RoomZone("CLIFFSIDE PIER TRAIL", 1, 17, 12, 13)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch10_1",
                    chapterNumber = 10,
                    title = "LIGHTHOUSE KEEPER'S LOG",
                    location = "Teal Mist Spiral Stairs",
                    body = "01:05 AM — The teal fog rolled off the Atlantic and swallowed the steel ladder. When I pulled the Emergency Beacon Lever, a veiled apparition stood right behind me in the lantern glass."
                ),
                LoreDocument(
                    id = "doc_ch10_2",
                    chapterNumber = 10,
                    title = "COAST GUARD EXTRACTION CHART",
                    location = "Beacon Control Deck",
                    body = "Rescue speedboat moored at Extraction Pier 4 across from the glowing city skyline. Take the Pier Gate Key from the lower cliff trail and run — Lake Reaper owns the docks."
                )
            ),
            gridRows = listOf(
                "###################",
                "#P..L..H...L..G..I#",
                "#.##.##.###.##.##.#",
                "#L..C..L.B.L..M..L#",
                "#.###D#######D###.#",
                "#H..#..K...K..#..H#",
                "#.#.#.#######.#.#.#",
                "#L.U#.L..N..L.#.I.#",
                "#.#.#.##D#D##.#.#.#",
                "#.#.#..K.L.K..#.#.#",
                "#.###D###.###D###.#",
                "#N..L..H...H..L..M#",
                "#.##.###.#.###.##.#",
                "#I..L..C...L..U..E#",
                "###################"
            )
        ),
        // CHAPTER 11 (NIGHTMARE PARTY LEVEL 3): THE FINAL GAUNTLET
        LevelConfig(
            levelNumber = 11,
            title = "LVL 3 • THE FINAL GAUNTLET",
            subtitle = "5 Killer Zones to the Extraction Boat",
            locationBanner = "EXTRACTION PIER 4 • 02:44 AM",
            theme = CorridorTheme.COASTAL_DOCKYARD,
            primaryKiller = KillerType.JASON_VOORHEES,
            killers = listOf(
                KillerType.STITCHED_DOLL,
                KillerType.ANNABELLE,
                KillerType.HOLLOW_MASK,
                KillerType.THE_SHROUD,
                KillerType.LEATHERFACE,
                KillerType.SAW_MIME,
                KillerType.RED_CLOWN,
                KillerType.FURNACE_CLAW,
                KillerType.JASON_VOORHEES
            ),
            objectiveItemName = "BOAT FUEL & KEY",
            difficultyLabel = "FINAL GAUNTLET",
            briefing = "The rescue speedboat waits at the end of Pier 4 facing the glowing American skyline — but 5 killer zones block your escape! Survive Stitched Poppet & Porcelain Watcher in Boathouse Alley, The Pale Shape & Caller Shroud in the Parking Lot, Butcher Saw & Silent Harlequin in the Slaughter Shed, Gutter Jester & Cinder Claw at the Red Mist Pier Gate, and Lake Reaper at the Final Dock!",
            roomZones = listOf(
                RoomZone("ZONE 1: BOATHOUSE ALLEY", 1, 19, 1, 3),
                RoomZone("ZONE 2: FOGGY PARKING LOT", 1, 19, 4, 6),
                RoomZone("ZONE 3: SLAUGHTER SHED", 1, 19, 7, 8),
                RoomZone("ZONE 4: RED MIST PIER GATE", 1, 19, 9, 11),
                RoomZone("ZONE 5: EXTRACTION PIER", 1, 19, 12, 13)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch11_1",
                    chapterNumber = 11,
                    title = "PIER 4 SECURITY MANIFEST",
                    location = "Zone 2: Foggy Parking Lot",
                    body = "Five fuel & ignition locks seal the rescue boat on Pier 4. Throw Noise Decoy Bottles to pull killers off the pier choke points, and save a Flare Revolver round for Lake Reaper at the dock!"
                ),
                LoreDocument(
                    id = "doc_ch11_2",
                    chapterNumber = 11,
                    title = "FINAL SURVIVOR TRANSMISSION",
                    location = "Zone 4: Red Mist Pier Gate",
                    body = "I can see the American city skyline glowing across the black ocean water. One last sprint past Lake Reaper and I'm firing up the boat engine!"
                )
            ),
            gridRows = listOf(
                "#####################",
                "#P..L..H..K..K..L..I#",
                "#.###.###D#D###.###.#",
                "#L..C..L..G..L..M..L#",
                "#.###D##.###.##D###.#",
                "#H.U#..K..B..K..#.N.#",
                "#.#.#.####.####.#.#.#",
                "#I..L..K..L..K..L..I#",
                "#.###D###.#.###D###.#",
                "#H..#..K..B..K..#..H#",
                "#.#.#.###D#D###.#.#.#",
                "#L.N#..C..L..M..#U.L#",
                "#.##.###.###.###.##.#",
                "#I..L..H..K..L..I..E#",
                "#####################"
            )
        ),
        // CHAPTER 12: TERRIFIER BLOOD STAIRWELL — Real 3D Multi-Floor Up & Down Staircases!
        LevelConfig(
            levelNumber = 12,
            title = "CH. 12 • CRIMSON BLOOD STAIRWELL",
            subtitle = "B1 Cellar, 1F Parlor & 2F Haunted Attic",
            locationBanner = "BLACKWOOD SLAUGHTER HOUSE • 03:33 AM",
            theme = CorridorTheme.TERRIFIER_HOUSE,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(
                KillerType.LEATHERFACE,
                KillerType.VALAK,
                KillerType.SAW_MIME,
                KillerType.THE_SHROUD,
                KillerType.RED_CLOWN
            ),
            objectiveItemName = "STAIRWELL KEY",
            difficultyLabel = "STAIRWELL",
            briefing = "Descend into the B1 Concrete Cellar and climb the creaking 2F Haunted Attic staircases! Silent Harlequin stalks the Grand Stairwell while Butcher Saw and Veiled Sister prowl below. Collect 5 Stairwell Keys across all 3 floors, bolt doors behind you, and unseal the 1F Iron Exit!",
            roomZones = listOf(
                RoomZone("1F GRAND FOYER", 1, 15, 1, 4),
                RoomZone("1F STAIRWELL HALL", 1, 15, 5, 8),
                RoomZone("1F BLOOD PARLOR", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch12_1",
                    chapterNumber = 12,
                    title = "CELLAR SURGEON'S LOG",
                    location = "B1 Concrete Cellar",
                    body = "03:09 AM — Both cellar staircases lead straight up to the 1F Parlor. When you hear the twin bicycle-horn squeak from the landing, freeze or sprint — he is already watching from the steps."
                ),
                LoreDocument(
                    id = "doc_ch12_2",
                    chapterNumber = 12,
                    title = "PARLOR ESCAPE PLAN",
                    location = "1F Blood Parlor",
                    body = "Five Stairwell Keys lock the 1F Exit Gate: two in the B1 Concrete Cellar below, one in the 1F Parlor, and two up in the 2F Haunted Attic."
                ),
                LoreDocument(
                    id = "doc_ch12_3",
                    chapterNumber = 12,
                    title = "ATTIC NURSERY SCRATCHINGS",
                    location = "2F Haunted Attic",
                    body = "The floorboards above the central stairwell echo every step. Throw a Noise Decoy Bottle down the stairs to pull the clowns away from the exit."
                )
            ),
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L....G#.#",
                "#.###D#####D###.#",
                "#L..#..###..##.L#",
                "#.#v#..#^#..#v#.#",
                "#H.#.L.....L...U#",
                "#D######D######D#",
                "#L..K...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#N.H#",
                "#################"
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = -1,
                    label = "B1 CELLAR",
                    baseY = -3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..C#H.L...B#",
                        "#.#.###D#D###.#.#",
                        "#.#..K..L..M.G#.#",
                        "#.###D#####D###.#",
                        "#L.##..###....#L#",
                        "#.#^#..#.#..#^#.#",
                        "#H....L..K..L##U#",
                        "#.#####D#D#####.#",
                        "#L..N...L...I..L#",
                        "#.##.#D###D#.##.#",
                        "#C..#..M.H..#..B#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("B1 FURNACE CELLAR", 1, 15, 1, 4),
                        RoomZone("B1 STAIR LANDINGS", 1, 15, 5, 7),
                        RoomZone("B1 SLAUGHTER VAULT", 1, 15, 8, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 0,
                    label = "1F PARLOR",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L....G#.#",
                        "#.###D#####D###.#",
                        "#L..#..###..##.L#",
                        "#.#v#..#^#..#v#.#",
                        "#H.#.L.....L...U#",
                        "#D######D######D#",
                        "#L..K...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..C#...E...#N.H#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F GRAND FOYER", 1, 15, 1, 4),
                        RoomZone("1F STAIRWELL HALL", 1, 15, 5, 8),
                        RoomZone("1F BLOOD PARLOR", 1, 15, 9, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 1,
                    label = "2F ATTIC",
                    baseY = 3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..M#H.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..B..L..K.C#.#",
                        "#.###D#####D###.#",
                        "#L.#.........#.L#",
                        "#.##.#.#v#.#.##.#",
                        "#H..L..###..L..U#",
                        "#.###D#####D###.#",
                        "#L..K...N...M..L#",
                        "#.##.#D###D#.##.#",
                        "#B..#..H.C..#..I#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("2F NORTH ATTIC", 1, 15, 1, 4),
                        RoomZone("2F CENTRAL LANDING", 1, 15, 5, 8),
                        RoomZone("2F NURSERY WING", 1, 15, 9, 11)
                    )
                )
            )
        ),
        LevelConfig(
            levelNumber = 13,
            title = "EPISODE 1: COSTUME SHOP",
            subtitle = "Silent Harlequin Universe",
            locationBanner = "HALLOWEEN COSTUME SHOP • MILES COUNTY, USA",
            theme = CorridorTheme.COSTUME_SHOP,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(KillerType.SAW_MIME),
            objectiveItemName = "NEON FUSE",
            difficultyLabel = "EP. 1 • ISOLATED",
            briefing = "After midnight inside a cramped American Halloween Costume Shop, Silent Harlequin lurks behind mask racks and plastic curtains. The moment he spots you, he honks his bicycle horn and bolts the front exit — collect 4 Neon Fuses to override the lock!",
            gridRows = listOf(
                "#################",
                "#P..L...#I..L..M#",
                "#.#.###D#D###.#.#",
                "#.#..N..L..C#.#.#",
                "#.###D#####D###.#",
                "#L..#.......#..L#",
                "#H.#.#D###D#.#.H#",
                "#..L....I....L.U#",
                "#D######D######D#",
                "#L..K...L...I..L#",
                "#.#.###D#D###.#.#",
                "#I.C#...E...#N.G#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("CHECKOUT COUNTER", 1, 7, 1, 4),
                RoomZone("MASK & WIG AISLE", 8, 15, 1, 4),
                RoomZone("HALLOWEEN PROPS", 1, 15, 5, 8),
                RoomZone("NEON EXIT CORRIDOR", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_13_1",
                    chapterNumber = 13,
                    title = "Costume Shop Closing Shift Receipt",
                    location = "Mask & Wig Aisle",
                    body = "12:19 AM: Someone dressed in a dirty black-and-white clown suit stood completely silent by the mannequin rack. No voice, just two bicycle horn squeaks before the neon sign buzzed out."
                ),
                LoreDocument(
                    id = "doc_13_2",
                    chapterNumber = 13,
                    title = "Miles County Bolt-Cutter Log",
                    location = "Neon Exit Corridor",
                    body = "He deadbolted the front glass doors from the inside so nobody could get out cleanly. Only the backup neon fuse panel by the rear stockroom can pop the magnetic exit latch."
                )
            )
        ),
        LevelConfig(
            levelNumber = 14,
            title = "EPISODE 2: FROSTBITE HIGHWAY MOTEL",
            subtitle = "Crimson Kringle Chainsaw Universe",
            locationBanner = "SNOWY HIGHWAY MOTEL • OHIO, USA",
            theme = CorridorTheme.SILENT_NIGHT_MOTEL,
            primaryKiller = KillerType.SANTA_MIME,
            killers = listOf(KillerType.SANTA_MIME),
            objectiveItemName = "CAR KEY",
            difficultyLabel = "EP. 2 • ISOLATED",
            briefing = "Snow blows past flickering motel neon and frost-cracked restroom tiles. Crimson Kringle peeks silently through door cracks, cuts the corridor breakers, and revs a bloodied chainsaw. Grab 4 Car Keys to escape!",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..N#.#.#",
                "#.###D#####D###.#",
                "#L..#..###..#..L#",
                "#H.#.#D...D#.#.U#",
                "#..L....I....L..#",
                "#D######D######D#",
                "#L..I...K...I..L#",
                "#.##.#D#.#D#.##.#",
                "#..G#...E...#N.C#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("MOTEL OFFICE", 1, 7, 1, 4),
                RoomZone("ROOM 104 RESTROOM", 8, 15, 1, 4),
                RoomZone("SNOWY BREEZEWAY", 1, 15, 5, 8),
                RoomZone("HIGHWAY PARKING EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_14_1",
                    chapterNumber = 14,
                    title = "Motel Night Clerk Note",
                    location = "Room 104 Restroom",
                    body = "Room 104 guest reported pale eyes staring through the cracked bathroom door wearing a soaked Santa beard. Moments later every holiday bulb went dark and a chainsaw coughed to life."
                ),
                LoreDocument(
                    id = "doc_14_2",
                    chapterNumber = 14,
                    title = "Snowbound Cruiser Tow Slip",
                    location = "Highway Parking Exit",
                    body = "The 4 spare master keys for the getaway cruiser were scattered across the motel rooms before the clerk vanished. Watch door cracks before turning corners."
                )
            )
        ),
        LevelConfig(
            levelNumber = 15,
            title = "EPISODE 3: BLACKWOOD RAINSTORM",
            subtitle = "Gutter Jester Boat Universe",
            locationBanner = "RAINSTORM STREET • BLACKWOOD, USA",
            theme = CorridorTheme.DERRY_RAINSTORM,
            primaryKiller = KillerType.RED_CLOWN,
            killers = listOf(KillerType.RED_CLOWN),
            objectiveItemName = "PAPER BOAT",
            difficultyLabel = "EP. 3 • ISOLATED",
            briefing = "Torrential USA storm rain floods the curbs under jagged lightning. Do not linger beside the glowing storm drain grates when Gutter Jester whispers from the sewer. Recover all 4 floating Paper Boats and flee down the street!",
            gridRows = listOf(
                "#################",
                "#P..L..B#I.L...M#",
                "#.#.###D#D###.#.#",
                "#W#..C..L..N#.#W#",
                "#.###D#####D###.#",
                "#L..#..###..#..L#",
                "#H.#.#D.W.D#.#.H#",
                "#..L..B.I.B..L.U#",
                "#D######D######D#",
                "#L..I...K...I..L#",
                "#.##.#D#.#D#.##.#",
                "#..G#..W.E..#N.C#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("WITCHAM CURB", 1, 7, 1, 4),
                RoomZone("FLOODED ALLEY", 8, 15, 1, 4),
                RoomZone("STORM DRAIN JUNCTION", 1, 15, 5, 8),
                RoomZone("BLACKWOOD OVERPASS", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_15_1",
                    chapterNumber = 15,
                    title = "Folded Newspaper Boat Scrap",
                    location = "Flooded Alley",
                    body = "Waxed newsprint stamped 'S.S. HOLLOW'. Wherever the rain funnels toward the iron storm grates, twin amber eyes reflect back from underneath the street."
                ),
                LoreDocument(
                    id = "doc_15_2",
                    chapterNumber = 15,
                    title = "Blackwood Public Works Flood Alert",
                    location = "Blackwood Overpass",
                    body = "WARNING: Citizens report whispering voices coming up from sewer grates during heavy thunder. Never lean close to red balloons hovering over open drains."
                )
            )
        ),
        LevelConfig(
            levelNumber = 16,
            title = "EPISODE 4: NIGHT SHIFT HOSPITAL",
            subtitle = "2-Floor CCTV Anomaly Universe",
            locationBanner = "ST. JUDE MEMORIAL • BLACKWOOD, USA",
            theme = CorridorTheme.NIGHT_SHIFT_HOSPITAL,
            primaryKiller = KillerType.VALAK,
            killers = listOf(KillerType.VALAK, KillerType.HOLLOW_MASK),
            objectiveItemName = "WARD KEYCARD",
            difficultyLabel = "EP. 4 • 2 FLOORS",
            briefing = "Patrol both 1F Emergency and 2F Surgical Wing during a flickering red-strobe night shift. Access the Security CCTV Console on 1F to spot shifting ward mannequins and Veiled Sister anomalies across 4 live camera feeds!",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L....G#.#",
                "#L...##D#D##...L#",
                "#.#^#..#T#..#^#.#",
                "#H...L.....L...U#",
                "#D######D######D#",
                "#L..Q...L...K..L#",
                "#.##.#D#.#D#.##.#",
                "#..C#...E...#N.H#",
                "#...L.......L...#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("1F TRIAGE LOBBY", 1, 7, 1, 4),
                RoomZone("1F AMBULANCE BAY", 8, 15, 1, 4),
                RoomZone("1F CCTV SECURITY DESK", 1, 15, 5, 7),
                RoomZone("1F MORGUE EXIT", 1, 15, 8, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_16_1",
                    chapterNumber = 16,
                    title = "Night Security CCTV Incident Log",
                    location = "1F Morgue Exit",
                    body = "03:11 AM: CAM 03 showed three surgical mannequins standing still. When I blinked and switched back from CAM 01, one mannequin stood right under the lens—and the Veiled Sister was in the frame."
                ),
                LoreDocument(
                    id = "doc_16_2",
                    chapterNumber = 16,
                    title = "2F Surgical Wing Quarantine Memo",
                    location = "2F Surgical Ward",
                    body = "Stairwells connect 1F Security Desk directly to 2F Surgical Wing. Check your CCTV terminal before heading upstairs so you know which corridor holds an anomaly."
                )
            ),
            floors = listOf(
                FloorLayer(
                    floorIndex = 0,
                    label = "1F EMERGENCY",
                    baseY = 0f,
                    gridRows = listOf(
                        "#################",
                        "#P..L..H#I.L...M#",
                        "#.#.###D#D###.#.#",
                        "#.#..C..L....G#.#",
                        "#L...##D#D##...L#",
                        "#.#^#..#T#..#^#.#",
                        "#H...L.....L...U#",
                        "#D######D######D#",
                        "#L..Q...L...K..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..C#...E...#N.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("1F TRIAGE LOBBY", 1, 7, 1, 4),
                        RoomZone("1F AMBULANCE BAY", 8, 15, 1, 4),
                        RoomZone("1F CCTV SECURITY DESK", 1, 15, 5, 7),
                        RoomZone("1F MORGUE EXIT", 1, 15, 8, 11)
                    )
                ),
                FloorLayer(
                    floorIndex = 1,
                    label = "2F SURGICAL WING",
                    baseY = 3.10f,
                    gridRows = listOf(
                        "#################",
                        "#I..L..M#H.L...I#",
                        "#.#.###D#D###.#.#",
                        "#.#..Q..L..K.C#.#",
                        "#L...##D#D##...L#",
                        "#.#v#..###..#v#.#",
                        "#H...L..Q..L...U#",
                        "#D######D######D#",
                        "#L..I...L...Q..L#",
                        "#.##.#D#.#D#.##.#",
                        "#..C#...N...#M.H#",
                        "#...L.......L...#",
                        "#################"
                    ),
                    roomZones = listOf(
                        RoomZone("2F SCRUB ROOM", 1, 7, 1, 4),
                        RoomZone("2F OPERATING SUITE", 8, 15, 1, 4),
                        RoomZone("2F MANNEQUIN HALL", 1, 15, 5, 8),
                        RoomZone("2F NORTH WARD", 1, 15, 9, 11)
                    )
                )
            )
        ),
        LevelConfig(
            levelNumber = 17,
            title = "EPISODE 5: USA CROSSOVER",
            subtitle = "Motel • Subway • Midnight Mall",
            locationBanner = "INTERSTATE CROSSOVER SECTOR • USA",
            theme = CorridorTheme.USA_CROSSOVER_CORRIDOR,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(KillerType.SAW_MIME, KillerType.SANTA_MIME, KillerType.RED_CLOWN),
            objectiveItemName = "MASTER BADGE",
            difficultyLabel = "EP. 5 • CROSSOVER",
            briefing = "All three nightmares collide inside one connected American horror sector: escape the Motel Wing past Crimson Kringle, slip through Gutter Jester's Subway Tunnel, and outrun Silent Harlequin across the Midnight Mall!",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...M#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..N#.#.#",
                "#.###D#####D###.#",
                "#L..#..###..#..L#",
                "#H.#.#D.B.D#.#.U#",
                "#..L....I....L..#",
                "#D######D######D#",
                "#L..K..Q.I..K..L#",
                "#.##.#D#.#D#.##.#",
                "#I.G#...E...#N.K#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("MOTEL WING (KRINGLE)", 1, 15, 1, 4),
                RoomZone("SUBWAY TUNNEL (JESTER)", 1, 15, 5, 7),
                RoomZone("MIDNIGHT MALL (HARLEQUIN)", 1, 15, 8, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_17_1",
                    chapterNumber = 17,
                    title = "Interstate Sector Evacuation Order",
                    location = "Motel Wing",
                    body = "Three separate USA homicide scenes merged along the old highway corridor: the motel chain, the flooded subway platform, and the shuttered midnight mall."
                ),
                LoreDocument(
                    id = "doc_17_2",
                    chapterNumber = 17,
                    title = "Mall Security Emergency Broadcast",
                    location = "Midnight Mall",
                    body = "Silent Harlequin controls the mall shutters, Gutter Jester haunts the subway tiles, and Crimson Kringle stalks the motel wing. Only 4 Master Badges unlock the interstate gate."
                )
            )
        ),
        // CHAPTER 28: OLD MARTHA'S HOUSE — USA Horror Granny with Look-Away & Key-Grab Ambush + Mannequin Hallway!
        LevelConfig(
            levelNumber = 28,
            title = "CH. 28 • OLD MARTHA'S HOUSE",
            subtitle = "Nightgown Granny • Key-Grab Ambush & Strobe Hall",
            locationBanner = "MARTHA'S FARMHOUSE • BLACKWOOD, USA",
            theme = CorridorTheme.NIGHT_SHIFT_HOSPITAL,
            primaryKiller = KillerType.OLD_MARTHA,
            killers = listOf(KillerType.OLD_MARTHA),
            objectiveItemName = "CELLAR KEY",
            difficultyLabel = "GRANNY HORROR",
            briefing = "Old Martha stands motionless facing the dim farmhouse walls, humming softly beside hanging Cellar Keys. The instant you grab a key or turn your back, she snaps awake and sprints through the strobe-lit mannequin corridor!",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.L...Q#",
                "#.#.###D#D###.#.#",
                "#.#..C..L..N#.#.#",
                "#.###D#####D###.#",
                "#L..#..###..#..L#",
                "#H.#.#D.Q.D#.#.U#",
                "#..L....I....L..#",
                "#D######D######D#",
                "#L..I...K...I..L#",
                "#.##.#D#.#D#.##.#",
                "#..G#...E...#N.B#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("PARLOR & PORCH", 1, 7, 1, 4),
                RoomZone("DINING ROOM", 8, 15, 1, 4),
                RoomZone("MANNEQUIN HALLWAY", 1, 15, 5, 8),
                RoomZone("CELLAR EXIT WING", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch28_1",
                    chapterNumber = 28,
                    title = "Martha's Parlor Warning",
                    location = "Dining Room",
                    body = "If she stands facing the wall humming softly, grab the hanging key silently and sprint straight out — DO NOT look back down the purple strobe hall!"
                ),
                LoreDocument(
                    id = "doc_ch28_2",
                    chapterNumber = 28,
                    title = "Farmhouse Cellar Note",
                    location = "Cellar Exit Wing",
                    body = "She only strikes once before retreating into the shadows to set another trap. Keep moving, slam doors behind you, and weave past the mannequins."
                )
            )
        ),
        // CHAPTER 29: BLACKWOOD GRAVEYARD & CRYPT — Midnight USA Cemetery with Halloween, IT, Harlequin & Granny horrors!
        LevelConfig(
            levelNumber = 29,
            title = "CH. 29 • BLACKWOOD GRAVEYARD",
            subtitle = "Ancient Crypt • Red Balloons, Storm Drains & Ambush",
            locationBanner = "BLACKWOOD CEMETERY • MIDNIGHT, USA",
            theme = CorridorTheme.CEMETERY,
            primaryKiller = KillerType.SAW_MIME,
            killers = listOf(KillerType.SAW_MIME, KillerType.RED_CLOWN, KillerType.HOLLOW_MASK, KillerType.OLD_MARTHA),
            objectiveItemName = "CRYPT RELIC",
            difficultyLabel = "USA CROSSOVER",
            briefing = "Midnight fog blankets the ruined American graveyard. Red balloons drift beside cracked storm drains and broken ancient statues while Harlequin, Gutter Jester, The Pale Shape, and Old Martha lurk behind every crypt door. You start armed — shoot to survive or collect all 4 Crypt Relics!",
            gridRows = listOf(
                "#################",
                "#P..L..H#I.B..Q.#",
                "#.#.###D#D###.#.#",
                "#.#.W..L...N#.#.#",
                "#.###D#####D###.#",
                "#L..#..Q.#..#..L#",
                "#H.#.#D.I.D#.#.U#",
                "#..B..#.K.#..Q..#",
                "#D######D######D#",
                "#L..I..K.K..I..L#",
                "#.##.#D#.#D#.##.#",
                "#..G#..W.E..#N.C#",
                "#################"
            ),
            roomZones = listOf(
                RoomZone("IRON CEMETERY GATE", 1, 7, 1, 4),
                RoomZone("RED BALLOON LANE", 8, 15, 1, 4),
                RoomZone("BROKEN STATUE CRYPT", 1, 15, 5, 8),
                RoomZone("ANCIENT TOMB EXIT", 1, 15, 9, 11)
            ),
            documents = listOf(
                LoreDocument(
                    id = "doc_ch29_1",
                    chapterNumber = 29,
                    title = "Gravekeeper's Midnight Log",
                    location = "Red Balloon Lane",
                    body = "Never walk near the glowing storm drain when the fog turns violet. The statues move when your flashlight blinks off — keep your finger on the trigger."
                ),
                LoreDocument(
                    id = "doc_ch29_2",
                    chapterNumber = 29,
                    title = "Cracked Headstone Inscription",
                    location = "Ancient Tomb Exit",
                    body = "Four relics seal the outer crypt gate. One blast of rock salt sends them staggering back into the graves — make every shell count."
                )
            )
        )
    ) + MasterEpisodesCatalog.episodes

    val classicChapters: List<LevelConfig> = levels.filter { it.episodeNumber == null }
    val masterEpisodes: List<LevelConfig> = levels.filter { it.episodeNumber != null }.sortedBy { it.episodeNumber }
    val allDocuments: List<LoreDocument> = levels.flatMap { it.documents }

    fun getLevel(levelNumber: Int): LevelConfig =
        levels.firstOrNull { it.levelNumber == levelNumber } ?: levels.first()

    fun getEpisode(episodeNumber: Int): LevelConfig =
        masterEpisodes.firstOrNull { it.episodeNumber == episodeNumber } ?: masterEpisodes.first()
}
